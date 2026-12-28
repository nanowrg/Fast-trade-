package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.LocalTradingColors
import com.example.updater.AppUpdateUiState
import com.example.updater.AppUpdateUtils
import com.example.updater.GitHubReleaseInfo
import com.example.updater.UpdateDownloadState

@Composable
fun UpdateAvailableBanner(
  visible: Boolean,
  release: GitHubReleaseInfo?,
  onTapBanner: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current

  AnimatedVisibility(
    visible = visible && release != null,
    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
    modifier = modifier,
  ) {
    if (release != null) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .safeDrawingPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.TopCenter,
      ) {
        Row(
          modifier =
            Modifier.widthIn(max = 520.dp)
              .fillMaxWidth()
              .liquidGlassSurface(
                shape = CircleShape,
                elevated = true,
                specularAccent = tradingColors.longAccent,
              )
              .pulsingGlowBorder(
                color = tradingColors.longAccent,
                cornerRadius = 999.dp,
                isActive = true,
                minAlpha = 0.22f,
                maxAlpha = 0.65f,
                durationMs = 1900,
              )
              .clip(CircleShape)
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onTapBanner()
              }
              .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
              .testTag("update_available_banner"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PulsingStatusDot(
            color = tradingColors.longAccent,
            dotSize = 8.dp,
            isActive = true,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Nueva versión ${release.tagName}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Toca para ver detalles y actualizar",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Surface(
            color = tradingColors.longAccent.copy(alpha = 0.18f),
            shape = CircleShape,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null,
                tint = tradingColors.longAccent,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "Ver",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = tradingColors.longAccent,
              )
            }
          }

          IconButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onDismiss()
            },
            modifier = Modifier.size(48.dp).testTag("update_banner_dismiss_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Descartar aviso de actualización",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun AppUpdateDialog(
  release: GitHubReleaseInfo,
  downloadState: UpdateDownloadState,
  onPrimaryAction: () -> Unit,
  onCancelOrClose: () -> Unit,
  onOpenInGitHub: () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  val glass = LocalLiquidGlassPalette.current
  val haptics = LocalHapticFeedback.current
  val isDownloading = downloadState is UpdateDownloadState.Downloading
  val currentVersion = BuildConfig.VERSION_NAME

  Dialog(
    onDismissRequest = onCancelOrClose,
    properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = !isDownloading),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 460.dp)
          .liquidGlassSurface(
            shape = RoundedCornerShape(28.dp),
            elevated = true,
            specularAccent = MaterialTheme.colorScheme.primary,
          )
          .testTag("update_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.size(44.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Actualización disponible",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = release.releaseName,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        // Version comparison + APK size pill row
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            color = glass.tertiaryFill,
            shape = CircleShape,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = "v$currentVersion",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Icon(
                imageVector = Icons.Rounded.ArrowForward,
                contentDescription = null,
                tint = tradingColors.longAccent,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = release.tagName,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = tradingColors.longAccent,
              )
            }
          }
          Surface(
            color = glass.tertiaryFill,
            shape = CircleShape,
          ) {
            Text(
              text = AppUpdateUtils.formatMegabytes(release.apkAsset.sizeBytes),
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }

        // Release notes container
        Surface(
          color = glass.tertiaryFill.copy(alpha = if (glass.isLight) 0.55f else 0.40f),
          shape = RoundedCornerShape(16.dp),
          modifier =
            Modifier.fillMaxWidth()
              .border(0.75.dp, glass.separator.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
        ) {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .heightIn(max = 180.dp)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "Notas de la versión",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = release.notes.ifBlank { "Sin notas de versión publicadas." },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        // Dynamic download / permission / error feedback
        when (downloadState) {
          is UpdateDownloadState.Downloading -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              if (downloadState.progressFraction != null) {
                LinearProgressIndicator(
                  progress = { downloadState.progressFraction },
                  color = tradingColors.longAccent,
                  trackColor = glass.tertiaryFill,
                  strokeCap = StrokeCap.Round,
                  modifier = Modifier.fillMaxWidth().height(8.dp).testTag("update_download_progress"),
                )
              } else {
                LinearProgressIndicator(
                  color = tradingColors.longAccent,
                  trackColor = glass.tertiaryFill,
                  strokeCap = StrokeCap.Round,
                  modifier = Modifier.fillMaxWidth().height(8.dp).testTag("update_download_progress"),
                )
              }

              val pctText =
                downloadState.progressFraction?.let { "${(it * 100f).toInt()}%" } ?: "..."
              val bytesText =
                if (downloadState.totalBytes > 0L) {
                  "${AppUpdateUtils.formatMegabytes(downloadState.downloadedBytes)} / ${AppUpdateUtils.formatMegabytes(downloadState.totalBytes)}"
                } else {
                  AppUpdateUtils.formatMegabytes(downloadState.downloadedBytes)
                }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Descargando $pctText",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = tradingColors.longAccent,
                )
                Text(
                  text = bytesText,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.5.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          is UpdateDownloadState.AwaitingInstallPermission -> {
            Surface(
              color = tradingColors.consoleWarn.copy(alpha = 0.14f),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Security,
                  contentDescription = null,
                  tint = tradingColors.consoleWarn,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Activa \"Instalar apps desconocidas\" para QuickTrade. Al volver, la instalación iniciará automáticamente.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }

          is UpdateDownloadState.ReadyToInstall -> {
            Surface(
              color = tradingColors.longAccent.copy(alpha = 0.14f),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = tradingColors.longAccent,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "APK descargado y verificado. Toca \"Instalar\" para continuar.",
                  style = MaterialTheme.typography.bodySmall,
                  color = tradingColors.longAccent,
                  fontWeight = FontWeight.Medium,
                )
              }
            }
          }

          is UpdateDownloadState.Error -> {
            Surface(
              color = tradingColors.shortAccent.copy(alpha = 0.14f),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = downloadState.message,
                style = MaterialTheme.typography.bodySmall,
                color = tradingColors.shortAccent,
                modifier = Modifier.padding(10.dp),
              )
            }
          }

          UpdateDownloadState.Idle -> Unit
        }

        // Primary action CTA
        val (primaryText, primaryIcon) =
          when (downloadState) {
            UpdateDownloadState.Idle -> "Descargar APK" to Icons.Rounded.Download
            is UpdateDownloadState.Downloading -> "Descargando..." to Icons.Rounded.Download
            is UpdateDownloadState.AwaitingInstallPermission -> "Dar permiso" to Icons.Rounded.Security
            is UpdateDownloadState.ReadyToInstall -> "Instalar" to Icons.Rounded.InstallMobile
            is UpdateDownloadState.Error -> "Reintentar" to Icons.Rounded.Download
          }

        Button(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPrimaryAction()
          },
          enabled = !isDownloading,
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("update_primary_button"),
        ) {
          Icon(
            imageVector = primaryIcon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(text = primaryText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }

        // Secondary controls: Cancel / Close + Open in GitHub
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onCancelOrClose()
            },
            modifier = Modifier.heightIn(min = 48.dp).testTag("update_cancel_button"),
          ) {
            Text(
              text = if (isDownloading) "Cancelar descarga" else "Cerrar",
              style = MaterialTheme.typography.labelLarge,
            )
          }

          TextButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onOpenInGitHub()
            },
            modifier = Modifier.heightIn(min = 48.dp).testTag("update_open_github_button"),
          ) {
            Text(
              text = "Ver en GitHub",
              style = MaterialTheme.typography.labelLarge,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
              contentDescription = null,
              modifier = Modifier.size(15.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun SettingsUpdateCard(
  updateState: AppUpdateUiState,
  onCheckUpdates: () -> Unit,
  onOpenUpdateDialog: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current
  val hasNewRelease = updateState.availableRelease != null

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .liquidGlassSurface(
          shape = RoundedCornerShape(28.dp),
          specularAccent = if (hasNewRelease) tradingColors.longAccent else null,
        )
        .testTag("settings_updates_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.SystemUpdate,
            contentDescription = null,
            tint = if (hasNewRelease) tradingColors.longAccent else MaterialTheme.colorScheme.primary,
          )
          Column {
            Text(
              text = "Actualizaciones",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "GitHub Releases · ${AppUpdateUtils.GITHUB_OWNER}/${AppUpdateUtils.GITHUB_REPO}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Surface(
          color =
            if (hasNewRelease) tradingColors.longAccent.copy(alpha = 0.16f)
            else MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = CircleShape,
        ) {
          Text(
            text = "v${BuildConfig.VERSION_NAME}",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color =
              if (hasNewRelease) tradingColors.longAccent
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      updateState.settingsStatusMessage?.let { msg ->
        Text(
          text = msg,
          style = MaterialTheme.typography.bodySmall,
          color =
            when {
              updateState.settingsStatusIsError -> tradingColors.shortAccent
              hasNewRelease -> tradingColors.longAccent
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
          fontWeight = if (hasNewRelease || updateState.settingsStatusIsError) FontWeight.SemiBold else FontWeight.Normal,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onCheckUpdates()
          },
          enabled = !updateState.isChecking,
          shape = CircleShape,
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 48.dp)
              .testTag("settings_check_updates_button"),
        ) {
          if (updateState.isChecking) {
            CircularProgressIndicator(
              strokeWidth = 2.dp,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Buscando...", style = MaterialTheme.typography.labelLarge)
          } else {
            Icon(
              imageVector = Icons.Rounded.SystemUpdate,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "Buscar actualizaciones", style = MaterialTheme.typography.labelLarge, maxLines = 1)
          }
        }

        if (hasNewRelease) {
          Button(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onOpenUpdateDialog()
            },
            shape = CircleShape,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = tradingColors.longAccent,
                contentColor = MaterialTheme.colorScheme.surface,
              ),
            modifier = Modifier.heightIn(min = 48.dp).testTag("settings_open_update_dialog_button"),
          ) {
            Text(
              text = "Ver ${updateState.availableRelease?.tagName.orEmpty()}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}
