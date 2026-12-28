package com.example.updater

import java.io.File

data class ReleaseAssetInfo(
  val name: String,
  val downloadUrl: String,
  val sizeBytes: Long,
)

data class GitHubReleaseInfo(
  val tagName: String,
  val versionName: String,
  val releaseName: String,
  val notes: String,
  val htmlUrl: String,
  val isDraft: Boolean,
  val isPrerelease: Boolean,
  val apkAsset: ReleaseAssetInfo,
)

sealed interface UpdateDownloadState {
  data object Idle : UpdateDownloadState

  data class Downloading(
    val progressFraction: Float?,
    val downloadedBytes: Long,
    val totalBytes: Long,
  ) : UpdateDownloadState

  data class AwaitingInstallPermission(
    val apkFile: File,
    val release: GitHubReleaseInfo,
  ) : UpdateDownloadState

  data class ReadyToInstall(
    val apkFile: File,
    val release: GitHubReleaseInfo,
  ) : UpdateDownloadState

  data class Error(
    val message: String,
  ) : UpdateDownloadState
}

data class AppUpdateUiState(
  val isChecking: Boolean = false,
  val availableRelease: GitHubReleaseInfo? = null,
  val isBannerDismissed: Boolean = false,
  val isDialogVisible: Boolean = false,
  val downloadState: UpdateDownloadState = UpdateDownloadState.Idle,
  val settingsStatusMessage: String? = null,
  val settingsStatusIsError: Boolean = false,
) {
  val shouldShowFloatingBanner: Boolean
    get() = availableRelease != null && !isBannerDismissed && !isDialogVisible
}
