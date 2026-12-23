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
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 18.dp, vertical = 10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.widthIn(max = 460.dp)
                .fillMaxWidth()
                .liquidGlassSurface(shape = CircleShape, elevated = true)
          ) {
            NavigationBar(
              containerColor = androidx.compose.ui.graphics.Color.Transparent,
              tonalElevation = 0.dp,
              windowInsets = WindowInsets(0, 0, 0, 0),
              modifier = Modifier.height(66.dp),
            ) {
              NavigationBarItem(
                selected = uiState.activeTab == MainTab.TRADE,
                onClick = {
                  focusManager.clearFocus()
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectTab(MainTab.TRADE)
                },
                icon = {
                  Icon(
                    imageVector = Icons.Rounded.CandlestickChart,
                    contentDescription = stringResource(R.string.tab_trade),
                  )
                },
                label = { Text(stringResource(R.string.tab_trade)) },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                  ),
                modifier = Modifier.testTag("nav_tab_trade"),
              )

              val totalOpsCount = uiState.openPositions.size + uiState.pendingOrders.size
              val badgeColor =
                when {
                  hasOpenPositions ->
                    if (uiState.totalUnrealizedPnl >= 0.0) tradingColors.longAccent
                    else tradingColors.shortAccent
                  hasPendingOrders -> tradingColors.consoleWarn
                  else -> MaterialTheme.colorScheme.primaryContainer
                }
              val badgeTextColor =
                if (hasOpenPositions || hasPendingOrders) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.onPrimaryContainer

              NavigationBarItem(
                selected = uiState.activeTab == MainTab.OPERATIONS,
                onClick = {
                  focusManager.clearFocus()
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectTab(MainTab.OPERATIONS)
                },
                icon = {
                  BadgedBox(
                    badge = {
                      if (totalOpsCount > 0) {
                        Badge(
                          containerColor = badgeColor,
                          contentColor = badgeTextColor,
                        ) {
                          Text(
                            text = "$totalOpsCount",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                          )
                        }
                      }
                    }
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                      contentDescription = stringResource(R.string.tab_operations),
                    )
                  }
                },
                label = { Text(stringResource(R.string.tab_operations)) },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                  ),
                modifier = Modifier.testTag("nav_tab_operations"),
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
            .terminalAmbientGlow(MaterialTheme.colorScheme.primary)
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
      val balanceBg by
        animateColorAsState(
          targetValue =
            if (hasOpen) pnlColor.copy(alpha = 0.12f)
            else MaterialTheme.colorScheme.surfaceContainer,
          animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
          label = "balance_pill_bg",
        )

      Box(
        modifier =
          Modifier.heightIn(min = 48.dp)
            .liquidGlassSurface(
              shape = CircleShape,
              tintColor = if (hasOpen) pnlColor else null,
              tintAlpha = if (hasOpen) 0.16f else 0f,
              specularAccent = if (hasOpen) pnlColor else null,
              elevated = true,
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
              tintColor = MaterialTheme.colorScheme.primary,
              tintAlpha = 0.22f,
              specularAccent = MaterialTheme.colorScheme.primary,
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
          tint = MaterialTheme.colorScheme.primary,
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
    // Left Highlight Squircle Card: Pair selector + Live price + 24h delta + favorite star
    val glass = LocalLiquidGlassPalette.current
    val pairInteraction = remember { MutableInteractionSource() }
    val leftBgBrush =
      remember(is24hPositive, glass.isLight, glass.fillTop, glass.fillBottom) {
        if (is24hPositive) {
          androidx.compose.ui.graphics.Brush.verticalGradient(
            colors = listOf(
              androidx.compose.ui.graphics.Color(0xFF83EA7E),
              androidx.compose.ui.graphics.Color(0xFF4EC455),
              androidx.compose.ui.graphics.Color(0xFF2FA13C),
            )
          )
        } else {
          androidx.compose.ui.graphics.Brush.verticalGradient(
            colors = listOf(glass.fillTop, glass.fillBottom)
          )
        }
      }
    val leftTitleColor = if (is24hPositive) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface
    val leftMutedColor =
      if (is24hPositive) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.84f)
      else MaterialTheme.colorScheme.onSurfaceVariant
    val leftBorderBrush =
      if (is24hPositive) {
        androidx.compose.ui.graphics.Brush.linearGradient(
          listOf(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.45f), androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f))
        )
      } else {
        androidx.compose.ui.graphics.Brush.linearGradient(
          listOf(glass.specularTop, glass.specularBottom)
        )
      }

    Box(
      modifier =
        Modifier.weight(1.22f)
          .heightIn(min = 126.dp)
          .springPress(pairInteraction)
          .clip(cardShape)
          .background(leftBgBrush)
          .liquidShimmerSweep(isActive = is24hPositive && uiState.tickerStatus == TickerStatus.LIVE, alpha = 0.14f, durationMs = 4200)
          .border(1.dp, leftBorderBrush, cardShape)
          .pulsingGlowBorder(
            color = if (tickDirection == -1) tradingColors.shortAccent else tradingColors.longAccent,
            cornerRadius = 28.dp,
            isActive = tickDirection != 0,
            minAlpha = 0.3f,
            maxAlpha = 0.85f,
            durationMs = 260,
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
                color = if (is24hPositive) androidx.compose.ui.graphics.Color.White else statusColor,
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
                when {
                  isFav && is24hPositive -> androidx.compose.ui.graphics.Color.White
                  isFav -> tradingColors.goldFavorite
                  else -> leftMutedColor
                },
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
            color =
              when {
                tickDirection == 1 && !is24hPositive -> tradingColors.longAccent
                tickDirection == -1 && !is24hPositive -> tradingColors.shortAccent
                else -> leftTitleColor
              },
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
              color =
                when {
                  is24hPositive -> androidx.compose.ui.graphics.Color.White.copy(alpha = 0.90f)
                  pos -> tradingColors.longAccent
                  else -> tradingColors.shortAccent
                },
              maxLines = 1,
            )
          }
        }
      }
    }

    // Right Obsidian Telemetry Card: Calculated Leverage / Direction / SL buffer offset
    val effBufPct =
      QuickTradeCalculator.effectiveSafetyBuffer(uiState.safetyBufferOffsetPct) * 100.0
    Box(
      modifier =
        Modifier.weight(0.95f)
          .heightIn(min = 126.dp)
          .liquidGlassSurface(
            shape = cardShape,
            specularAccent =
              when (inferredDir) {
                TradeDirection.LONG -> tradingColors.longAccent
                TradeDirection.SHORT -> tradingColors.shortAccent
                null -> null
              },
          )
          .pulsingGlowBorder(
            color =
              when (inferredDir) {
                TradeDirection.LONG -> tradingColors.longAccent
                TradeDirection.SHORT -> tradingColors.shortAccent
                null -> MaterialTheme.colorScheme.primary
              },
            cornerRadius = 28.dp,
            isActive = calcResult != null,
            minAlpha = 0.12f,
            maxAlpha = 0.44f,
            durationMs = 2100,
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

  // #3 Reactive subtle directional border on the form card
  val formBorderColor by
    animateColorAsState(
      targetValue =
        when (inferredDir) {
          TradeDirection.LONG -> tradingColors.longAccent.copy(alpha = 0.42f)
          TradeDirection.SHORT -> tradingColors.shortAccent.copy(alpha = 0.42f)
          null -> MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
        },
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "form_reactive_border",
    )

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .liquidGlassSurface(
          shape = RoundedCornerShape(28.dp),
          specularAccent =
            when (inferredDir) {
              TradeDirection.LONG -> tradingColors.longAccent
              TradeDirection.SHORT -> tradingColors.shortAccent
              null -> null
            },
        ),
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

  Surface(
    color = accentColor.copy(alpha = 0.11f),
    shape = CircleShape,
    modifier =
      Modifier.fillMaxWidth()
        .border(1.dp, accentColor.copy(alpha = 0.30f), CircleShape)
        .testTag("exposed_total_risk_pill"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = text,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = accentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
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

  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(16.dp),
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(16.dp))
        .border(
          width = 1.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
          shape = RoundedCornerShape(16.dp),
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
  val execColor by
    animateColorAsState(
      targetValue =
        if (isExecuting) tradingColors.executeRed.copy(alpha = 0.5f) else tradingColors.executeRed,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "execute_btn_color",
    )

  // Tactile elastic spring scale + subtle ready pulse on primary CTA buttons
  val calcInteraction = remember { MutableInteractionSource() }
  val execInteraction = remember { MutableInteractionSource() }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Button(
      onClick = onCalculateClicked,
      enabled = !isCalculating && !isExecuting,
      interactionSource = calcInteraction,
      shape = CircleShape,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      modifier =
        Modifier.weight(1f)
          .height(52.dp)
          .springPress(calcInteraction)
          .clip(CircleShape)
          .liquidShimmerSweep(isActive = !isCalculating && !hasValidCalculation, alpha = 0.16f, durationMs = 3600)
          .testTag("calculate_button"),
    ) {
      if (isCalculating) {
        CircularProgressIndicator(
          modifier = Modifier.size(18.dp),
          strokeWidth = 2.dp,
          color = MaterialTheme.colorScheme.onPrimary,
        )
      } else {
        Icon(
          imageVector = Icons.Rounded.Calculate,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = stringResource(R.string.action_calculate),
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
      )
    }

    Button(
      onClick = onExecuteLimitClicked,
      enabled = !isCalculating && !isExecuting,
      interactionSource = execInteraction,
      shape = CircleShape,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = execColor,
          contentColor = tradingColors.onExecuteRed,
          disabledContainerColor = execColor,
          disabledContentColor = tradingColors.onExecuteRed.copy(alpha = 0.7f),
        ),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      modifier =
        Modifier.weight(1.15f)
          .height(52.dp)
          .springPress(execInteraction)
          .clip(CircleShape)
          .pulsingGlowBorder(
            color = androidx.compose.ui.graphics.Color.White,
            cornerRadius = 26.dp,
            isActive = hasValidCalculation && !isExecuting,
            strokeWidth = 1.6.dp,
            minAlpha = 0.18f,
            maxAlpha = 0.72f,
            durationMs = 1350,
          )
          .liquidShimmerSweep(isActive = hasValidCalculation && !isExecuting, alpha = 0.22f, durationMs = 2600)
          .testTag("execute_limit_button"),
    ) {
      if (isExecuting) {
        CircularProgressIndicator(
          modifier = Modifier.size(18.dp),
          strokeWidth = 2.dp,
          color = tradingColors.onExecuteRed,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Enviando...",
          style = MaterialTheme.typography.labelLarge,
          maxLines = 1,
        )
      } else {
        Icon(
          imageVector = Icons.Rounded.Bolt,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.action_execute_limit),
          style = MaterialTheme.typography.labelLarge,
          maxLines = 1,
        )
      }
    }
  }
}

