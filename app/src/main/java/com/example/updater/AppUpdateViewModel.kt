package com.example.updater

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.preferences.UserPreferencesRepository
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AppUpdateViewModel(
  application: Application,
) : AndroidViewModel(application) {

  private val preferences = UserPreferencesRepository(application)
  private val updateClient = AppUpdateClient()
  private val updatesDir: File = File(application.cacheDir, AppUpdateUtils.UPDATES_SUBDIR)

  private val _uiState = MutableStateFlow(AppUpdateUiState())
  val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

  private var checkJob: Job? = null
  private var downloadJob: Job? = null
  private var hasAttemptedAutoCheck = false

  fun onAppStarted() {
    if (hasAttemptedAutoCheck) return
    hasAttemptedAutoCheck = true
    if (AppUpdateUtils.isRobolectricRuntime()) return

    viewModelScope.launch {
      val lastCheck = preferences.lastUpdateCheckMs.first()
      val elapsed = System.currentTimeMillis() - lastCheck
      if (elapsed in 0 until AppUpdateUtils.AUTO_CHECK_COOLDOWN_MS) {
        return@launch
      }
      checkForUpdatesInternal(manual = false)
    }
  }

  fun onCheckUpdatesManually() {
    checkForUpdatesInternal(manual = true)
  }

  private fun checkForUpdatesInternal(manual: Boolean) {
    if (checkJob?.isActive == true) return
    checkJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            isChecking = true,
            settingsStatusMessage = if (manual) "Consultando GitHub Releases..." else it.settingsStatusMessage,
            settingsStatusIsError = false,
          )
        }

        val result = updateClient.fetchLatestRelease()
        val nowMs = System.currentTimeMillis()
        if (result.isSuccess) {
          preferences.setLastUpdateCheckMs(nowMs)
        }

        result
          .onSuccess { release ->
            val currentVersion = BuildConfig.VERSION_NAME
            val isNewer =
              release != null && AppUpdateUtils.isNewerVersion(release.versionName, currentVersion)

            if (release != null && isNewer) {
              _uiState.update { prev ->
                val isSameRelease = prev.availableRelease?.tagName == release.tagName
                prev.copy(
                  isChecking = false,
                  availableRelease = release,
                  isBannerDismissed = if (manual) false else (isSameRelease && prev.isBannerDismissed),
                  isDialogVisible = if (manual) true else prev.isDialogVisible,
                  downloadState = if (isSameRelease) prev.downloadState else UpdateDownloadState.Idle,
                  settingsStatusMessage = "Nueva versión disponible: ${release.tagName}",
                  settingsStatusIsError = false,
                )
              }
            } else {
              _uiState.update {
                it.copy(
                  isChecking = false,
                  availableRelease = null,
                  isBannerDismissed = false,
                  isDialogVisible = false,
                  settingsStatusMessage =
                    if (manual) "Ya tienes la última versión (v$currentVersion)."
                    else null,
                  settingsStatusIsError = false,
                )
              }
            }
          }
          .onFailure { err ->
            val msg = err.message ?: "No se pudo consultar GitHub."
            _uiState.update {
              it.copy(
                isChecking = false,
                settingsStatusMessage = if (manual) "Error: $msg" else it.settingsStatusMessage,
                settingsStatusIsError = manual,
              )
            }
          }
      }
  }

  fun onAppResumed() {
    val current = _uiState.value.downloadState
    if (current is UpdateDownloadState.AwaitingInstallPermission) {
      val app = getApplication<Application>()
      if (AppUpdateInstaller.canRequestPackageInstalls(app)) {
        _uiState.update {
          it.copy(
            downloadState =
              UpdateDownloadState.ReadyToInstall(current.apkFile, current.release)
          )
        }
        AppUpdateInstaller.launchApkInstaller(app, current.apkFile).onFailure { err ->
          _uiState.update {
            it.copy(
              downloadState =
                UpdateDownloadState.Error(err.message ?: "No se pudo abrir el instalador.")
            )
          }
        }
      }
    }
  }

  fun onOpenUpdateDialog() {
    if (_uiState.value.availableRelease != null) {
      _uiState.update { it.copy(isDialogVisible = true) }
    }
  }

  fun onDismissBanner() {
    _uiState.update { it.copy(isBannerDismissed = true) }
  }

  fun onDismissDialog() {
    if (_uiState.value.downloadState is UpdateDownloadState.Downloading) {
      onCancelDownload()
    }
    _uiState.update { it.copy(isDialogVisible = false) }
  }

  fun onStartDownload() {
    val release = _uiState.value.availableRelease ?: return
    if (downloadJob?.isActive == true) return

    downloadJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            downloadState =
              UpdateDownloadState.Downloading(
                progressFraction = null,
                downloadedBytes = 0L,
                totalBytes = release.apkAsset.sizeBytes,
              )
          )
        }

        try {
          val result =
            updateClient.downloadApk(
              release = release,
              updatesDir = updatesDir,
              onProgress = { fraction, downloaded, total ->
                _uiState.update {
                  it.copy(
                    downloadState =
                      UpdateDownloadState.Downloading(
                        progressFraction = fraction,
                        downloadedBytes = downloaded,
                        totalBytes = total,
                      )
                  )
                }
              },
            )

          result
            .onSuccess { apkFile ->
              proceedToInstall(apkFile, release)
            }
            .onFailure { err ->
              _uiState.update {
                it.copy(
                  downloadState =
                    UpdateDownloadState.Error(
                      err.message ?: "Error al descargar la actualización."
                    )
                )
              }
            }
        } catch (ce: CancellationException) {
          _uiState.update { it.copy(downloadState = UpdateDownloadState.Idle) }
          throw ce
        }
      }
  }

  fun onCancelDownload() {
    downloadJob?.cancel()
    downloadJob = null
    _uiState.update { it.copy(downloadState = UpdateDownloadState.Idle) }
  }

  fun onInstallOrRequestPermission() {
    when (val state = _uiState.value.downloadState) {
      is UpdateDownloadState.ReadyToInstall -> proceedToInstall(state.apkFile, state.release)
      is UpdateDownloadState.AwaitingInstallPermission -> {
        val app = getApplication<Application>()
        if (AppUpdateInstaller.canRequestPackageInstalls(app)) {
          proceedToInstall(state.apkFile, state.release)
        } else {
          AppUpdateInstaller.openUnknownAppSourcesSettings(app).onFailure { err ->
            _uiState.update {
              it.copy(
                downloadState =
                  UpdateDownloadState.Error(
                    err.message ?: "No se pudo abrir la configuración de permisos."
                  )
              )
            }
          }
        }
      }
      is UpdateDownloadState.Idle,
      is UpdateDownloadState.Error,
      -> onStartDownload()
      is UpdateDownloadState.Downloading -> Unit
    }
  }

  fun onOpenReleaseInGitHub() {
    val url = _uiState.value.availableRelease?.htmlUrl ?: AppUpdateUtils.RELEASES_PAGE_URL
    AppUpdateInstaller.openReleaseInBrowser(getApplication(), url)
  }

  private fun proceedToInstall(apkFile: File, release: GitHubReleaseInfo) {
    val app = getApplication<Application>()
    if (!AppUpdateInstaller.canRequestPackageInstalls(app)) {
      _uiState.update {
        it.copy(
          downloadState =
            UpdateDownloadState.AwaitingInstallPermission(apkFile, release)
        )
      }
      AppUpdateInstaller.openUnknownAppSourcesSettings(app)
      return
    }

    _uiState.update {
      it.copy(downloadState = UpdateDownloadState.ReadyToInstall(apkFile, release))
    }
    AppUpdateInstaller.launchApkInstaller(app, apkFile).onFailure { err ->
      _uiState.update {
        it.copy(
          downloadState =
            UpdateDownloadState.Error(err.message ?: "No se pudo lanzar el instalador.")
        )
      }
    }
  }
}
