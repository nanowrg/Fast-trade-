package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.math.QuickTradeCalculator
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.EquityRange
import com.example.domain.model.ExchangeId
import com.example.domain.model.ExposedRiskSummary
import com.example.domain.model.LogLevel
import com.example.domain.model.OpenPosition
import com.example.domain.model.OrderCalculationResult
import com.example.domain.model.PendingOrder
import com.example.domain.model.TradeDirection
import androidx.compose.foundation.layout.navigationBarsPadding
import com.example.ui.components.AccountEquityCurveCard
import com.example.ui.components.ExchangeBrandEmblem
import com.example.ui.components.LiquidGlassAmbientBackdrop
import com.example.ui.components.OdometerText
import com.example.ui.components.PulsingStatusDot
import com.example.ui.components.SafetyDistanceBar
import com.example.ui.components.exchangeBrandColor
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.liquidShimmerSweep
import com.example.ui.components.pressScale
import com.example.ui.components.pulsingGlowBorder
import com.example.ui.components.rememberBreathingBorderColor
import com.example.ui.components.springPress
import com.example.ui.components.terminalAmbientGlow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.LocalTradingColors
import com.example.ui.viewmodel.InlineTradeStatus
import com.example.ui.viewmodel.MainTab
import com.example.ui.viewmodel.QuickTradeUiState
import com.example.ui.viewmodel.TickerStatus
import com.example.ui.viewmodel.TradeAlertBanner
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay

@Composable
fun QuickTradeScreen(
  uiState: QuickTradeUiState,
  onSelectTab: (MainTab) -> Unit,
  onSelectExchange: (ExchangeId) -> Unit,
  onToggleEquityCurve: () -> Unit,
  onSelectEquityRange: (EquityRange) -> Unit,
  onOpenSettings: () -> Unit,
  onOpenPairSheet: () -> Unit,
  onToggleFavorite: (String) -> Unit,
  onEntryChanged: (String) -> Unit,
  onStopLossChanged: (String) -> Unit,
  onRiskPctChanged: (String) -> Unit,
  onMarketClicked: () -> Unit,
  onCalculateClicked: () -> Unit,
  onExecuteLimitClicked: () -> Unit,
  onRequestClosePosition: (OpenPosition) -> Unit,
  onDismissClosePosition: () -> Unit,
  onConfirmClosePosition: () -> Unit,
  onCancelPendingOrder: (PendingOrder) -> Unit,
  onSelectPair: (String) -> Unit,
  onDismissPairSheet: () -> Unit,
  onDismissConfirmModal: () -> Unit,
  onConfirmExecuteOrder: () -> Unit,
  onDismissAlertBanner: () -> Unit,
  onPositionTimeframeSelected: (OpenPosition, ChartTimeframe) -> Unit = { _, _ -> },
) {
  if (uiState.activeTab != MainTab.TRADE) {
    BackHandler { onSelectTab(MainTab.TRADE) }
  }

  val hasOpenPositions = uiState.openPositions.isNotEmpty()
  val hasPendingOrders = uiState.pendingOrders.isNotEmpty()
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
  val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
  val backgroundInteraction = remember { MutableInteractionSource() }

  LaunchedEffect(
    uiState.isPairSheetVisible,
    uiState.isConfirmModalVisible,
    uiState.positionToConfirmClose != null,
  ) {
    if (
      uiState.isPairSheetVisible ||
        uiState.isConfirmModalVisible ||
        uiState.positionToConfirmClose != null
    ) {
      focusManager.clearFocus()
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
    bottomBar = {
      if (!isImeVisible) {
        val totalOpsCount = uiState.openPositions.size + uiState.pendingOrders.size
        val pillPulseColor =
          when {
            hasOpenPositions ->
              if (uiState.totalUnrealizedPnl >= 0.0) tradingColors.longAccent
              else tradingColors.shortAccent
            hasPendingOrders -> tradingColors.consoleWarn
            uiState.tickerStatus == TickerStatus.LIVE -> tradingColors.longAccent
            else -> MaterialTheme.colorScheme.outline
          }
        val pillShouldPulse =
          hasOpenPositions || hasPendingOrders || uiState.tickerStatus == TickerStatus.LIVE

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 24.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.widthIn(max = 310.dp)
                .fillMaxWidth()
                .shadow(
                  elevation = 16.dp,
                  shape = CircleShape,
                  ambientColor = Color.Black.copy(alpha = 0.72f),
                  spotColor = pillPulseColor.copy(alpha = 0.25f),
                )
                .liquidGlassSurface(
                  shape = CircleShape,
                  elevated = true,
                  borderWidth = 1.dp,
                )
                .pulsingGlowBorder(
                  color = pillPulseColor,
                  cornerRadius = 32.dp,
                  isActive = pillShouldPulse,
                  strokeWidth = 1.1.dp,
                  minAlpha = 0.10f,
                  maxAlpha = if (hasOpenPositions || hasPendingOrders) 0.48f else 0.30f,
                  durationMs = if (hasOpenPositions || hasPendingOrders) 1800 else 2400,
                )
                .padding(5.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().height(50.dp),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              FloatingNavPillItem(
                label = stringResource(R.string.tab_trade),
                icon = Icons.Rounded.CandlestickChart,
                selected = uiState.activeTab == MainTab.TRADE,
                accentColor = tradingColors.longAccent,
                showPulseDot = uiState.tickerStatus == TickerStatus.LIVE,
                badgeCount = 0,
                badgeColor = tradingColors.longAccent,
                onClick = {
                  focusManager.clearFocus()
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectTab(MainTab.TRADE)
                },
                modifier = Modifier.weight(1f).testTag("nav_tab_trade"),
              )

              val badgeColor =
                when {
                  hasOpenPositions ->
                    if (uiState.totalUnrealizedPnl >= 0.0) tradingColors.longAccent
                    else tradingColors.shortAccent
                  hasPendingOrders -> tradingColors.consoleWarn
                  else -> MaterialTheme.colorScheme.outline
                }

              FloatingNavPillItem(
                label = stringResource(R.string.tab_operations),
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                selected = uiState.activeTab == MainTab.OPERATIONS,
                accentColor = badgeColor,
                showPulseDot = hasOpenPositions || hasPendingOrders,
                badgeCount = totalOpsCount,
                badgeColor = badgeColor,
                onClick = {
                  focusManager.clearFocus()
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectTab(MainTab.OPERATIONS)
                },
                modifier = Modifier.weight(1f).testTag("nav_tab_operations"),
              )
            }
          }
        }
      }
    },
  ) { innerPadding ->
    LiquidGlassAmbientBackdrop(
      primaryAccent = MaterialTheme.colorScheme.primary,
      secondaryAccent =
        if (uiState.openPositions.isNotEmpty()) {
          if (uiState.totalUnrealizedPnl >= 0.0) tradingColors.longAccent
          else tradingColors.shortAccent
        } else {
          exchangeBrandColor(uiState.selectedExchange, uiState.selectedTheme.isLight)
        },
    ) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .padding(innerPadding)
            .imePadding()
          .clickable(
            interactionSource = backgroundInteraction,
            indication = null,
            onClick = { if (isImeVisible) focusManager.clearFocus() },
          ),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.widthIn(max = 620.dp)
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Shared top header with exchange switcher, real-time balance, and settings
        QuickTradeHeader(
          uiState = uiState,
          onSelectExchange = { ex ->
            focusManager.clearFocus()
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectExchange(ex)
          },
          onOpenSettings = {
            focusManager.clearFocus()
            onOpenSettings()
          },
        )

        // #10 Directional horizontal slide transition between independent tabs
        AnimatedContent(
          targetState = uiState.activeTab,
          transitionSpec = {
            val forward = targetState.ordinal > initialState.ordinal
            (slideInHorizontally(tween(180)) { w -> if (forward) w / 4 else -w / 4 } +
              fadeIn(tween(180))) togetherWith
              (slideOutHorizontally(tween(140)) { w -> if (forward) -w / 6 else w / 6 } +
                fadeOut(tween(140)))
          },
          label = "main_tab_slide",
          modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { tab ->
          when (tab) {
            MainTab.TRADE -> {
              Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                uiState.accountSyncError
                  ?.takeIf { uiState.availableBalanceUsdt == null }
                  ?.let { syncErr ->
                    Surface(
                      color = tradingColors.shortAccent.copy(alpha = 0.14f),
                      shape = RoundedCornerShape(14.dp),
                      modifier =
                        Modifier.fillMaxWidth()
                          .clip(RoundedCornerShape(14.dp))
                          .clickable { onOpenSettings() }
                          .testTag("account_sync_error_banner"),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.WarningAmber,
                          contentDescription = "Error de conexión API",
                          tint = tradingColors.shortAccent,
                          modifier = Modifier.size(18.dp),
                        )
                        Text(
                          text = "$syncErr  (Toca para revisar API)",
                          style = MaterialTheme.typography.bodySmall,
                          fontWeight = FontWeight.SemiBold,
                          color = tradingColors.shortAccent,
                          modifier = Modifier.weight(1f),
                        )
                      }
                    }
                  }

                AccountEquityCurveCard(
                  totalEquityUsdt = uiState.totalAccountEquityUsdt,
                  points = uiState.equityHistory,
                  selectedRange = uiState.equityRange,
                  expanded = uiState.isEquityCurveExpanded,
                  backgroundSyncActive =
                    uiState.backgroundSyncEnabled && uiState.hasActiveCredentials,
                  availableUsdt = uiState.availableBalanceUsdt,
                  unrealizedPnlUsdt = uiState.totalUnrealizedPnl,
                  exposedRiskUsdt = uiState.exposedRiskSummary?.totalSlRiskUsdt,
                  exchangeLabel = uiState.selectedExchange.displayName,
                  onToggleExpand = onToggleEquityCurve,
                  onSelectRange = onSelectEquityRange,
                )

                // #10 Subtle transition when switching exchange
                AnimatedContent(
                  targetState = uiState.selectedExchange,
                  transitionSpec = {
                    (slideInVertically(tween(170)) { it / 8 } + fadeIn(tween(170))) togetherWith
                      fadeOut(tween(110))
                  },
                  label = "exchange_card_switch",
                ) { _ ->
                  PairAndTickerCard(
                    uiState = uiState,
                    onOpenPairSheet = {
                      focusManager.clearFocus()
                      onOpenPairSheet()
                    },
                    onToggleFavorite = { sym ->
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onToggleFavorite(sym)
                    },
                  )
                }

                CompactThreeColumnForm(
                  uiState = uiState,
                  onEntryChanged = onEntryChanged,
                  onStopLossChanged = onStopLossChanged,
                  onRiskPctChanged = onRiskPctChanged,
                  onMarketClicked = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onMarketClicked()
                  },
                )

                ActionPillRow(
                  isCalculating = uiState.isCalculating,
                  isExecuting = uiState.isExecuting,
                  hasValidCalculation = uiState.calculationResult != null,
                  onCalculateClicked = {
                    focusManager.clearFocus()
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCalculateClicked()
                  },
                  onExecuteLimitClicked = {
                    focusManager.clearFocus()
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onExecuteLimitClicked()
                  },
                )

                uiState.lastInlineStatus?.let { status ->
                  InlineStatusCard(status = status)
                }

                // Pulsing quick link when pending LIMIT orders are waiting
                if (hasPendingOrders) {
                  val pendingColor = tradingColors.consoleWarn
                  val breathingBorder = rememberBreathingBorderColor(baseColor = pendingColor)
                  Surface(
                    color = pendingColor.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(18.dp),
                    modifier =
                      Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .border(
                          width = 1.4.dp,
                          color = breathingBorder,
                          shape = RoundedCornerShape(18.dp),
                        )
                        .clickable { onSelectTab(MainTab.OPERATIONS) }
                        .testTag("pending_orders_shortcut"),
                  ) {
                    Row(
                      modifier =
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        PulsingStatusDot(
                          color = pendingColor,
                          isActive = true,
                          dotSize = 7.dp,
                        )
                        Text(
                          text = "${uiState.pendingOrders.size} orden(es) pendiente(s)",
                          style = MaterialTheme.typography.labelLarge,
                          color = MaterialTheme.colorScheme.onSurface,
                        )
                      }
                      Text(
                        text = "Ver / Cancelar →",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = pendingColor,
                      )
                    }
                  }
                }

                uiState.exposedRiskSummary?.let { riskSummary ->
                  ExposedTotalRiskPill(summary = riskSummary)
                }

                // Only the latest open operation is shown directly on Operar; full list lives in Operaciones
                uiState.latestOpenPosition?.let { latestPos ->
                  val isLatestPos = latestPos.unrealizedPnl >= 0.0
                  val pnlColor =
                    if (isLatestPos) tradingColors.longAccent else tradingColors.shortAccent
                  Row(
                    modifier =
                      Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      PulsingStatusDot(
                        color = pnlColor,
                        isActive = true,
                        dotSize = 6.dp,
                      )
                      Text(
                        text = "Última operación abierta",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                    if (uiState.openPositions.size > 1) {
                      Text(
                        text = "Ver todas (${uiState.openPositions.size}) →",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier =
                          Modifier.clip(CircleShape)
                            .clickable { onSelectTab(MainTab.OPERATIONS) }
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                  }

                  OpenPositionCard(
                    exchange = uiState.selectedExchange,
                    position = latestPos,
                    candles = uiState.positionCandles[latestPos.id].orEmpty(),
                    timeframe = uiState.positionChartTimeframes[latestPos.id] ?: ChartTimeframe.M5,
                    isLoadingCandles = latestPos.id in uiState.loadingCandlePositionIds,
                    priceHistory = uiState.positionPriceHistory[latestPos.id].orEmpty(),
                    isClosing = latestPos.id in uiState.closingPositionIds,
                    onRequestClose = { onRequestClosePosition(latestPos) },
                    onTimeframeSelected = { tf -> onPositionTimeframeSelected(latestPos, tf) },
                  )
                }
              }
            }

            MainTab.OPERATIONS -> {
              val effectivePendingPrices =
                remember(uiState.pendingSymbolPrices, uiState.selectedPair, uiState.livePrice) {
                  val live = uiState.livePrice
                  if (live != null && live > 0.0) {
                    uiState.pendingSymbolPrices + (uiState.selectedPair to live)
                  } else {
                    uiState.pendingSymbolPrices
                  }
                }
              OperationsTabView(
                exchange = uiState.selectedExchange,
                positions = uiState.openPositions,
                positionPriceHistory = uiState.positionPriceHistory,
                positionCandles = uiState.positionCandles,
                positionChartTimeframes = uiState.positionChartTimeframes,
                loadingCandlePositionIds = uiState.loadingCandlePositionIds,
                pendingOrders = uiState.pendingOrders,
                pendingSymbolPrices = effectivePendingPrices,
                closingPositionIds = uiState.closingPositionIds,
                cancelingOrderIds = uiState.cancelingOrderIds,
                onRequestClosePosition = onRequestClosePosition,
                onCancelPendingOrder = onCancelPendingOrder,
                onTimeframeSelected = onPositionTimeframeSelected,
                selectedPair = uiState.selectedPair,
                livePrice = uiState.livePrice,
                change24hPct = uiState.change24hPct,
                isTickerLive = uiState.tickerStatus == TickerStatus.LIVE,
                pricePlace = uiState.selectedContract?.pricePlace ?: 2,
                priceEndStep = uiState.selectedContract?.priceEndStep ?: 1,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }
        }
      }

      // Real-time floating alert banner for position open / Stop Loss close
      AnimatedVisibility(
        visible = uiState.activeAlertBanner != null,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = 14.dp, vertical = 10.dp),
      ) {
        uiState.activeAlertBanner?.let { banner ->
          FloatingTradeAlertBanner(
            banner = banner,
            onDismiss = onDismissAlertBanner,
          )
        }
      }
    }
    }
  }

  if (uiState.isPairSheetVisible) {
    PairSelectorBottomSheet(
      contracts = uiState.contracts,
      selectedPair = uiState.selectedPair,
      favoritePairs = uiState.favoritePairs,
      onSelectPair = onSelectPair,
      onToggleFavorite = onToggleFavorite,
      onDismiss = onDismissPairSheet,
    )
  }

  val calcResult = uiState.calculationResult
  if (uiState.isConfirmModalVisible && calcResult != null) {
    OrderConfirmationModal(
      symbol = uiState.selectedPair,
      contract = uiState.selectedContract,
      livePrice = uiState.livePrice,
      liveBestBid = uiState.liveBestBid,
      liveBestAsk = uiState.liveBestAsk,
      executionWarning = uiState.executionWarning,
      result = calcResult,
      onDismiss = onDismissConfirmModal,
      onConfirm = onConfirmExecuteOrder,
    )
  }

  uiState.positionToConfirmClose?.let { posToClose ->
    ClosePositionConfirmDialog(
      position = posToClose,
      onDismiss = onDismissClosePosition,
      onConfirmClose = onConfirmClosePosition,
    )
  }
}

@Composable
private fun FloatingTradeAlertBanner(
  banner: TradeAlertBanner,
  onDismiss: () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  val accent = if (banner.isStopLoss) tradingColors.shortAccent else tradingColors.longAccent
  val icon = if (banner.isStopLoss) Icons.Rounded.WarningAmber else Icons.Rounded.NotificationsActive

  Box(
    modifier =
      Modifier.widthIn(max = 580.dp)
        .fillMaxWidth()
        .liquidGlassSurface(
          shape = RoundedCornerShape(24.dp),
          cornerRadius = 24.dp,
          tintColor = accent,
          tintAlpha = 0.22f,
          specularAccent = accent,
          elevated = true,
        )
        .pulsingGlowBorder(
          color = accent,
          cornerRadius = 24.dp,
          isActive = true,
          minAlpha = 0.25f,
          maxAlpha = 0.78f,
        )
        .testTag("trade_alert_banner"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        color = accent.copy(alpha = 0.16f),
        shape = CircleShape,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.padding(8.dp).size(18.dp),
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = banner.title,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = accent,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = banner.message,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 11.sp,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = "Cerrar alerta",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun InlineStatusCard(status: InlineTradeStatus) {
  val tradingColors = LocalTradingColors.current
  val color =
    when (status.level) {
      LogLevel.ERROR -> tradingColors.consoleError
      LogLevel.WARN -> tradingColors.consoleWarn
      LogLevel.SUCCESS -> tradingColors.consoleSuccess
      LogLevel.CALC -> tradingColors.consoleInfo
      LogLevel.INFO -> MaterialTheme.colorScheme.primary
    }

  Surface(
    color = color.copy(alpha = 0.12f),
    shape = RoundedCornerShape(16.dp),
    modifier =
      Modifier.fillMaxWidth()
        .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
        .testTag("inline_trade_status"),
  ) {
    Text(
      text = status.message,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 11.sp,
      lineHeight = 16.sp,
      fontWeight = FontWeight.SemiBold,
      color = color,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
    )
  }
}

@Composable
private fun QuickTradeHeader(
  uiState: QuickTradeUiState,
  onSelectExchange: (ExchangeId) -> Unit,
  onOpenSettings: () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  val brandColor = exchangeBrandColor(uiState.selectedExchange, uiState.selectedTheme.isLight)
  var exchangeMenuExpanded by remember { mutableStateOf(false) }

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    // Exchange Brand Emblem, Brand Color & Switcher
    Box {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier =
          Modifier.heightIn(min = 48.dp)
            .clip(CircleShape)
            .clickable { exchangeMenuExpanded = true }
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag("exchange_selector_button"),
      ) {
        ExchangeBrandEmblem(
          exchange = uiState.selectedExchange,
          brandColor = brandColor,
          size = 24.dp,
        )
        Text(
          text = uiState.selectedExchange.shortLabel,
          style = MaterialTheme.typography.displaySmall,
          color = brandColor,
        )
        Icon(
          imageVector = Icons.Rounded.KeyboardArrowDown,
          contentDescription = "Cambiar exchange",
          tint = brandColor,
          modifier = Modifier.size(20.dp),
        )
      }

      DropdownMenu(
        expanded = exchangeMenuExpanded,
        onDismissRequest = { exchangeMenuExpanded = false },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(18.dp),
      ) {
        ExchangeId.entries.forEach { ex ->
          val isSelected = ex == uiState.selectedExchange
          val itemBrandColor = exchangeBrandColor(ex, uiState.selectedTheme.isLight)
          DropdownMenuItem(
            leadingIcon = {
              ExchangeBrandEmblem(
                exchange = ex,
                brandColor = itemBrandColor,
                size = 20.dp,
              )
            },
            text = {
              Text(
                text = ex.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = itemBrandColor,
              )
            },
            trailingIcon = {
              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = null,
                  tint = itemBrandColor,
                  modifier = Modifier.size(18.dp),
                )
              }
            },
            onClick = {
              exchangeMenuExpanded = false
              onSelectExchange(ex)
            },
            modifier = Modifier.testTag("exchange_option_${ex.id}"),
          )
        }
      }
    }

    // Real-time Balance Pill (auto-synced in real time, no manual refresh button) & Settings
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      val hasOpen = uiState.openPositions.isNotEmpty() || abs(uiState.totalUnrealizedPnl) > 0.0
      val pnl = uiState.totalUnrealizedPnl
      val pnlColor = if (pnl >= 0.0) tradingColors.longAccent else tradingColors.shortAccent

      Box(
        modifier =
          Modifier.heightIn(min = 48.dp)
            .liquidGlassSurface(
              shape = CircleShape,
              specularAccent = if (hasOpen) pnlColor else null,
              elevated = true,
            )
            .pulsingGlowBorder(
              color = if (hasOpen) pnlColor else tradingColors.longAccent,
              cornerRadius = 24.dp,
              isActive = hasOpen,
              strokeWidth = 1.dp,
              minAlpha = 0.08f,
              maxAlpha = 0.34f,
              durationMs = 2100,
            )
            .testTag("live_balance_pill"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          Column(horizontalAlignment = Alignment.End) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = stringResource(R.string.label_available_balance),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (hasOpen) {
                val sign = if (pnl >= 0.0) "+" else "-"
                OdometerText(
                  text = "$sign$${QuickTradeCalculator.formatUsdt(abs(pnl))}",
                  style =
                    TextStyle(
                      fontFamily = JetBrainsMonoFontFamily,
                      fontWeight = FontWeight.Bold,
                      fontSize = 9.sp,
                    ),
                  color = pnlColor,
                )
              }
            }
            OdometerText(
              text =
                uiState.displayedBalanceUsdt?.let {
                  "${QuickTradeCalculator.formatUsdt(it)} USDT"
                } ?: "--- USDT",
              style =
                TextStyle(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 12.sp,
                ),
              color = if (hasOpen) pnlColor else MaterialTheme.colorScheme.onSurface,
            )
          }
          if (uiState.availableBalanceUsdt == null && uiState.isBalanceLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(12.dp),
              strokeWidth = 1.8.dp,
              color = MaterialTheme.colorScheme.primary,
            )
          } else {
            PulsingStatusDot(
              color =
                when {
                  !uiState.hasActiveCredentials -> MaterialTheme.colorScheme.onSurfaceVariant
                  uiState.accountSyncError != null -> tradingColors.shortAccent
                  hasOpen -> pnlColor
                  else -> tradingColors.longAccent
                },
              isActive = uiState.hasActiveCredentials,
              dotSize = 6.dp,
            )
          }
        }
      }

      val settingsInteraction = remember { MutableInteractionSource() }
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(48.dp)
            .springPress(settingsInteraction)
            .liquidGlassSurface(
              shape = CircleShape,
              elevated = true,
            )
            .clickable(
              interactionSource = settingsInteraction,
              indication = null,
              onClick = onOpenSettings,
            )
            .testTag("settings_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Settings,
          contentDescription = stringResource(R.string.settings_title),
          tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
        )
      }
    }
  }
}

@Composable
private fun PairAndTickerCard(
  uiState: QuickTradeUiState,
  onOpenPairSheet: () -> Unit,
  onToggleFavorite: (String) -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  val isFav = uiState.selectedPair in uiState.favoritePairs
  val contract = uiState.selectedContract
  val pricePlace = contract?.pricePlace ?: 2

  // #1 Directional tick flash when live 1s price updates
  var lastPrice by remember(uiState.selectedPair, uiState.selectedExchange) {
    mutableStateOf<Double?>(null)
  }
  var tickDirection by remember(uiState.selectedPair, uiState.selectedExchange) {
    mutableIntStateOf(0)
  }

  LaunchedEffect(uiState.livePrice) {
    val current = uiState.livePrice
    val previous = lastPrice
    if (current != null && previous != null && current != previous) {
      tickDirection = if (current > previous) 1 else -1
      lastPrice = current
      delay(280L)
      tickDirection = 0
    } else if (current != null) {
      lastPrice = current
    }
  }

  val priceColor by
    animateColorAsState(
      targetValue =
        when (tickDirection) {
          1 -> tradingColors.longAccent
          -1 -> tradingColors.shortAccent
          else -> MaterialTheme.colorScheme.onSurface
        },
      animationSpec = tween(durationMillis = 220),
      label = "ticker_flash_color",
    )

  val cardShape = RoundedCornerShape(28.dp)
  val is24hPositive = (uiState.change24hPct ?: 0.0) >= 0.0
  val entryVal = uiState.entryPriceInput.toDoubleOrNull()
  val slVal = uiState.stopLossInput.toDoubleOrNull()
  val calcResult = uiState.calculationResult
  val inferredDir: TradeDirection? =
    if (entryVal != null && slVal != null && entryVal > 0 && slVal > 0 && entryVal != slVal) {
      if (slVal < entryVal) TradeDirection.LONG else TradeDirection.SHORT
    } else null
  val slDistPct =
    if (inferredDir != null && entryVal != null && slVal != null) {
      abs(((slVal - entryVal) / entryVal) * 100.0)
    } else null

  val (statusText, statusColor) =
    when (uiState.tickerStatus) {
      TickerStatus.LIVE -> "LIVE" to tradingColors.longAccent
      TickerStatus.RATE_LIMITED -> "3s" to tradingColors.consoleWarn
      TickerStatus.ERROR -> "ERR" to tradingColors.shortAccent
      TickerStatus.CONNECTING -> "SYNC" to MaterialTheme.colorScheme.primary
    }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Left Real-Time Ticker Squircle Card: sober AMOLED obsidian with pulsing border & live price
    val glass = LocalLiquidGlassPalette.current
    val pairInteraction = remember { MutableInteractionSource() }
    val leftBgBrush =
      remember(glass.fillTop, glass.fillBottom) {
        Brush.verticalGradient(colors = listOf(glass.fillTop, glass.fillBottom))
      }
    val liveAccent =
      when {
        tickDirection == 1 -> tradingColors.longAccent
        tickDirection == -1 -> tradingColors.shortAccent
        is24hPositive -> tradingColors.longAccent
        else -> tradingColors.shortAccent
      }
    val leftTitleColor = MaterialTheme.colorScheme.onSurface
    val leftMutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val leftBorderBrush =
      remember(liveAccent, glass.specularBottom) {
        Brush.linearGradient(
          listOf(liveAccent.copy(alpha = 0.28f), glass.specularBottom)
        )
      }

    Box(
      modifier =
        Modifier.weight(1.22f)
          .heightIn(min = 126.dp)
          .springPress(pairInteraction)
          .clip(cardShape)
          .background(leftBgBrush)
          .border(1.dp, leftBorderBrush, cardShape)
          .pulsingGlowBorder(
            color = liveAccent,
            cornerRadius = 28.dp,
            isActive = uiState.tickerStatus == TickerStatus.LIVE || tickDirection != 0,
            strokeWidth = if (tickDirection != 0) 1.4.dp else 1.dp,
            minAlpha = if (tickDirection != 0) 0.28f else 0.08f,
            maxAlpha = if (tickDirection != 0) 0.65f else 0.34f,
            durationMs = if (tickDirection != 0) 260 else 2100,
          )
          .clickable(
            interactionSource = pairInteraction,
            indication = null,
            onClick = onOpenPairSheet,
          )
          .testTag("pair_selector_button"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Text(
                text = uiState.selectedPair,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = leftTitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Cambiar par",
                tint = leftMutedColor,
                modifier = Modifier.size(16.dp),
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              PulsingStatusDot(
                color = statusColor,
                isActive = uiState.tickerStatus == TickerStatus.LIVE,
                dotSize = 5.dp,
              )
              Text(
                text = "$statusText · Max ${contract?.maxLever ?: "--"}x",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.5.sp,
                color = leftMutedColor,
                maxLines = 1,
              )
            }
          }

          IconButton(
            onClick = { onToggleFavorite(uiState.selectedPair) },
            modifier = Modifier.size(48.dp).testTag("pair_favorite_button"),
          ) {
            Icon(
              imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarOutline,
              contentDescription = if (isFav) "Quitar de favoritos" else "Guardar en favoritos",
              tint =
                if (isFav) tradingColors.goldFavorite
                else leftMutedColor.copy(alpha = 0.72f),
              modifier = Modifier.size(20.dp),
            )
          }
        }

        Column(
          modifier = Modifier.padding(end = 8.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text =
              uiState.livePrice?.let {
                QuickTradeCalculator.formatPrice(
                  it,
                  pricePlace,
                  contract?.priceEndStep ?: 1,
                )
              } ?: "---",
            fontFamily = com.example.ui.theme.PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 23.sp,
            letterSpacing = (-0.8).sp,
            color = priceColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          uiState.change24hPct?.let { pct ->
            val pos = pct >= 0.0
            Text(
              text = "${if (pos) "+" else ""}${String.format(Locale.US, "%.2f", pct)}% 24h",
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 10.5.sp,
              color = if (pos) tradingColors.longAccent else tradingColors.shortAccent,
              maxLines = 1,
            )
          }
        }
      }
    }

    // Right Matte Obsidian Card: Static Leverage / Direction / SL buffer offset (sober, no loud color)
    val effBufPct =
      QuickTradeCalculator.effectiveSafetyBuffer(uiState.safetyBufferOffsetPct) * 100.0
    Box(
      modifier =
        Modifier.weight(0.95f)
          .heightIn(min = 126.dp)
          .liquidGlassSurface(
            shape = cardShape,
            specularAccent =
              if (calcResult != null) {
                when (inferredDir) {
                  TradeDirection.LONG -> tradingColors.longAccent
                  TradeDirection.SHORT -> tradingColors.shortAccent
                  null -> null
                }
              } else null,
          ),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
          Text(
            text =
              when (inferredDir) {
                TradeDirection.LONG -> "Plan LONG"
                TradeDirection.SHORT -> "Plan SHORT"
                null -> "Isolated"
              },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
          )
          Text(
            text = "Buf. Liq ${String.format(Locale.US, "%.2f", effBufPct)}%",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = calcResult?.let { "${it.leverage}" } ?: "--",
              fontFamily = com.example.ui.theme.PlusJakartaSansFontFamily,
              fontWeight = FontWeight.Normal,
              fontSize = 26.sp,
              letterSpacing = (-0.8).sp,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
            )
            Text(
              text = "x",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 12.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(bottom = 4.dp),
            )
          }
          Text(
            text =
              slDistPct?.let {
                "SL ${if (inferredDir == TradeDirection.SHORT) "+" else "-"}${String.format(Locale.US, "%.2f", it)}%"
              } ?: "Sin SL aún",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color =
              when (inferredDir) {
                TradeDirection.LONG -> tradingColors.longAccent
                TradeDirection.SHORT -> tradingColors.shortAccent
                null -> MaterialTheme.colorScheme.onSurfaceVariant
              },
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun CompactThreeColumnForm(
  uiState: QuickTradeUiState,
  onEntryChanged: (String) -> Unit,
  onStopLossChanged: (String) -> Unit,
  onRiskPctChanged: (String) -> Unit,
  onMarketClicked: () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  val entryVal = uiState.entryPriceInput.toDoubleOrNull()
  val slVal = uiState.stopLossInput.toDoubleOrNull()
  val inferredDir: TradeDirection? =
    if (entryVal != null && slVal != null && entryVal > 0 && slVal > 0 && entryVal != slVal) {
      if (slVal < entryVal) TradeDirection.LONG else TradeDirection.SHORT
    } else null

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .liquidGlassSurface(shape = RoundedCornerShape(28.dp)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
      ) {
        Column(
          modifier = Modifier.weight(1.35f),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.label_entry_price),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val marketInteraction = remember { MutableInteractionSource() }
            Surface(
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
              shape = CircleShape,
              modifier =
                Modifier.pressScale(marketInteraction)
                  .clip(CircleShape)
                  .clickable(
                    interactionSource = marketInteraction,
                    indication = null,
                    onClick = onMarketClicked,
                  )
                  .testTag("market_price_button"),
            ) {
              Text(
                text = stringResource(R.string.action_market),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
          val focusManager = LocalFocusManager.current
          CompactNumericBox(
            value = uiState.entryPriceInput,
            onValueChange = onEntryChanged,
            placeholder = "0.00",
            testTag = "entry_price_input",
            imeAction = ImeAction.Next,
            onImeAction = { focusManager.moveFocus(FocusDirection.Next) },
          )
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          val focusManager = LocalFocusManager.current
          Text(
            text = stringResource(R.string.label_stop_loss),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(vertical = 2.dp),
          )
          CompactNumericBox(
            value = uiState.stopLossInput,
            onValueChange = onStopLossChanged,
            placeholder = "0.00",
            testTag = "stop_loss_input",
            imeAction = ImeAction.Next,
            onImeAction = { focusManager.moveFocus(FocusDirection.Next) },
          )
        }

        Column(
          modifier = Modifier.weight(0.75f),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          val focusManager = LocalFocusManager.current
          Text(
            text = stringResource(R.string.label_risk_pct),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(vertical = 2.dp),
          )
          CompactNumericBox(
            value = uiState.riskPctInput,
            onValueChange = onRiskPctChanged,
            placeholder = uiState.riskPresets.lastOrNull() ?: "2",
            suffix = "%",
            testTag = "risk_pct_input",
            imeAction = ImeAction.Done,
            onImeAction = { focusManager.clearFocus() },
          )
        }
      }

      // Risk % quick preset chips + live direction / SL distance preview
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        val slDistPct =
          if (inferredDir != null && entryVal != null && slVal != null) {
            ((slVal - entryVal) / entryVal) * 100.0
          } else null
        val dirColor =
          when (inferredDir) {
            TradeDirection.LONG -> tradingColors.longAccent
            TradeDirection.SHORT -> tradingColors.shortAccent
            null -> MaterialTheme.colorScheme.onSurfaceVariant
          }
        val dirText =
          when (inferredDir) {
            TradeDirection.LONG ->
              slDistPct?.let {
                "LONG · SL ${String.format(Locale.US, "%.2f", it)}%"
              } ?: "LONG · ISOLATED"
            TradeDirection.SHORT ->
              slDistPct?.let {
                "SHORT · SL +${String.format(Locale.US, "%.2f", abs(it))}%"
              } ?: "SHORT · ISOLATED"
            null -> "MODO ISOLATED"
          }

        Surface(
          color = dirColor.copy(alpha = 0.14f),
          shape = CircleShape,
          modifier = Modifier.testTag("inferred_direction_preview"),
        ) {
          Text(
            text = dirText,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = dirColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          modifier = Modifier.testTag("risk_preset_chips"),
        ) {
          uiState.riskPresets.forEachIndexed { idx, preset ->
            val currentRiskNum = uiState.riskPctInput.toDoubleOrNull()
            val presetNum = preset.toDoubleOrNull()
            val isSelected =
              currentRiskNum != null && presetNum != null && abs(currentRiskNum - presetNum) < 1e-6
            Surface(
              color =
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surface,
              shape = CircleShape,
              modifier =
                Modifier.clip(CircleShape)
                  .border(
                    width = 1.dp,
                    color =
                      if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                      else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                    shape = CircleShape,
                  )
                  .clickable { onRiskPctChanged(preset) }
                  .testTag("risk_preset_$idx"),
            ) {
              Text(
                text = "$preset%",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color =
                  if (isSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }
      }

      uiState.calculationResult?.let { calc ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          CalculationSummaryPill(
            result = calc,
            pricePlace = uiState.selectedContract?.pricePlace ?: 2,
            priceEndStep = uiState.selectedContract?.priceEndStep ?: 1,
            maxLever = uiState.selectedContract?.maxLever ?: calc.leverage,
          )
        }
      }

      // #2 Micro safety distance bar: Entry <-> SL <-> Liquidation
      val calc = uiState.calculationResult
      if (calc != null && entryVal != null && slVal != null) {
        SafetyDistanceBar(
          direction = calc.direction,
          entryPrice = entryVal,
          stopLossPrice = slVal,
          liquidationPrice = calc.liquidationPrice,
          modifier = Modifier.padding(top = 2.dp),
        )
      }
    }
  }
}

@Composable
private fun ExposedTotalRiskPill(summary: ExposedRiskSummary) {
  val tradingColors = LocalTradingColors.current
  val accentColor =
    when {
      summary.unprotectedCount > 0 -> tradingColors.consoleWarn
      summary.allProtectedInProfit -> tradingColors.longAccent
      else -> tradingColors.shortAccent
    }
  val text =
    when {
      summary.allProtectedInProfit -> "Riesgo SL: $0.00 (Protegido ✓)"
      else -> {
        val pctPart =
          summary.totalSlRiskPct?.let {
            " · ${String.format(Locale.US, "%.2f", it)}% cuenta"
          } ?: ""
        val unprotectedPart =
          if (summary.unprotectedCount > 0) " (+${summary.unprotectedCount} sin SL)" else ""
        "Riesgo SL activo: -$${QuickTradeCalculator.formatUsdt(summary.totalSlRiskUsdt)}$pctPart$unprotectedPart"
      }
    }

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.fillMaxWidth()
        .testTag("exposed_total_risk_pill"),
  ) {
    Box(
      modifier =
        Modifier.liquidGlassSurface(
          shape = CircleShape,
          tintColor = accentColor,
          tintAlpha = 0.08f,
          specularAccent = accentColor.copy(alpha = 0.65f),
          elevated = false,
        ),
    ) {
      Text(
        text = text,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
      )
    }
  }
}

@Composable
private fun CompactNumericBox(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  testTag: String,
  suffix: String? = null,
  imeAction: ImeAction = ImeAction.Done,
  onImeAction: () -> Unit = {},
) {
  val focusRequester = remember { FocusRequester() }
  val tapInteraction = remember { MutableInteractionSource() }

  val inputGlass = LocalLiquidGlassPalette.current
  Surface(
    color = inputGlass.tertiaryFill.copy(alpha = if (inputGlass.isLight) 0.72f else 0.46f),
    shape = RoundedCornerShape(14.dp),
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(14.dp))
        .border(
          width = 0.75.dp,
          color = inputGlass.separator.copy(alpha = 0.55f),
          shape = RoundedCornerShape(14.dp),
        )
        .clickable(
          interactionSource = tapInteraction,
          indication = null,
          onClick = { focusRequester.requestFocus() },
        ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = Modifier.weight(1f)) {
        if (value.isEmpty()) {
          Text(
            text = placeholder,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
          )
        }
        BasicTextField(
          value = value,
          onValueChange = onValueChange,
          singleLine = true,
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Decimal,
              imeAction = imeAction,
            ),
          keyboardActions =
            KeyboardActions(
              onNext = { onImeAction() },
              onDone = { onImeAction() },
            ),
          textStyle =
            TextStyle(
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp,
              color = MaterialTheme.colorScheme.onSurface,
            ),
          cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
          modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).testTag(testTag),
        )
      }
      if (suffix != null) {
        Text(
          text = suffix,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 12.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(start = 2.dp),
        )
      }
    }
  }
}

@Composable
private fun CalculationSummaryPill(
  result: OrderCalculationResult,
  pricePlace: Int,
  priceEndStep: Int,
  maxLever: Int,
) {
  val tradingColors = LocalTradingColors.current
  val liq = QuickTradeCalculator.formatPrice(result.liquidationPrice, pricePlace, priceEndStep)
  // #9 Leverage utilization % bar
  val ratio = (result.leverage.toFloat() / maxLever.coerceAtLeast(1).toFloat()).coerceIn(0.05f, 1f)
  val barColor = if (ratio >= 0.75f) tradingColors.consoleWarn else tradingColors.consoleInfo

  Surface(
    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
    shape = RoundedCornerShape(14.dp),
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
      Text(
        text = "${result.formattedSize} · ${result.leverage}x · Liq $liq",
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = tradingColors.consoleInfo,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(3.dp))
      Box(
        modifier =
          Modifier.fillMaxWidth(0.65f)
            .height(2.5.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth(ratio)
              .height(2.5.dp)
              .clip(CircleShape)
              .background(barColor)
        )
      }
    }
  }
}

@Composable
private fun ActionPillRow(
  isCalculating: Boolean,
  isExecuting: Boolean,
  hasValidCalculation: Boolean = false,
  onCalculateClicked: () -> Unit,
  onExecuteLimitClicked: () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  val calcInteraction = remember { MutableInteractionSource() }
  val execInteraction = remember { MutableInteractionSource() }

  val calcEnabled = !isCalculating && !isExecuting
  val execEnabled = !isCalculating && !isExecuting

  val calcBrush =
    remember(calcEnabled) {
      Brush.verticalGradient(
        colors =
          if (calcEnabled) {
            listOf(Color(0xFF1F7A4D), Color(0xFF145435))
          } else {
            listOf(Color(0xFF1A2A22), Color(0xFF111C17))
          }
      )
    }

  val execBrush =
    remember(execEnabled, isExecuting) {
      Brush.verticalGradient(
        colors =
          if (execEnabled && !isExecuting) {
            listOf(Color(0xFFA62F3C), Color(0xFF751E28))
          } else {
            listOf(Color(0xFF3A1A1E), Color(0xFF261013))
          }
      )
    }

  val calcContentColor = Color(0xFFF1F5F3)
  val execContentColor = Color.White

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Sober institutional emerald Calcular button
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.weight(1f)
          .height(50.dp)
          .springPress(calcInteraction)
          .clip(RoundedCornerShape(16.dp))
          .background(calcBrush, RoundedCornerShape(16.dp))
          .border(
            width = 1.dp,
            brush =
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color.White.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.05f),
                  )
              ),
            shape = RoundedCornerShape(16.dp),
          )
          .clickable(
            interactionSource = calcInteraction,
            indication = null,
            enabled = calcEnabled,
            onClick = onCalculateClicked,
          )
          .testTag("calculate_button"),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.padding(horizontal = 14.dp),
      ) {
        if (isCalculating) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = calcContentColor,
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Calculate,
            contentDescription = null,
            tint = calcContentColor,
            modifier = Modifier.size(17.dp),
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.action_calculate),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = calcContentColor,
          maxLines = 1,
        )
      }
    }

    // Sober institutional crimson Ejecutar LIMIT button (subtle pulse when ready)
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.weight(1.15f)
          .height(50.dp)
          .springPress(execInteraction)
          .clip(RoundedCornerShape(16.dp))
          .background(execBrush, RoundedCornerShape(16.dp))
          .border(
            width = 1.dp,
            brush =
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color.White.copy(alpha = 0.20f),
                    Color.White.copy(alpha = 0.04f),
                  )
              ),
            shape = RoundedCornerShape(16.dp),
          )
          .pulsingGlowBorder(
            color = tradingColors.shortAccent,
            cornerRadius = 16.dp,
            isActive = hasValidCalculation && !isExecuting,
            strokeWidth = 1.4.dp,
            minAlpha = 0.16f,
            maxAlpha = 0.65f,
            durationMs = 1500,
          )
          .clickable(
            interactionSource = execInteraction,
            indication = null,
            enabled = execEnabled,
            onClick = onExecuteLimitClicked,
          )
          .testTag("execute_limit_button"),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.padding(horizontal = 14.dp),
      ) {
        if (isExecuting) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = execContentColor,
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Enviando...",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = execContentColor,
            maxLines = 1,
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Bolt,
            contentDescription = null,
            tint = execContentColor,
            modifier = Modifier.size(17.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_execute_limit),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = execContentColor,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun FloatingNavPillItem(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  accentColor: Color,
  showPulseDot: Boolean,
  badgeCount: Int,
  badgeColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interaction = remember { MutableInteractionSource() }
  val contentColor by
    animateColorAsState(
      targetValue =
        if (selected) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
      animationSpec = tween(durationMillis = 160),
      label = "pill_nav_fg",
    )
  val pillBg =
    if (selected) Color.White.copy(alpha = 0.085f) else Color.Transparent
  val pillBorder =
    if (selected) accentColor.copy(alpha = 0.34f) else Color.Transparent

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .springPress(interaction, pressedScale = 0.94f)
        .clip(CircleShape)
        .background(pillBg, CircleShape)
        .border(0.9.dp, pillBorder, CircleShape)
        .clickable(
          interactionSource = interaction,
          indication = null,
          onClick = onClick,
        ),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.padding(horizontal = 12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (selected) accentColor else contentColor,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (badgeCount > 0) {
        Surface(
          color = badgeColor.copy(alpha = 0.22f),
          shape = CircleShape,
          modifier = Modifier.border(0.7.dp, badgeColor.copy(alpha = 0.55f), CircleShape),
        ) {
          Text(
            text = "$badgeCount",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = badgeColor,
            modifier = Modifier.padding(horizontal = 5.5.dp, vertical = 1.dp),
          )
        }
      } else if (showPulseDot) {
        PulsingStatusDot(
          color = accentColor,
          isActive = true,
          dotSize = 4.5.dp,
        )
      }
    }
  }
}

