package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AppIconStyle
import com.example.domain.model.ExchangeId
import com.example.ui.components.ExchangeBrandEmblem
import com.example.ui.components.IosSegmentedControl
import com.example.ui.components.IosToggleSwitch
import com.example.ui.components.LiquidGlassAmbientBackdrop
import com.example.ui.components.PulsingStatusDot
import com.example.ui.components.exchangeBrandColor
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.pulsingGlowBorder
import com.example.ui.components.SettingsUpdateCard
import com.example.ui.components.springPress
import com.example.ui.components.terminalAmbientGlow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.TerminalThemePreset
import com.example.ui.theme.TerminalThemes
import com.example.ui.viewmodel.QuickTradeUiState
import com.example.updater.AppUpdateUiState

@Composable
fun SettingsScreen(
  uiState: QuickTradeUiState,
  onBack: () -> Unit,
  onSelectExchange: (ExchangeId) -> Unit,
  onApiKeyChanged: (String) -> Unit,
  onSecretKeyChanged: (String) -> Unit,
  onPassphraseChanged: (String) -> Unit,
  onSaveCredentials: () -> Unit,
  onClearCredentials: () -> Unit,
  onBitunixApiKeyChanged: (String) -> Unit,
  onBitunixSecretKeyChanged: (String) -> Unit,
  onSaveBitunixCredentials: () -> Unit,
  onClearBitunixCredentials: () -> Unit,
  onToggleAlerts: (Boolean) -> Unit,
  onToggleBackgroundSync: (Boolean) -> Unit,
  onRiskPresetInputChanged: (Int, String) -> Unit,
  onSaveRiskPresets: () -> Unit,
  onResetRiskPresets: () -> Unit,
  onSafetyBufferOffsetChanged: (Double) -> Unit = {},
  onResetSafetyBufferOffset: () -> Unit = {},
  onSelectIconStyle: (AppIconStyle) -> Unit,
  onSelectTheme: (String) -> Unit,
  updateUiState: AppUpdateUiState = AppUpdateUiState(),
  onCheckUpdates: () -> Unit = {},
  onOpenUpdateDialog: () -> Unit = {},
) {
  BackHandler(onBack = onBack)

  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
  var showBitgetSecret by remember { mutableStateOf(false) }
  var showBitgetPassphrase by remember { mutableStateOf(false) }
  var showBitunixSecret by remember { mutableStateOf(false) }

  val backgroundInteraction = remember { MutableInteractionSource() }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
  ) { innerPadding ->
    LiquidGlassAmbientBackdrop(
      primaryAccent = MaterialTheme.colorScheme.primary,
      secondaryAccent = exchangeBrandColor(uiState.selectedExchange, uiState.selectedTheme.isLight),
    ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .terminalAmbientGlow(MaterialTheme.colorScheme.primary)
          .padding(innerPadding)
          .imePadding()
          .clickable(
            interactionSource = backgroundInteraction,
            indication = null,
            onClick = { focusManager.clearFocus() },
          ),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.widthIn(max = 620.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          val backInteraction = remember { MutableInteractionSource() }
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(48.dp)
                .springPress(backInteraction)
                .liquidGlassSurface(shape = CircleShape, elevated = true)
                .clickable(
                  interactionSource = backInteraction,
                  indication = null,
                ) {
                  focusManager.clearFocus()
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onBack()
                }
                .testTag("settings_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Volver",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.settings_title),
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "Exchange, API, alertas y temas",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // Section 1: Active Exchange Selector
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .liquidGlassSurface(shape = RoundedCornerShape(28.dp)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "Exchange Activo",
                style = MaterialTheme.typography.titleLarge,
              )
            }

            val exchangeItems = remember { ExchangeId.entries }
            IosSegmentedControl(
              items = exchangeItems,
              selectedIndex = exchangeItems.indexOf(uiState.selectedExchange).coerceAtLeast(0),
              onSelect = { _, ex -> onSelectExchange(ex) },
              itemTestTag = { ex -> "settings_exchange_${ex.id}" },
            ) { ex, selected ->
              val brandColor = exchangeBrandColor(ex, uiState.selectedTheme.isLight)
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 10.dp),
              ) {
                ExchangeBrandEmblem(
                  exchange = ex,
                  brandColor = brandColor,
                  size = 19.dp,
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                  text = ex.displayName,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color =
                    if (selected) brandColor else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
              }
            }
          }
        }

        // Section 2: Only credentials for the currently active exchange
        AnimatedContent(
          targetState = uiState.selectedExchange,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "exchange_credentials_switcher",
        ) { activeExchange ->
          when (activeExchange) {
            ExchangeId.BITGET -> {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .liquidGlassSurface(
                      shape = RoundedCornerShape(28.dp),
                      specularAccent =
                        if (uiState.selectedExchange == ExchangeId.BITGET && uiState.accountSyncError != null)
                          tradingColors.shortAccent
                        else if (uiState.hasBitgetCredentials) tradingColors.longAccent
                        else null,
                    ),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  CredentialCardHeader(
                    title = stringResource(R.string.settings_credentials_title),
                    isActive = uiState.hasBitgetCredentials,
                    hasError =
                      uiState.selectedExchange == ExchangeId.BITGET &&
                        uiState.accountSyncError != null,
                  )

                  OutlinedTextField(
                    value = uiState.apiKeyInput,
                    onValueChange = onApiKeyChanged,
                    label = { Text("API Key (ACCESS-KEY)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions =
                      KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_api_key_input"),
                  )

                  OutlinedTextField(
                    value = uiState.secretKeyInput,
                    onValueChange = onSecretKeyChanged,
                    label = { Text("Secret Key") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions =
                      KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    visualTransformation =
                      if (showBitgetSecret) VisualTransformation.None
                      else PasswordVisualTransformation(),
                    trailingIcon = {
                      IconButton(onClick = { showBitgetSecret = !showBitgetSecret }) {
                        Icon(
                          imageVector =
                            if (showBitgetSecret) Icons.Rounded.VisibilityOff
                            else Icons.Rounded.Visibility,
                          contentDescription =
                            if (showBitgetSecret) "Ocultar secret" else "Mostrar secret",
                        )
                      }
                    },
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_secret_key_input"),
                  )

                  OutlinedTextField(
                    value = uiState.passphraseInput,
                    onValueChange = onPassphraseChanged,
                    label = { Text("Passphrase") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    visualTransformation =
                      if (showBitgetPassphrase) VisualTransformation.None
                      else PasswordVisualTransformation(),
                    trailingIcon = {
                      IconButton(onClick = { showBitgetPassphrase = !showBitgetPassphrase }) {
                        Icon(
                          imageVector =
                            if (showBitgetPassphrase) Icons.Rounded.VisibilityOff
                            else Icons.Rounded.Visibility,
                          contentDescription =
                            if (showBitgetPassphrase) "Ocultar passphrase" else "Mostrar passphrase",
                        )
                      }
                    },
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_passphrase_input"),
                  )

                  val bitgetMsg =
                    uiState.credentialsStatusMessage
                      ?: uiState.accountSyncError?.takeIf { uiState.selectedExchange == ExchangeId.BITGET }
                        ?.let { "✗ $it" }
                  bitgetMsg?.let { msg ->
                    val msgColor =
                      when {
                        msg.startsWith("✗") -> tradingColors.shortAccent
                        msg.startsWith("✓") -> tradingColors.longAccent
                        else -> MaterialTheme.colorScheme.primary
                      }
                    Text(
                      text = msg,
                      style = MaterialTheme.typography.bodyMedium,
                      color = msgColor,
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.testTag("settings_bitget_status_message"),
                    )
                  }

                  CredentialActionButtons(
                    onClear = onClearCredentials,
                    onSave = onSaveCredentials,
                    clearTestTag = "settings_clear_credentials_button",
                    saveTestTag = "settings_save_credentials_button",
                  )
                }
              }
            }
            ExchangeId.BITUNIX -> {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .liquidGlassSurface(
                      shape = RoundedCornerShape(28.dp),
                      specularAccent =
                        if (uiState.selectedExchange == ExchangeId.BITUNIX && uiState.accountSyncError != null)
                          tradingColors.shortAccent
                        else if (uiState.hasBitunixCredentials) tradingColors.longAccent
                        else null,
                    ),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  CredentialCardHeader(
                    title = stringResource(R.string.settings_bitunix_credentials_title),
                    isActive = uiState.hasBitunixCredentials,
                    hasError =
                      uiState.selectedExchange == ExchangeId.BITUNIX &&
                        uiState.accountSyncError != null,
                  )

                  OutlinedTextField(
                    value = uiState.bitunixApiKeyInput,
                    onValueChange = onBitunixApiKeyChanged,
                    label = { Text("API Key (api-key)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions =
                      KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_bitunix_api_key_input"),
                  )

                  OutlinedTextField(
                    value = uiState.bitunixSecretKeyInput,
                    onValueChange = onBitunixSecretKeyChanged,
                    label = { Text("Secret Key") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    visualTransformation =
                      if (showBitunixSecret) VisualTransformation.None
                      else PasswordVisualTransformation(),
                    trailingIcon = {
                      IconButton(onClick = { showBitunixSecret = !showBitunixSecret }) {
                        Icon(
                          imageVector =
                            if (showBitunixSecret) Icons.Rounded.VisibilityOff
                            else Icons.Rounded.Visibility,
                          contentDescription =
                            if (showBitunixSecret) "Ocultar secret" else "Mostrar secret",
                        )
                      }
                    },
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_bitunix_secret_key_input"),
                  )

                  val bitunixMsg =
                    uiState.bitunixStatusMessage
                      ?: uiState.accountSyncError?.takeIf { uiState.selectedExchange == ExchangeId.BITUNIX }
                        ?.let { "✗ $it" }
                  bitunixMsg?.let { msg ->
                    val msgColor =
                      when {
                        msg.startsWith("✗") -> tradingColors.shortAccent
                        msg.startsWith("✓") -> tradingColors.longAccent
                        else -> MaterialTheme.colorScheme.primary
                      }
                    Text(
                      text = msg,
                      style = MaterialTheme.typography.bodyMedium,
                      color = msgColor,
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.testTag("settings_bitunix_status_message"),
                    )
                  }

                  CredentialActionButtons(
                    onClear = onClearBitunixCredentials,
                    onSave = onSaveBitunixCredentials,
                    clearTestTag = "settings_clear_bitunix_button",
                    saveTestTag = "settings_save_bitunix_button",
                  )
                }
              }
            }
          }
        }

        // Section 3: iOS Inset Grouped Preferences (Trade Alerts + Continuous 24/7 Sync)
        val glassPalette = LocalLiquidGlassPalette.current
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .liquidGlassSurface(shape = RoundedCornerShape(28.dp)),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier =
                    Modifier.size(32.dp)
                      .clip(RoundedCornerShape(9.dp))
                      .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = stringResource(R.string.settings_alerts_title),
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text = "Avisar al abrir operación o al cerrarse por Stop Loss",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              IosToggleSwitch(
                checked = uiState.alertsEnabled,
                onCheckedChange = onToggleAlerts,
                modifier = Modifier.testTag("settings_alerts_switch"),
              )
            }

            // Authentic iOS inset hairline separator aligned with text start
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(start = 60.dp, end = 16.dp)
                  .height(0.6.dp)
                  .background(glassPalette.separator.copy(alpha = 0.6f))
            )

            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier =
                    Modifier.size(32.dp)
                      .clip(RoundedCornerShape(9.dp))
                      .background(tradingColors.longAccent.copy(alpha = 0.16f)),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Sync,
                    contentDescription = null,
                    tint = tradingColors.longAccent,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = "Historial continuo (24/7)",
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text = "Guardar snapshots de balance cada 15 min aunque cierres la app",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              IosToggleSwitch(
                checked = uiState.backgroundSyncEnabled,
                onCheckedChange = onToggleBackgroundSync,
                modifier = Modifier.testTag("settings_background_sync_switch"),
              )
            }
          }
        }

        // Section 3c: Configurable 3 quick % Riesgo options
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .liquidGlassSurface(shape = RoundedCornerShape(28.dp)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Percent,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Column {
                Text(
                  text = "Opciones rápidas de % Riesgo",
                  style = MaterialTheme.typography.titleLarge,
                )
                Text(
                  text = "Elige los 3 porcentajes que aparecen en la pantalla de Operar",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(0, 1, 2).forEach { idx ->
                val value = uiState.riskPresetInputs.getOrElse(idx) { "" }
                OutlinedTextField(
                  value = value,
                  onValueChange = { onRiskPresetInputChanged(idx, it) },
                  label = { Text("Opción ${idx + 1}") },
                  suffix = { Text("%") },
                  singleLine = true,
                  keyboardOptions =
                    KeyboardOptions(
                      keyboardType = KeyboardType.Decimal,
                      imeAction = if (idx < 2) ImeAction.Next else ImeAction.Done,
                    ),
                  keyboardActions =
                    KeyboardActions(
                      onDone = {
                        focusManager.clearFocus()
                        onSaveRiskPresets()
                      }
                    ),
                  textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 14.sp),
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.weight(1f).testTag("settings_risk_preset_$idx"),
                )
              }
            }

            uiState.riskPresetsStatusMessage?.let { msg ->
              Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = {
                  focusManager.clearFocus()
                  onResetRiskPresets()
                },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("settings_reset_risk_presets"),
              ) {
                Text(
                  text = "0.5 / 1 / 2",
                  style = MaterialTheme.typography.labelLarge,
                )
              }
              Button(
                onClick = {
                  focusManager.clearFocus()
                  onSaveRiskPresets()
                },
                shape = CircleShape,
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier =
                  Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_save_risk_presets"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Save,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Guardar opciones",
                  style = MaterialTheme.typography.labelLarge,
                )
              }
            }
          }
        }

        // Section 3d: Liquidation Distance Adjustment (%) with live BTC example
        LiquidationDistanceSettingsCard(
          offsetPct = uiState.safetyBufferOffsetPct,
          btcReferencePrice =
            if (uiState.selectedPair.equals("BTCUSDT", ignoreCase = true) && uiState.livePrice != null) {
              uiState.livePrice
            } else {
              uiState.btcReferencePrice
            },
          statusMessage = uiState.safetyBufferStatusMessage,
          onOffsetChanged = { next ->
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSafetyBufferOffsetChanged(next)
          },
          onReset = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onResetSafetyBufferOffset()
          },
        )

        // Section 4: App Launcher Icon Style (Bitget × Bitunix Fusion)
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .liquidGlassSurface(shape = RoundedCornerShape(28.dp)),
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
              ) {
                Icon(
                  imageVector = Icons.Rounded.Apps,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                  Text(
                    text = stringResource(R.string.icon_selector_title),
                    style = MaterialTheme.typography.titleLarge,
                  )
                  Text(
                    text = "Fusión Bitget × Bitunix",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Text(
                text = "${AppIconStyle.entries.size} estilos",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              AppIconStyle.entries.chunked(2).forEach { rowStyles ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  rowStyles.forEach { style ->
                    SettingsIconTile(
                      style = style,
                      selected = style == uiState.selectedIconStyle,
                      onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectIconStyle(style)
                      },
                      modifier = Modifier.weight(1f),
                    )
                  }
                  if (rowStyles.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            }

            uiState.iconStyleStatusMessage?.let { msg ->
              Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        // Section 5: 18 Terminal Themes
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .liquidGlassSurface(shape = RoundedCornerShape(28.dp)),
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
              ) {
                Icon(
                  imageVector = Icons.Rounded.Palette,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = stringResource(R.string.theme_selector_title),
                  style = MaterialTheme.typography.titleLarge,
                )
              }
              Text(
                text = "${TerminalThemes.all.size} temas",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              TerminalThemes.all.chunked(2).forEach { rowPresets ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  rowPresets.forEach { preset ->
                    SettingsThemeTile(
                      preset = preset,
                      selected = preset.id == uiState.selectedTheme.id,
                      onClick = { onSelectTheme(preset.id) },
                      modifier = Modifier.weight(1f),
                    )
                  }
                  if (rowPresets.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }

        // Section 6: Internal GitHub Releases Updater
        SettingsUpdateCard(
          updateState = updateUiState,
          onCheckUpdates = onCheckUpdates,
          onOpenUpdateDialog = onOpenUpdateDialog,
        )

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
    }
  }
}

@Composable
private fun CredentialCardHeader(
  title: String,
  isActive: Boolean,
  hasError: Boolean = false,
) {
  val tradingColors = LocalTradingColors.current
  val statusColor =
    when {
      hasError -> tradingColors.shortAccent
      isActive -> tradingColors.longAccent
      else -> tradingColors.consoleWarn
    }
  val statusLabel =
    when {
      hasError -> "Error"
      isActive -> "Activas"
      else -> "Sin configurar"
    }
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
        imageVector = Icons.Rounded.Key,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Surface(
      color = statusColor.copy(alpha = 0.16f),
      shape = CircleShape,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        PulsingStatusDot(
          color = statusColor,
          isActive = isActive || hasError,
          dotSize = 4.5.dp,
        )
        Text(
          text = statusLabel,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          color = statusColor,
        )
      }
    }
  }
}

@Composable
private fun CredentialActionButtons(
  onClear: () -> Unit,
  onSave: () -> Unit,
  clearTestTag: String,
  saveTestTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    OutlinedButton(
      onClick = onClear,
      shape = CircleShape,
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
      modifier = Modifier.heightIn(min = 48.dp).testTag(clearTestTag),
    ) {
      Icon(
        imageVector = Icons.Rounded.DeleteOutline,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = stringResource(R.string.settings_clear_credentials),
        style = MaterialTheme.typography.labelLarge,
      )
    }

    Button(
      onClick = onSave,
      shape = CircleShape,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag(saveTestTag),
    ) {
      Icon(
        imageVector = Icons.Rounded.Save,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = stringResource(R.string.settings_save_credentials),
        style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}

@Composable
private fun SettingsThemeTile(
  preset: TerminalThemePreset,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val borderColor =
    if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  Surface(
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
      else MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(18.dp),
    modifier =
      modifier
        .heightIn(min = 58.dp)
        .clip(RoundedCornerShape(18.dp))
        .border(
          width = if (selected) 2.dp else 1.dp,
          color = borderColor,
          shape = RoundedCornerShape(18.dp),
        )
        .clickable(onClick = onClick)
        .testTag("theme_option_${preset.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = preset.displayName,
          style = MaterialTheme.typography.labelLarge,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = preset.id,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 10.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        preset.previewSwatches.forEach { swatch ->
          Box(
            modifier =
              Modifier.size(12.dp)
                .clip(CircleShape)
                .background(swatch)
                .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
          )
        }
      }
    }
  }
}

@Composable
private fun SettingsIconTile(
  style: AppIconStyle,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val borderColor =
    if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  val (bgRes, fgRes) =
    when (style) {
      AppIconStyle.OBSIDIAN ->
        R.drawable.ic_launcher_background to R.drawable.ic_launcher_foreground
      AppIconStyle.CYBER_SPLIT ->
        R.drawable.ic_launcher_split_background to R.drawable.ic_launcher_split_foreground
      AppIconStyle.AURORA_LIGHT ->
        R.drawable.ic_launcher_light_background to R.drawable.ic_launcher_light_foreground
      AppIconStyle.AMOLED_NEON ->
        R.drawable.ic_launcher_amoled_background to R.drawable.ic_launcher_amoled_foreground
    }

  Surface(
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
      else MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(18.dp),
    modifier =
      modifier
        .heightIn(min = 68.dp)
        .clip(RoundedCornerShape(18.dp))
        .border(
          width = if (selected) 2.dp else 1.dp,
          color = borderColor,
          shape = RoundedCornerShape(18.dp),
        )
        .clickable(onClick = onClick)
        .testTag("icon_option_${style.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(46.dp)
            .clip(RoundedCornerShape(13.dp))
            .border(
              width = 1.dp,
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.32f),
              shape = RoundedCornerShape(13.dp),
            ),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(bgRes),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = 1.45f, scaleY = 1.45f),
        )
        Image(
          painter = painterResource(fgRes),
          contentDescription = "Vista previa icono ${style.displayName}",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = 1.45f, scaleY = 1.45f),
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = style.displayName,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (selected) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = "Icono activo",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
          }
        }
        Text(
          text = style.subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun LiquidationDistanceSettingsCard(
  offsetPct: Double,
  btcReferencePrice: Double?,
  statusMessage: String?,
  onOffsetChanged: (Double) -> Unit,
  onReset: () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  val focusManager = LocalFocusManager.current
  val haptics = LocalHapticFeedback.current
  var previewDirection by remember {
    mutableStateOf(com.example.domain.model.TradeDirection.LONG)
  }
  var previewSlPct by remember { mutableStateOf(1.0) }

  // Keep draft text synchronized with external changes (slider, steppers, presets, reset)
  // without interrupting the user while typing "-", "-0.", etc.
  val formattedOffset =
    remember(offsetPct) {
      if (offsetPct == 0.0) "0"
      else {
        val raw = String.format(java.util.Locale.US, "%.4f", offsetPct)
        raw.trimEnd('0').trimEnd('.')
      }
    }
  var draftText by remember { mutableStateOf(formattedOffset) }
  var inputError by remember { mutableStateOf<String?>(null) }

  androidx.compose.runtime.LaunchedEffect(offsetPct) {
    val parsedDraft = draftText.replace(',', '.').toDoubleOrNull()
    val matchesCurrent =
      parsedDraft != null && kotlin.math.abs(parsedDraft - offsetPct) < 1e-6
    if (!matchesCurrent) {
      draftText = formattedOffset
      inputError = null
    }
  }

  val isLiveBtc = btcReferencePrice != null && btcReferencePrice > 0.0
  val btcEntry = (btcReferencePrice?.takeIf { it > 0.0 } ?: 95_000.0)
  val btcSlFrac = previewSlPct / 100.0
  val btcSl =
    when (previewDirection) {
      com.example.domain.model.TradeDirection.LONG -> btcEntry * (1.0 - btcSlFrac)
      com.example.domain.model.TradeDirection.SHORT -> btcEntry * (1.0 + btcSlFrac)
    }

  val exampleContract = remember {
    com.example.domain.model.ContractSpec(
      symbol = "BTCUSDT",
      baseCoin = "BTC",
      quoteCoin = "USDT",
      minTradeNum = 0.001,
      minTradeUSDT = 5.0,
      sizeMultiplier = 0.001,
      sizeMultiplierStr = "0.001",
      pricePlace = 1,
      volumePlace = 3,
      takerFeeRate = 0.0006,
      maxLever = 125,
      symbolStatus = "normal",
    )
  }
  val exampleTiers = remember {
    listOf(
      com.example.domain.model.RiskTier(
        level = 1,
        startUnit = 0.0,
        endUnit = 150_000.0,
        keepMarginRate = 0.004,
        maxLever = 125,
      )
    )
  }

  val baseOutcome =
    remember(btcEntry, btcSl) {
      com.example.domain.math.QuickTradeCalculator.calculate(
        com.example.domain.model.OrderCalculationRequest(
          balance = 1_000.0,
          riskPct = 2.0,
          entryPrice = btcEntry,
          stopLossPrice = btcSl,
          contract = exampleContract,
          riskTiers = exampleTiers,
          safetyBuffer = com.example.domain.math.QuickTradeCalculator.DEFAULT_SAFETY_BUFFER,
        )
      )
    }
  val effectiveBuffer = com.example.domain.math.QuickTradeCalculator.effectiveSafetyBuffer(offsetPct)
  val adjustedOutcome =
    remember(btcEntry, btcSl, effectiveBuffer) {
      com.example.domain.math.QuickTradeCalculator.calculate(
        com.example.domain.model.OrderCalculationRequest(
          balance = 1_000.0,
          riskPct = 2.0,
          entryPrice = btcEntry,
          stopLossPrice = btcSl,
          contract = exampleContract,
          riskTiers = exampleTiers,
          safetyBuffer = effectiveBuffer,
        )
      )
    }
  val basePreview =
    remember(btcEntry, btcSl) {
      com.example.domain.math.QuickTradeCalculator.estimatePreviewLiquidation(
        entryPrice = btcEntry,
        stopLossPrice = btcSl,
        contract = exampleContract,
        riskTiers = exampleTiers,
        safetyBuffer = com.example.domain.math.QuickTradeCalculator.DEFAULT_SAFETY_BUFFER,
      )
    }
  val adjustedPreview =
    remember(btcEntry, btcSl, effectiveBuffer) {
      com.example.domain.math.QuickTradeCalculator.estimatePreviewLiquidation(
        entryPrice = btcEntry,
        stopLossPrice = btcSl,
        contract = exampleContract,
        riskTiers = exampleTiers,
        safetyBuffer = effectiveBuffer,
      )
    }

  val baseRes = (baseOutcome as? com.example.domain.model.CalculationOutcome.Valid)?.result
  val adjRes = (adjustedOutcome as? com.example.domain.model.CalculationOutcome.Valid)?.result
  val adjRejected = adjustedOutcome as? com.example.domain.model.CalculationOutcome.Rejected

  val offsetSign = if (offsetPct > 0.00001) "+" else ""
  val offsetLabel = "$offsetSign${String.format(java.util.Locale.US, "%.2f", offsetPct)}%"
  val effectivePct = effectiveBuffer * 100.0
  val isTighter = offsetPct < -0.0001
  val isDanger = effectivePct < 0.15 || adjustedPreview.isSlCrossed || adjRejected != null
  val accentColor =
    when {
      isDanger -> tradingColors.shortAccent
      isTighter -> tradingColors.longAccent
      offsetPct > 0.0001 -> tradingColors.consoleInfo
      else -> MaterialTheme.colorScheme.primary
    }

  // Dynamic slider window expands smoothly if the user types any % outside [-1, +3]
  val sliderMin =
    minOf(
      com.example.domain.math.QuickTradeCalculator.DEFAULT_SLIDER_MIN_OFFSET_PCT,
      kotlin.math.floor(offsetPct - 0.5),
    ).toFloat()
  val sliderMax =
    maxOf(
      com.example.domain.math.QuickTradeCalculator.DEFAULT_SLIDER_MAX_OFFSET_PCT,
      kotlin.math.ceil(offsetPct + 0.5),
    ).toFloat()

  val cardShape = RoundedCornerShape(28.dp)
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .liquidGlassSurface(
          shape = cardShape,
          specularAccent = accentColor,
        )
        .pulsingGlowBorder(
          color = accentColor,
          cornerRadius = 28.dp,
          isActive = isDanger,
          minAlpha = 0.18f,
          maxAlpha = 0.65f,
          durationMs = 1500,
        )
        .testTag("settings_liquidation_distance_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header + effective buffer badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Distancia de Liquidación",
            style = MaterialTheme.typography.titleLarge,
          )
          Text(
            text = "Sin límite de % · base 0.50% (validaciones activas)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          color = accentColor.copy(alpha = 0.15f),
          shape = CircleShape,
        ) {
          Text(
            text = "Buf ${String.format(java.util.Locale.US, "%.2f", effectivePct)}%",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }
      }

      // Hero offset readout + free-form editable % field + 48dp - / + steppers
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = offsetLabel,
            fontFamily = com.example.ui.theme.PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 30.sp,
            letterSpacing = (-1.0).sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("liq_offset_value_text"),
          )
          Text(
            text =
              when {
                adjustedPreview.isSlCrossed -> "cruza el SL"
                isTighter -> "más cerca del SL"
                offsetPct > 0.0001 -> "más lejos del SL"
                else -> "distancia base"
              },
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.5.sp,
            color = accentColor,
            maxLines = 1,
          )
        }

        // Editable free-form % field (any finite number allowed)
        OutlinedTextField(
          value = draftText,
          onValueChange = { raw ->
            val filtered = raw.filter { it.isDigit() || it == '-' || it == '.' || it == ',' }
            val normalized = filtered.replace(',', '.')
            // Ensure at most one leading '-' and one '.'
            val minusCount = normalized.count { it == '-' }
            val dotCount = normalized.count { it == '.' }
            val validMinus = minusCount == 0 || (minusCount == 1 && normalized.startsWith('-'))
            if (validMinus && dotCount <= 1) {
              draftText = filtered
              if (normalized.isEmpty() || normalized == "-" || normalized == "." || normalized == "-.") {
                inputError = null
              } else {
                val parsed = normalized.toDoubleOrNull()
                if (parsed != null && parsed.isFinite()) {
                  inputError = null
                  onOffsetChanged(parsed)
                } else {
                  inputError = "Número inválido"
                }
              }
            }
          },
          singleLine = true,
          isError = inputError != null,
          label = { Text("Ajuste", fontSize = 10.sp) },
          suffix = {
            Text(
              "%",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          textStyle =
            TextStyle(
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            ),
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Number,
              imeAction = ImeAction.Done,
            ),
          keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.width(102.dp).testTag("liq_offset_input"),
        )
      }

      inputError?.let { err ->
        Text(
          text = err,
          style = MaterialTheme.typography.labelSmall,
          color = tradingColors.shortAccent,
        )
      }

      // Steppers + dynamic calibrated ruler slider
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = CircleShape,
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f), CircleShape)
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOffsetChanged(offsetPct - 0.05)
              }
              .testTag("liq_offset_minus_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = "−",
              fontSize = 20.sp,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          com.example.ui.components.CalibratedRulerSlider(
            value = offsetPct.toFloat(),
            valueRange = sliderMin..sliderMax,
            onValueChange = { onOffsetChanged(kotlin.math.round(it.toDouble() * 20.0) / 20.0) },
            activeColor = accentColor,
            zeroMarkerValue = 0f,
            testTag = "liq_offset_slider",
          )
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${String.format(java.util.Locale.US, "%.1f", sliderMin)}%",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
            Text(
              text = "0% base",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
            Text(
              text = "+${String.format(java.util.Locale.US, "%.1f", sliderMax)}%",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
          }
        }

        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = CircleShape,
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f), CircleShape)
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOffsetChanged(offsetPct + 0.05)
              }
              .testTag("liq_offset_plus_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = "+",
              fontSize = 20.sp,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      // Quick preset chips covering tighter through wide offsets
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        listOf(-1.0, -0.35, 0.0, 0.50, 2.0).forEach { preset ->
          val isSel = kotlin.math.abs(offsetPct - preset) < 0.005
          val label =
            when {
              preset == 0.0 -> "0%"
              preset > 0.0 ->
                if (preset % 1.0 == 0.0) "+${preset.toInt()}%"
                else "+${String.format(java.util.Locale.US, "%.2f", preset)}%"
              else ->
                if (preset % 1.0 == 0.0) "${preset.toInt()}%"
                else "${String.format(java.util.Locale.US, "%.2f", preset)}%"
            }
          Surface(
            color =
              if (isSel) accentColor.copy(alpha = 0.18f)
              else MaterialTheme.colorScheme.surface,
            shape = CircleShape,
            modifier =
              Modifier.weight(1f)
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .border(
                  width = 1.dp,
                  color =
                    if (isSel) accentColor.copy(alpha = 0.7f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                  shape = CircleShape,
                )
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onOffsetChanged(preset)
                },
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.5.sp,
                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                color = if (isSel) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
              )
            }
          }
        }
      }

      if (effectivePct < 0.15) {
        Text(
          text = "Aviso: margen muy ajustado (< 0.15%). Un deslizamiento rápido en mercado podría acercar la liquidación al SL.",
          style = MaterialTheme.typography.bodySmall,
          color = tradingColors.shortAccent,
          fontWeight = FontWeight.SemiBold,
        )
      }

      // Live BTC Real-Price Visual Chart Preview Box (concentric inner radius: 28dp - 12dp ≈ 16dp)
      val innerGlass = LocalLiquidGlassPalette.current
      Surface(
        color = innerGlass.tertiaryFill.copy(alpha = if (innerGlass.isLight) 0.52f else 0.36f),
        shape = RoundedCornerShape(16.dp),
        modifier =
          Modifier.fillMaxWidth()
            .border(
              0.75.dp,
              innerGlass.separator.copy(alpha = 0.5f),
              RoundedCornerShape(16.dp),
            )
            .testTag("liq_btc_example_box"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Previsualización gráfica BTCUSDT",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    "Entry $${com.example.domain.math.QuickTradeCalculator.formatPrice(btcEntry, 1)} · SL ${if (previewDirection == com.example.domain.model.TradeDirection.LONG) "-" else "+"}${String.format(java.util.Locale.US, "%.1f", previewSlPct)}% ($${com.example.domain.math.QuickTradeCalculator.formatPrice(btcSl, 1)})",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            // Direction + Stop Loss test distance segmented selectors
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              val dirItems = remember { com.example.domain.model.TradeDirection.entries }
              IosSegmentedControl(
                items = dirItems,
                selectedIndex = dirItems.indexOf(previewDirection).coerceAtLeast(0),
                onSelect = { _, dir -> previewDirection = dir },
                containerHeight = 48.dp,
                modifier = Modifier.weight(1.1f),
              ) { dir, sel ->
                val dColor =
                  if (dir == com.example.domain.model.TradeDirection.LONG) tradingColors.longAccent
                  else tradingColors.shortAccent
                Text(
                  text = dir.label,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.5.sp,
                  fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                  color = if (sel) dColor else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
              }

              val slOptions = remember { listOf(0.5, 1.0, 2.0) }
              IosSegmentedControl(
                items = slOptions,
                selectedIndex = slOptions.indexOf(previewSlPct).coerceAtLeast(1),
                onSelect = { _, slOpt -> previewSlPct = slOpt },
                containerHeight = 48.dp,
                modifier = Modifier.weight(1f),
              ) { slOpt, sel ->
                val slLabel =
                  if (slOpt % 1.0 == 0.0) "${slOpt.toInt()}%"
                  else "${String.format(java.util.Locale.US, "%.1f", slOpt)}%"
                Text(
                  text = "SL $slLabel",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.sp,
                  fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                  color =
                    if (sel) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
              }
            }
          }

          // Live Visual Chart
          com.example.ui.components.LiquidationPreviewChart(
            direction = previewDirection,
            entryPrice = btcEntry,
            stopLossPrice = btcSl,
            baseLiqPrice = baseRes?.liquidationPrice ?: basePreview.liquidationPrice,
            adjustedLiqPrice = adjRes?.liquidationPrice ?: adjustedPreview.liquidationPrice,
            isSlCrossed = adjustedPreview.isSlCrossed,
            statusWarning = adjustedPreview.statusWarning,
            isLiveBtc = isLiveBtc,
            accentColor = accentColor,
          )

          // Twin Base vs Adjusted Comparison Cards
          val displayBaseLiq = baseRes?.liquidationPrice ?: basePreview.liquidationPrice
          val displayBaseLev = baseRes?.leverage ?: basePreview.leverage
          val displayAdjLiq = adjRes?.liquidationPrice ?: adjustedPreview.liquidationPrice
          val displayAdjLev = adjRes?.leverage ?: adjustedPreview.leverage

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            // Base card
            Surface(
              color = tradingColors.cardElevated,
              shape = RoundedCornerShape(18.dp),
              modifier =
                Modifier.weight(1f)
                  .border(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                    RoundedCornerShape(18.dp),
                  ),
            ) {
              Column(
                modifier = Modifier.padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Text(
                  text = "Base (0.50%)",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = displayBaseLev?.let { "${it}x" } ?: "—",
                  fontFamily = com.example.ui.theme.PlusJakartaSansFontFamily,
                  fontSize = 22.sp,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text =
                    displayBaseLiq?.let {
                      "Liq $${com.example.domain.math.QuickTradeCalculator.formatPrice(it, 1)}"
                    } ?: "Liq —",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (displayBaseLiq != null) {
                  val baseDist = kotlin.math.abs(btcSl - displayBaseLiq)
                  val baseDistPct = (baseDist / btcEntry) * 100.0
                  Text(
                    text = "SL→Liq ${String.format(java.util.Locale.US, "%.2f", baseDistPct)}% ($${com.example.domain.math.QuickTradeCalculator.formatPrice(baseDist, 0)})",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            // Adjusted card
            Surface(
              color =
                when {
                  isDanger -> tradingColors.shortAccent.copy(alpha = 0.12f)
                  isTighter -> tradingColors.longAccent.copy(alpha = 0.14f)
                  else -> tradingColors.cardElevated
                },
              shape = RoundedCornerShape(18.dp),
              modifier =
                Modifier.weight(1f)
                  .border(
                    1.dp,
                    accentColor.copy(alpha = 0.55f),
                    RoundedCornerShape(18.dp),
                  ),
            ) {
              Column(
                modifier = Modifier.padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Text(
                  text = "Ajustado ($offsetLabel)",
                  style = MaterialTheme.typography.labelSmall,
                  color = accentColor,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                val levDiff =
                  if (displayAdjLev != null && displayBaseLev != null) displayAdjLev - displayBaseLev
                  else null
                Row(
                  verticalAlignment = Alignment.Bottom,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = displayAdjLev?.takeIf { it > 0 }?.let { "${it}x" } ?: "<1x / —",
                    fontFamily = com.example.ui.theme.PlusJakartaSansFontFamily,
                    fontSize = 22.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                  )
                  if (levDiff != null && levDiff != 0 && (displayAdjLev ?: 0) > 0) {
                    Text(
                      text = "${if (levDiff > 0) "+" else ""}${levDiff}x",
                      fontFamily = JetBrainsMonoFontFamily,
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Bold,
                      color = accentColor,
                      modifier = Modifier.padding(bottom = 3.dp),
                    )
                  }
                }
                Text(
                  text =
                    displayAdjLiq?.let {
                      "Liq $${com.example.domain.math.QuickTradeCalculator.formatPrice(it, 1)}"
                    } ?: "Liq no válida",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  color = accentColor,
                )
                if (displayAdjLiq != null) {
                  val adjDist = kotlin.math.abs(btcSl - displayAdjLiq)
                  val adjDistPct = (adjDist / btcEntry) * 100.0
                  val distPrefix = if (adjustedPreview.isSlCrossed) "Cruza " else "SL→Liq "
                  Text(
                    text = "$distPrefix${String.format(java.util.Locale.US, "%.2f", adjDistPct)}% ($${com.example.domain.math.QuickTradeCalculator.formatPrice(adjDist, 0)})",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    color = accentColor,
                  )
                }
              }
            }
          }

          adjRejected?.let { rej ->
            Text(
              text = "Rechazada al operar: ${rej.reason}",
              style = MaterialTheme.typography.bodySmall,
              fontSize = 10.sp,
              color = tradingColors.shortAccent,
              fontWeight = FontWeight.Medium,
            )
          }
        }
      }

      statusMessage?.let { msg ->
        Text(
          text = msg,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
      }

      OutlinedButton(
        onClick = onReset,
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("liq_offset_reset_button"),
      ) {
        Text(
          text = "Restablecer distancia original (0% · Buffer 0.50%)",
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}
