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
import com.example.ui.components.exchangeBrandColor
import com.example.ui.components.terminalAmbientGlow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.TerminalThemePreset
import com.example.ui.theme.TerminalThemes
import com.example.ui.viewmodel.QuickTradeUiState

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
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = CircleShape,
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .clickable {
                  focusManager.clearFocus()
                  onBack()
                }
                .testTag("settings_back_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Volver",
                tint = MaterialTheme.colorScheme.onSurface,
              )
            }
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
        Surface(
          color = tradingColors.cardElevated,
          shape = RoundedCornerShape(28.dp),
          modifier =
            Modifier.fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f), RoundedCornerShape(28.dp)),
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

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ExchangeId.entries.forEach { ex ->
                val selected = ex == uiState.selectedExchange
                val brandColor = exchangeBrandColor(ex, uiState.selectedTheme.isLight)
                Surface(
                  color =
                    if (selected) brandColor.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surfaceContainer,
                  shape = CircleShape,
                  modifier =
                    Modifier.weight(1f)
                      .heightIn(min = 48.dp)
                      .clip(CircleShape)
                      .border(
                        width = if (selected) 2.dp else 1.dp,
                        color =
                          if (selected) brandColor
                          else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        shape = CircleShape,
                      )
                      .clickable { onSelectExchange(ex) }
                      .testTag("settings_exchange_${ex.id}"),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 10.dp),
                  ) {
                    ExchangeBrandEmblem(
                      exchange = ex,
                      brandColor = brandColor,
                      size = 20.dp,
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                      text = ex.displayName,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                      color = brandColor,
                    )
                  }
                }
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
              Surface(
                color = tradingColors.cardElevated,
                shape = RoundedCornerShape(28.dp),
                modifier =
                  Modifier.fillMaxWidth()
                    .border(
                      1.dp,
                      MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                      RoundedCornerShape(28.dp),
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
              Surface(
                color = tradingColors.cardElevated,
                shape = RoundedCornerShape(28.dp),
                modifier =
                  Modifier.fillMaxWidth()
                    .border(
                      1.dp,
                      MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                      RoundedCornerShape(28.dp),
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

        // Section 3: Trade Alerts (Position Open & Stop Loss Close)
        Surface(
          color = tradingColors.cardElevated,
          shape = RoundedCornerShape(28.dp),
          modifier =
            Modifier.fillMaxWidth()
              .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                RoundedCornerShape(28.dp),
              ),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f).padding(end = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = stringResource(R.string.settings_alerts_title),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Avisar al abrir operación o al cerrarse por Stop Loss",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = uiState.alertsEnabled,
              onCheckedChange = onToggleAlerts,
              modifier = Modifier.testTag("settings_alerts_switch"),
            )
          }
        }

        // Section 3b: Continuous 24/7 Background Equity Curve Sync
        Surface(
          color = tradingColors.cardElevated,
          shape = RoundedCornerShape(28.dp),
          modifier =
            Modifier.fillMaxWidth()
              .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                RoundedCornerShape(28.dp),
              ),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f).padding(end = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Sync,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "Historial continuo (24/7)",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Guardar snapshots de balance cada 15 min aunque cierres la app",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = uiState.backgroundSyncEnabled,
              onCheckedChange = onToggleBackgroundSync,
              modifier = Modifier.testTag("settings_background_sync_switch"),
            )
          }
        }

        // Section 3c: Configurable 3 quick % Riesgo options
        Surface(
          color = tradingColors.cardElevated,
          shape = RoundedCornerShape(28.dp),
          modifier =
            Modifier.fillMaxWidth()
              .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                RoundedCornerShape(28.dp),
              ),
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
        Surface(
          color = tradingColors.cardElevated,
          shape = RoundedCornerShape(28.dp),
          modifier =
            Modifier.fillMaxWidth()
              .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                RoundedCornerShape(28.dp),
              ),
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
        Surface(
          color = tradingColors.cardElevated,
          shape = RoundedCornerShape(28.dp),
          modifier =
            Modifier.fillMaxWidth()
              .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                RoundedCornerShape(28.dp),
              ),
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

        Spacer(modifier = Modifier.height(12.dp))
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
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (isActive && !hasError) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = statusColor,
            modifier = Modifier.size(13.dp),
          )
        }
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
  var previewDirection by remember {
    mutableStateOf(com.example.domain.model.TradeDirection.LONG)
  }

  val isLiveBtc = btcReferencePrice != null && btcReferencePrice > 0.0
  val btcEntry = (btcReferencePrice?.takeIf { it > 0.0 } ?: 95_000.0)
  val btcSlPct = 0.01 // 1.00% Stop Loss example distance
  val btcSl =
    when (previewDirection) {
      com.example.domain.model.TradeDirection.LONG -> btcEntry * (1.0 - btcSlPct)
      com.example.domain.model.TradeDirection.SHORT -> btcEntry * (1.0 + btcSlPct)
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

  val baseRes = (baseOutcome as? com.example.domain.model.CalculationOutcome.Valid)?.result
  val adjRes = (adjustedOutcome as? com.example.domain.model.CalculationOutcome.Valid)?.result
  val offsetSign = if (offsetPct > 0.0001) "+" else ""
  val offsetLabel = "$offsetSign${String.format(java.util.Locale.US, "%.2f", offsetPct)}%"
  val effectivePct = effectiveBuffer * 100.0
  val isTighter = offsetPct < -0.001
  val accentColor =
    when {
      effectivePct < 0.15 -> tradingColors.shortAccent
      isTighter -> tradingColors.longAccent
      offsetPct > 0.001 -> tradingColors.consoleInfo
      else -> MaterialTheme.colorScheme.primary
    }

  val cardShape = RoundedCornerShape(28.dp)
  Surface(
    color = tradingColors.cardElevated,
    shape = cardShape,
    modifier =
      Modifier.fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f), cardShape)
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
            text = "Ajusta el margen extra entre SL y Liquidación (base 0.50%)",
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

      // Hero offset readout + 48dp - / + steppers
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = offsetLabel,
            fontFamily = com.example.ui.theme.PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 34.sp,
            letterSpacing = (-1.0).sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("liq_offset_value_text"),
          )
          Text(
            text =
              when {
                isTighter -> "más cerca"
                offsetPct > 0.001 -> "más lejos"
                else -> "base"
              },
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            color = accentColor,
            modifier = Modifier.padding(bottom = 7.dp),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = CircleShape,
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f), CircleShape)
                .clickable { onOffsetChanged(offsetPct - 0.05) }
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
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = CircleShape,
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f), CircleShape)
                .clickable { onOffsetChanged(offsetPct + 0.05) }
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
      }

      // Signature calibrated ruler slider (-0.50% to +2.00%)
      com.example.ui.components.CalibratedRulerSlider(
        value = offsetPct.toFloat(),
        valueRange =
          com.example.domain.math.QuickTradeCalculator.MIN_SAFETY_BUFFER_OFFSET_PCT.toFloat()..
            com.example.domain.math.QuickTradeCalculator.MAX_SAFETY_BUFFER_OFFSET_PCT.toFloat(),
        onValueChange = { onOffsetChanged(it.toDouble()) },
        activeColor = accentColor,
        zeroMarkerValue = 0f,
        testTag = "liq_offset_slider",
      )

      // Preset chips + Reset
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        listOf(-0.40, -0.25, 0.0, 0.25, 0.50).forEach { preset ->
          val isSel = kotlin.math.abs(offsetPct - preset) < 0.005
          val label =
            when {
              preset == 0.0 -> "0%"
              preset > 0.0 -> "+${String.format(java.util.Locale.US, "%.2f", preset)}%"
              else -> "${String.format(java.util.Locale.US, "%.2f", preset)}%"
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
                .clickable { onOffsetChanged(preset) },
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

      // Live BTC Real-Price Example Box
      Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        modifier =
          Modifier.fillMaxWidth()
            .border(
              1.dp,
              MaterialTheme.colorScheme.outline.copy(alpha = 0.24f),
              RoundedCornerShape(22.dp),
            )
            .testTag("liq_btc_example_box"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Ejemplo real BTCUSDT",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  "${if (isLiveBtc) "En vivo" else "Ref."} Entry $${com.example.domain.math.QuickTradeCalculator.formatPrice(btcEntry, 1)} · SL ${if (previewDirection == com.example.domain.model.TradeDirection.LONG) "-1%" else "+1%"} ($${com.example.domain.math.QuickTradeCalculator.formatPrice(btcSl, 1)})",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              com.example.domain.model.TradeDirection.entries.forEach { dir ->
                val sel = dir == previewDirection
                val dColor =
                  if (dir == com.example.domain.model.TradeDirection.LONG) tradingColors.longAccent
                  else tradingColors.shortAccent
                Surface(
                  color = if (sel) dColor.copy(alpha = 0.18f) else tradingColors.cardElevated,
                  shape = CircleShape,
                  modifier =
                    Modifier.heightIn(min = 48.dp)
                      .clip(CircleShape)
                      .border(
                        1.dp,
                        if (sel) dColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        CircleShape,
                      )
                      .clickable { previewDirection = dir },
                ) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 10.dp),
                  ) {
                    Text(
                      text = dir.label,
                      fontFamily = JetBrainsMonoFontFamily,
                      fontSize = 9.5.sp,
                      fontWeight = FontWeight.Bold,
                      color = if (sel) dColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }

          if (baseRes != null && adjRes != null) {
            val baseDist = kotlin.math.abs(btcSl - baseRes.liquidationPrice)
            val baseDistPct = (baseDist / btcEntry) * 100.0
            val adjDist = kotlin.math.abs(btcSl - adjRes.liquidationPrice)
            val adjDistPct = (adjDist / btcEntry) * 100.0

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
                    text = "${baseRes.leverage}x",
                    fontFamily = com.example.ui.theme.PlusJakartaSansFontFamily,
                    fontSize = 22.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "Liq $${com.example.domain.math.QuickTradeCalculator.formatPrice(baseRes.liquidationPrice, 1)}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = "SL→Liq ${String.format(java.util.Locale.US, "%.2f", baseDistPct)}% ($${com.example.domain.math.QuickTradeCalculator.formatPrice(baseDist, 0)})",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              // Adjusted card
              Surface(
                color =
                  if (isTighter) tradingColors.longAccent.copy(alpha = 0.14f)
                  else tradingColors.cardElevated,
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
                  )
                  val levDiff = adjRes.leverage - baseRes.leverage
                  Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(
                      text = "${adjRes.leverage}x",
                      fontFamily = com.example.ui.theme.PlusJakartaSansFontFamily,
                      fontSize = 22.sp,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (levDiff != 0) {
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
                    text = "Liq $${com.example.domain.math.QuickTradeCalculator.formatPrice(adjRes.liquidationPrice, 1)}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                  )
                  Text(
                    text = "SL→Liq ${String.format(java.util.Locale.US, "%.2f", adjDistPct)}% ($${com.example.domain.math.QuickTradeCalculator.formatPrice(adjDist, 0)})",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    color = accentColor,
                  )
                }
              }
            }

            com.example.ui.components.ComparisonLiquidationTrack(
              direction = previewDirection,
              entryPrice = btcEntry,
              stopLossPrice = btcSl,
              baseLiqPrice = baseRes.liquidationPrice,
              adjustedLiqPrice = adjRes.liquidationPrice,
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
