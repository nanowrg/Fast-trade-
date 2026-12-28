package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.notifications.TradeAlertNotifier
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.UpdateAvailableBanner
import com.example.ui.screens.QuickTradeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BitgetQuickTradeTheme
import com.example.ui.viewmodel.QuickTradeViewModel
import com.example.updater.AppUpdateViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    applyImmersiveFullscreen()
    setContent {
      val viewModel: QuickTradeViewModel = viewModel()
      val updateViewModel: AppUpdateViewModel = viewModel()
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val updateUiState by updateViewModel.uiState.collectAsStateWithLifecycle()
      val lifecycleOwner = LocalLifecycleOwner.current

      DisposableEffect(lifecycleOwner, viewModel, updateViewModel) {
        val observer = LifecycleEventObserver { _, event ->
          when (event) {
            Lifecycle.Event.ON_START -> {
              viewModel.onAppForegroundChanged(true)
              updateViewModel.onAppStarted()
            }
            Lifecycle.Event.ON_RESUME -> updateViewModel.onAppResumed()
            Lifecycle.Event.ON_STOP -> viewModel.onAppForegroundChanged(false)
            else -> Unit
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
      }

      val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.RequestPermission()
        ) { /* Granted or denied handled gracefully inside TradeAlertNotifier */ }

      LaunchedEffect(uiState.alertsEnabled) {
        if (
          uiState.alertsEnabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !TradeAlertNotifier.hasNotificationPermission(this@MainActivity)
        ) {
          notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
      }

      LaunchedEffect(uiState.selectedTheme.isLight) {
        val barStyle =
          if (uiState.selectedTheme.isLight) {
            SystemBarStyle.light(
              android.graphics.Color.TRANSPARENT,
              android.graphics.Color.TRANSPARENT,
            )
          } else {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
          }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        applyImmersiveFullscreen()
      }

      BitgetQuickTradeTheme(themePreset = uiState.selectedTheme) {
        Box(modifier = Modifier.fillMaxSize()) {
          Crossfade(
            targetState = uiState.isSettingsOpen,
            animationSpec = tween(durationMillis = 220),
            label = "screen_crossfade",
          ) { isSettings ->
            if (isSettings) {
              SettingsScreen(
                uiState = uiState,
                onBack = viewModel::onCloseSettings,
                onSelectExchange = viewModel::onSelectExchange,
                onApiKeyChanged = viewModel::onApiKeyChanged,
                onSecretKeyChanged = viewModel::onSecretKeyChanged,
                onPassphraseChanged = viewModel::onPassphraseChanged,
                onSaveCredentials = viewModel::onSaveCredentialsClicked,
                onClearCredentials = viewModel::onClearCredentialsClicked,
                onBitunixApiKeyChanged = viewModel::onBitunixApiKeyChanged,
                onBitunixSecretKeyChanged = viewModel::onBitunixSecretKeyChanged,
                onSaveBitunixCredentials = viewModel::onSaveBitunixCredentialsClicked,
                onClearBitunixCredentials = viewModel::onClearBitunixCredentialsClicked,
                onToggleAlerts = { enabled ->
                  if (
                    enabled &&
                      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                      !TradeAlertNotifier.hasNotificationPermission(this@MainActivity)
                  ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                  viewModel.onToggleAlertsEnabled(enabled)
                },
                onToggleBackgroundSync = viewModel::onToggleBackgroundSync,
                onRiskPresetInputChanged = viewModel::onRiskPresetInputChanged,
                onSaveRiskPresets = viewModel::onSaveRiskPresetsClicked,
                onResetRiskPresets = viewModel::onResetRiskPresetsClicked,
                onSafetyBufferOffsetChanged = viewModel::onSafetyBufferOffsetChanged,
                onResetSafetyBufferOffset = viewModel::onResetSafetyBufferOffset,
                onSelectIconStyle = viewModel::onSelectIconStyle,
                onSelectTheme = viewModel::onSelectTheme,
                updateUiState = updateUiState,
                onCheckUpdates = updateViewModel::onCheckUpdatesManually,
                onOpenUpdateDialog = updateViewModel::onOpenUpdateDialog,
              )
            } else {
              QuickTradeScreen(
                uiState = uiState,
                onSelectTab = viewModel::onSelectTab,
                onSelectExchange = viewModel::onSelectExchange,
                onToggleEquityCurve = viewModel::onToggleEquityCurve,
                onSelectEquityRange = viewModel::onSelectEquityRange,
                onOpenSettings = viewModel::onOpenSettings,
                onOpenPairSheet = { viewModel.onShowPairSheet(true) },
                onToggleFavorite = viewModel::onToggleFavorite,
                onEntryChanged = viewModel::onEntryPriceChanged,
                onStopLossChanged = viewModel::onStopLossChanged,
                onRiskPctChanged = viewModel::onRiskPctChanged,
                onMarketClicked = viewModel::onMarketPriceClicked,
                onCalculateClicked = viewModel::onCalculateClicked,
                onExecuteLimitClicked = viewModel::onExecuteLimitClicked,
                onRequestClosePosition = viewModel::onRequestClosePosition,
                onDismissClosePosition = viewModel::onDismissClosePosition,
                onConfirmClosePosition = viewModel::onConfirmClosePosition,
                onCancelPendingOrder = viewModel::onCancelPendingOrder,
                onSelectPair = viewModel::onSelectPair,
                onDismissPairSheet = { viewModel.onShowPairSheet(false) },
                onDismissConfirmModal = viewModel::onDismissConfirmModal,
                onConfirmExecuteOrder = viewModel::onConfirmExecuteOrder,
                onDismissAlertBanner = viewModel::onDismissAlertBanner,
                onPositionTimeframeSelected = viewModel::onPositionTimeframeChanged,
              )
            }
          }

          UpdateAvailableBanner(
            visible = updateUiState.shouldShowFloatingBanner,
            release = updateUiState.availableRelease,
            onTapBanner = updateViewModel::onOpenUpdateDialog,
            onDismiss = updateViewModel::onDismissBanner,
            modifier = Modifier.align(Alignment.TopCenter),
          )

          val dialogRelease = updateUiState.availableRelease
          if (updateUiState.isDialogVisible && dialogRelease != null) {
            AppUpdateDialog(
              release = dialogRelease,
              downloadState = updateUiState.downloadState,
              onPrimaryAction = updateViewModel::onInstallOrRequestPermission,
              onCancelOrClose = updateViewModel::onDismissDialog,
              onOpenInGitHub = updateViewModel::onOpenReleaseInGitHub,
            )
          }
        }
      }
    }
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus) {
      applyImmersiveFullscreen()
    }
  }

  private fun applyImmersiveFullscreen() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      window.attributes =
        window.attributes.apply {
          layoutInDisplayCutoutMode =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
              WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
              WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior =
      WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.statusBars())
  }
}
