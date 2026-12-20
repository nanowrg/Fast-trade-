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
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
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
import androidx.compose.ui.platform.LocalContext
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
  onRevealActiveBitgetCredentials: () -> Unit = {},
  onBitunixApiKeyChanged: (String) -> Unit,
  onBitunixSecretKeyChanged: (String) -> Unit,
  onSaveBitunixCredentials: () -> Unit,
  onClearBitunixCredentials: () -> Unit,
  onToggleAlerts: (Boolean) -> Unit,
  onToggleBackgroundSync: (Boolean) -> Unit,
  onRiskPresetInputChanged: (Int, String) -> Unit,
  onSaveRiskPresets: () -> Unit,
  onResetRiskPresets: () -> Unit,
  onSelectIconStyle: (AppIconStyle) -> Unit,
  onSelectTheme: (String) -> Unit,
) {
  BackHandler(onBack = onBack)

  val tradingColors = LocalTradingColors.current
  val context = LocalContext.current
  val copyToClipboard: (String, String) -> Unit = { label, value ->
    if (value.isNotBlank()) {
      val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
      cm?.setPrimaryClip(ClipData.newPlainText(label, value))
      Toast.makeText(context, "$label copiada", Toast.LENGTH_SHORT).show()
    }
  }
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
          shape = RoundedCornerShape(24.dp),
          tonalElevation = 2.dp,
          modifier = Modifier.fillMaxWidth(),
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
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  CredentialCardHeader(
                    title = stringResource(R.string.settings_credentials_title),
                    isActive = uiState.hasBitgetCredentials,
                  )

                  if (uiState.isBitgetFromBuildConfig && uiState.apiKeyInput.isBlank()) {
                    Surface(
                      color = tradingColors.consoleInfo.copy(alpha = 0.12f),
                      shape = RoundedCornerShape(14.dp),
                      modifier =
                        Modifier.fillMaxWidth()
                          .border(
                            1.dp,
                            tradingColors.consoleInfo.copy(alpha = 0.35f),
                            RoundedCornerShape(14.dp),
                          ),
                    ) {
                      Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        Text(
                          text =
                            "Las claves activas vienen de los Secrets de compilación (no de DataStore).",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurface,
                        )
                        OutlinedButton(
                          onClick = onRevealActiveBitgetCredentials,
                          shape = CircleShape,
                          modifier = Modifier.heightIn(min = 48.dp).testTag("settings_reveal_bitget_button"),
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                          )
                          Spacer(modifier = Modifier.width(6.dp))
                          Text("Cargar para ver/copiar")
                        }
                      }
                    }
                  }

                  OutlinedTextField(
                    value = uiState.apiKeyInput,
                    onValueChange = onApiKeyChanged,
                    label = { Text("API Key (ACCESS-KEY)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions =
                      KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    trailingIcon = {
                      if (uiState.apiKeyInput.isNotBlank()) {
                        IconButton(
                          onClick = { copyToClipboard("API Key", uiState.apiKeyInput) },
                          modifier = Modifier.testTag("settings_copy_api_key_button"),
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copiar API Key",
                          )
                        }
                      }
                    },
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
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        if (uiState.secretKeyInput.isNotBlank()) {
                          IconButton(
                            onClick = { copyToClipboard("Secret Key", uiState.secretKeyInput) },
                            modifier = Modifier.testTag("settings_copy_secret_button"),
                          ) {
                            Icon(
                              imageVector = Icons.Rounded.ContentCopy,
                              contentDescription = "Copiar Secret Key",
                            )
                          }
                        }
                        IconButton(onClick = { showBitgetSecret = !showBitgetSecret }) {
                          Icon(
                            imageVector =
                              if (showBitgetSecret) Icons.Rounded.VisibilityOff
                              else Icons.Rounded.Visibility,
                            contentDescription =
                              if (showBitgetSecret) "Ocultar secret" else "Mostrar secret",
                          )
                        }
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
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        if (uiState.passphraseInput.isNotBlank()) {
                          IconButton(
                            onClick = { copyToClipboard("Passphrase", uiState.passphraseInput) },
                            modifier = Modifier.testTag("settings_copy_passphrase_button"),
                          ) {
                            Icon(
                              imageVector = Icons.Rounded.ContentCopy,
                              contentDescription = "Copiar Passphrase",
                            )
                          }
                        }
                        IconButton(onClick = { showBitgetPassphrase = !showBitgetPassphrase }) {
                          Icon(
                            imageVector =
                              if (showBitgetPassphrase) Icons.Rounded.VisibilityOff
                              else Icons.Rounded.Visibility,
                            contentDescription =
                              if (showBitgetPassphrase) "Ocultar passphrase" else "Mostrar passphrase",
                          )
                        }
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
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  CredentialCardHeader(
                    title = stringResource(R.string.settings_bitunix_credentials_title),
                    isActive = uiState.hasBitunixCredentials,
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
          shape = RoundedCornerShape(24.dp),
          tonalElevation = 2.dp,
          modifier = Modifier.fillMaxWidth(),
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
          shape = RoundedCornerShape(24.dp),
          tonalElevation = 2.dp,
          modifier = Modifier.fillMaxWidth(),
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
          shape = RoundedCornerShape(24.dp),
          tonalElevation = 2.dp,
          modifier = Modifier.fillMaxWidth(),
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

        // Section 4: App Launcher Icon Style (Bitget × Bitunix Fusion)
        Surface(
          color = tradingColors.cardElevated,
          shape = RoundedCornerShape(24.dp),
          tonalElevation = 2.dp,
          modifier = Modifier.fillMaxWidth(),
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
          shape = RoundedCornerShape(24.dp),
          tonalElevation = 2.dp,
          modifier = Modifier.fillMaxWidth(),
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
private fun CredentialCardHeader(title: String, isActive: Boolean) {
  val tradingColors = LocalTradingColors.current
  val statusColor = if (isActive) tradingColors.longAccent else tradingColors.consoleWarn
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
        if (isActive) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = statusColor,
            modifier = Modifier.size(13.dp),
          )
        }
        Text(
          text = if (isActive) "Activas" else "Sin configurar",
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
