package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.math.PositionMetricsCalculator
import com.example.domain.math.QuickTradeCalculator
import com.example.domain.model.CandlePoint
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.ExchangeId
import com.example.domain.model.OpenPosition
import com.example.domain.model.PendingOrder
import com.example.domain.model.PositionPricePoint
import com.example.domain.model.TradeDirection
import com.example.ui.components.FullscreenPositionChartDialog
import com.example.ui.components.HighlightStatCard
import com.example.ui.components.OdometerText
import com.example.ui.components.PositionLevelChart
import com.example.ui.components.PulsingStatusDot
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.pulsingGlowBorder
import com.example.ui.components.rememberBreathingBorderColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTradingColors
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay

@Composable
fun OperationsTabView(
  exchange: ExchangeId,
  positions: List<OpenPosition>,
  positionPriceHistory: Map<String, List<PositionPricePoint>>,
  positionCandles: Map<String, List<CandlePoint>>,
  positionChartTimeframes: Map<String, ChartTimeframe>,
  loadingCandlePositionIds: Set<String>,
  pendingOrders: List<PendingOrder>,
  pendingSymbolPrices: Map<String, Double>,
  closingPositionIds: Set<String>,
  cancelingOrderIds: Set<String>,
  onRequestClosePosition: (OpenPosition) -> Unit,
  onCancelPendingOrder: (PendingOrder) -> Unit,
  onTimeframeSelected: (OpenPosition, ChartTimeframe) -> Unit,
  selectedPair: String = "",
  livePrice: Double? = null,
  change24hPct: Double? = null,
  isTickerLive: Boolean = false,
  pricePlace: Int = 2,
  priceEndStep: Int = 1,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val totalPnl = remember(positions) { positions.sumOf { it.unrealizedPnl } }
  val isTotalPositive = totalPnl >= 0.0
  val totalPnlColor = if (isTotalPositive) tradingColors.longAccent else tradingColors.shortAccent
  val totalPrefix = if (isTotalPositive) "+" else "-"

  Column(
    modifier = modifier.fillMaxSize().testTag("operations_tab_view"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Always-visible real-time ticker strip on Operations tab
    if (selectedPair.isNotBlank()) {
      val pctPos = (change24hPct ?: 0.0) >= 0.0
      val tickerAccent =
        when {
          !isTickerLive -> tradingColors.consoleWarn
          pctPos -> tradingColors.longAccent
          else -> tradingColors.shortAccent
        }
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .liquidGlassSurface(shape = CircleShape, elevated = false)
            .pulsingGlowBorder(
              color = tickerAccent,
              cornerRadius = 24.dp,
              isActive = isTickerLive,
              strokeWidth = 0.9.dp,
              minAlpha = 0.08f,
              maxAlpha = 0.30f,
              durationMs = 2200,
            )
            .testTag("operations_live_ticker_strip"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
          ) {
            PulsingStatusDot(
              color = tickerAccent,
              isActive = isTickerLive,
              dotSize = 5.dp,
            )
            Text(
              text = selectedPair,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = if (isTickerLive) "LIVE" else "SYNC",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.sp,
              fontWeight = FontWeight.SemiBold,
              color = tickerAccent,
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OdometerText(
              text =
                livePrice?.let {
                  QuickTradeCalculator.formatPrice(it, pricePlace, priceEndStep)
                } ?: "---",
              style =
                TextStyle(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                ),
              color = MaterialTheme.colorScheme.onSurface,
            )
            change24hPct?.let { pct ->
              Text(
                text = "${if (pct >= 0.0) "+" else ""}${String.format(Locale.US, "%.2f", pct)}%",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (pct >= 0.0) tradingColors.longAccent else tradingColors.shortAccent,
              )
            }
          }
        }
      }
    }

    // Twin sober AMOLED hero telemetry squircle cards (Left live PnL / Right matte Exposición)
    val totalMarginSum = remember(positions) { positions.sumOf { it.marginUsed } }
    val avgRoePct =
      if (totalMarginSum > 0.0) (totalPnl / totalMarginSum) * 100.0 else 0.0
    val longCountAll = remember(positions) { positions.count { it.direction == TradeDirection.LONG } }
    val shortCountAll = remember(positions) { positions.size - longCountAll }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      HighlightStatCard(
        title = "PnL en vivo",
        subtitle = "${exchange.displayName} · ${positions.size} abierta(s)",
        heroValue =
          if (positions.isNotEmpty()) "$totalPrefix${QuickTradeCalculator.formatUsdt(abs(totalPnl))}"
          else "0.00",
        heroUnit = "$",
        deltaText =
          if (positions.isNotEmpty())
            "${if (avgRoePct >= 0.0) "+" else ""}${String.format(Locale.US, "%.1f", avgRoePct)}% ROE"
          else null,
        isVibrantPositive = isTotalPositive && positions.isNotEmpty(),
        deltaColor =
          if (positions.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
          else if (isTotalPositive) tradingColors.longAccent
          else tradingColors.shortAccent,
        minHeight = 148.dp,
        modifier = Modifier.weight(1f),
      )

      HighlightStatCard(
        title = "Exposición",
        subtitle = "${pendingOrders.size} orden(es) pend.",
        heroValue =
          if (positions.isNotEmpty()) QuickTradeCalculator.formatUsdt(totalMarginSum)
          else "${pendingOrders.size}",
        heroUnit = if (positions.isNotEmpty()) "USDT" else "PEND",
        deltaText =
          if (positions.isNotEmpty()) "${longCountAll}L · ${shortCountAll}S"
          else "Sin riesgo",
        deltaColor =
          if (positions.isNotEmpty()) tradingColors.shortAccent
          else MaterialTheme.colorScheme.onSurfaceVariant,
        isVibrantPositive = false,
        minHeight = 148.dp,
        modifier = Modifier.weight(1f),
      )
    }

    // Compact 2-pill portfolio summary when multiple positions are open
    if (positions.size > 1) {
      val exposure =
        remember(positions) {
          var marginSum = 0.0
          var lCount = 0
          var sCount = 0
          var lNotional = 0.0
          var sNotional = 0.0
          for (pos in positions) {
            marginSum += pos.marginUsed
            if (pos.direction == TradeDirection.LONG) {
              lCount++
              lNotional += pos.size * pos.entryPrice
            } else {
              sCount++
              sNotional += pos.size * pos.entryPrice
            }
          }
          PortfolioExposureSummary(marginSum, lCount, sCount, lNotional, sNotional)
        }
      val totalMargin = exposure.totalMargin
      val longCount = exposure.longCount
      val shortCount = exposure.shortCount
      val longNotional = exposure.longNotional
      val shortNotional = exposure.shortNotional
      val netText =
        when {
          longNotional > shortNotional * 1.05 -> "Neto LONG"
          shortNotional > longNotional * 1.05 -> "Neto SHORT"
          else -> "Neutral"
        }
      val netColor =
        when {
          longNotional > shortNotional * 1.05 -> tradingColors.longAccent
          shortNotional > longNotional * 1.05 -> tradingColors.shortAccent
          else -> MaterialTheme.colorScheme.primary
        }

      Row(
        modifier = Modifier.fillMaxWidth().testTag("multi_position_summary_pills"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier.weight(1f)
              .liquidGlassSurface(shape = CircleShape, elevated = true),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Margen",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "${QuickTradeCalculator.formatUsdt(totalMargin)} USDT",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
            )
          }
        }

        Box(
          modifier =
            Modifier.weight(1f)
              .liquidGlassSurface(
                shape = CircleShape,
                tintColor = netColor,
                tintAlpha = 0.14f,
                specularAccent = netColor,
              ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${longCount}L · ${shortCount}S",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = netText,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = netColor,
              maxLines = 1,
            )
          }
        }
      }
    }

    if (positions.isEmpty() && pendingOrders.isEmpty()) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .liquidGlassSurface(shape = RoundedCornerShape(28.dp)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 36.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(32.dp),
          )
          Text(
            text = "Sin operaciones abiertas ni pendientes",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Calcula y ejecuta una orden LIMIT desde Operar para seguirla en tiempo real aquí.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (pendingOrders.isNotEmpty()) {
          item(key = "header_pending") {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.HourglassTop,
                contentDescription = null,
                tint = tradingColors.consoleWarn,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "${stringResource(R.string.pending_orders_title)} (${pendingOrders.size})",
                style = MaterialTheme.typography.labelLarge,
                color = tradingColors.consoleWarn,
              )
            }
          }
          items(pendingOrders, key = { "pending_${it.orderId}" }) { order ->
            PendingOrderCard(
              order = order,
              marketPrice = pendingSymbolPrices[order.symbol],
              isCanceling = order.orderId in cancelingOrderIds,
              onCancel = { onCancelPendingOrder(order) },
            )
          }
        }

        if (positions.isNotEmpty()) {
          item(key = "header_open") {
            Text(
              text = "${stringResource(R.string.open_positions_title)} (${positions.size})",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
          }
          items(positions, key = { "pos_${it.id}" }) { pos ->
            OpenPositionCard(
              exchange = exchange,
              position = pos,
              candles = positionCandles[pos.id].orEmpty(),
              timeframe = positionChartTimeframes[pos.id] ?: ChartTimeframe.M5,
              isLoadingCandles = pos.id in loadingCandlePositionIds,
              priceHistory = positionPriceHistory[pos.id].orEmpty(),
              isClosing = pos.id in closingPositionIds,
              onRequestClose = { onRequestClosePosition(pos) },
              onTimeframeSelected = { tf -> onTimeframeSelected(pos, tf) },
            )
          }
        }
      }
    }
  }
}

@Composable
fun OpenPositionCard(
  exchange: ExchangeId,
  position: OpenPosition,
  candles: List<CandlePoint> = emptyList(),
  timeframe: ChartTimeframe = ChartTimeframe.M5,
  isLoadingCandles: Boolean = false,
  priceHistory: List<PositionPricePoint> = emptyList(),
  isClosing: Boolean,
  onRequestClose: () -> Unit,
  onTimeframeSelected: (ChartTimeframe) -> Unit = {},
) {
  val tradingColors = LocalTradingColors.current
  var isExpanded by rememberSaveable(position.id) { mutableStateOf(true) }
  var showFullscreenChart by rememberSaveable(position.id) { mutableStateOf(false) }

  // Lightweight 30s clock tick so elapsed trade duration stays fresh without churning recompositions
  val nowMillis by
    produceState(initialValue = System.currentTimeMillis(), key1 = position.id) {
      while (true) {
        delay(30_000L)
        value = System.currentTimeMillis()
      }
    }

  val analytics = remember(position) { PositionMetricsCalculator.analyze(position) }
  val durationText =
    remember(position.openedAtMillis, nowMillis) {
      PositionMetricsCalculator.formatDuration(position.openedAtMillis, nowMillis)
    }

  val isLong = position.direction == TradeDirection.LONG
  val dirColor = if (isLong) tradingColors.longAccent else tradingColors.shortAccent
  val isPnlPos = position.unrealizedPnl >= 0.0
  val pnlColor = if (isPnlPos) tradingColors.longAccent else tradingColors.shortAccent
  val pnlPrefix = if (isPnlPos) "+" else "-"
  val roeStr =
    position.roePct?.let { roe ->
      val sign = if (roe >= 0.0) "+" else ""
      " ($sign${String.format(Locale.US, "%.2f", roe)}%)"
    } ?: ""

  val isAboveBeOrProfitable =
    if (position.breakEvenPrice != null && position.markPrice != null) {
      when (position.direction) {
        TradeDirection.LONG -> position.markPrice >= position.breakEvenPrice
        TradeDirection.SHORT -> position.markPrice <= position.breakEvenPrice
      }
    } else {
      position.unrealizedPnl >= 0.0
    }
  val closeBtnColor =
    if (isAboveBeOrProfitable) tradingColors.longAccent else tradingColors.shortAccent

  val beLabel =
    if (exchange == ExchangeId.BITGET && position.isBreakEvenExchangeNative) "BE" else "PE"
  val cardShape = RoundedCornerShape(28.dp)

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .liquidGlassSurface(
          shape = cardShape,
          specularAccent = if (analytics.isSlProtected) tradingColors.longAccent else pnlColor,
        )
        .pulsingGlowBorder(
          color = if (!analytics.isSlProtected) tradingColors.consoleWarn else pnlColor,
          cornerRadius = 28.dp,
          isActive = true,
          strokeWidth = 1.dp,
          minAlpha = 0.08f,
          maxAlpha = if (!analytics.isSlProtected) 0.34f else 0.24f,
          durationMs = 2200,
        )
        // Subtle 2.5dp vertical PnL state strip along the left edge
        .drawBehind {
          drawRect(
            color = pnlColor.copy(alpha = 0.85f),
            topLeft = Offset.Zero,
            size = Size(2.5.dp.toPx(), size.height),
          )
        }
        .testTag("open_position_card_${position.symbol}"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Tappable header row expands/collapses chart & extra technical details without interfering with chart scrub
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { isExpanded = !isExpanded }
            .padding(vertical = 4.dp)
            .testTag("position_card_expand_${position.symbol}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(
          modifier = Modifier.weight(1f).padding(end = 6.dp),
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Text(
              text = position.symbol,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Surface(
              color = dirColor.copy(alpha = 0.16f),
              shape = CircleShape,
            ) {
              Text(
                text = "${position.direction.label} ${position.leverage}x",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = dirColor,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            if (analytics.isSlProtected) {
              Surface(
                color = tradingColors.longAccent.copy(alpha = 0.16f),
                shape = CircleShape,
                modifier =
                  Modifier.border(
                      1.dp,
                      tradingColors.longAccent.copy(alpha = 0.45f),
                      CircleShape,
                    )
                    .testTag("sl_protected_badge_${position.symbol}"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(2.dp),
                  modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = "Stop Loss protegido",
                    tint = tradingColors.longAccent,
                    modifier = Modifier.size(10.dp),
                  )
                  Text(
                    text = "Protegida",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = tradingColors.longAccent,
                    maxLines = 1,
                  )
                }
              }
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            OdometerText(
              text =
                "$pnlPrefix$${QuickTradeCalculator.formatUsdt(abs(position.unrealizedPnl))}$roeStr",
              style =
                TextStyle(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Bold,
                ),
              color = pnlColor,
            )
            if (durationText != "--") {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.testTag("position_duration_${position.symbol}"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Schedule,
                  contentDescription = "Duración abierta",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(10.dp),
                )
                Text(
                  text = durationText,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 9.5.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
              }
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          OutlinedButton(
            onClick = onRequestClose,
            enabled = !isClosing,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            colors =
              ButtonDefaults.outlinedButtonColors(
                containerColor = closeBtnColor.copy(alpha = 0.14f),
                contentColor = closeBtnColor,
              ),
            border = BorderStroke(1.dp, closeBtnColor.copy(alpha = 0.55f)),
            modifier = Modifier.heightIn(min = 48.dp).testTag("close_position_${position.id}"),
          ) {
            if (isClosing) {
              CircularProgressIndicator(
                modifier = Modifier.size(13.dp),
                strokeWidth = 2.dp,
                color = closeBtnColor,
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
              )
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = stringResource(R.string.action_close_position),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          Icon(
            imageVector =
              if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = if (isExpanded) "Contraer detalles" else "Expandir detalles",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      // Compact risk/R-multiple summary pills (Stats #1 & #2)
      Row(
        modifier = Modifier.fillMaxWidth().testTag("position_stats_strip_${position.symbol}"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val slPnl = analytics.signedPnlAtSlUsdt
        val (slPillText, slPillColor) =
          when {
            slPnl == null -> "Sin SL" to tradingColors.consoleWarn
            analytics.isSlProtected && slPnl > 0.01 ->
              "SL +$${QuickTradeCalculator.formatUsdt(slPnl)}" to tradingColors.longAccent
            analytics.isSlProtected -> "SL en BE" to tradingColors.longAccent
            else ->
              "SL -$${QuickTradeCalculator.formatUsdt(abs(slPnl))}" to tradingColors.shortAccent
          }
        MetricMiniChip(text = slPillText, color = slPillColor)

        analytics.rMultiple?.let { rVal ->
          val rSign = if (rVal >= 0.0) "+" else ""
          val rColor = if (rVal >= 0.0) tradingColors.longAccent else tradingColors.shortAccent
          MetricMiniChip(
            text = "$rSign${String.format(Locale.US, "%.2f", rVal)}R",
            color = rColor,
          )
        }

        val tpPnl = analytics.signedPnlAtTpUsdt
        val rr = analytics.riskRewardRatio
        if (tpPnl != null && tpPnl > 0.0) {
          val rrSuffix = rr?.let { " · 1:${String.format(Locale.US, "%.1f", it)}" }.orEmpty()
          MetricMiniChip(
            text = "TP +$${QuickTradeCalculator.formatUsdt(tpPnl)}$rrSuffix",
            color = tradingColors.longAccent,
          )
        }

        // Always-visible real-time Mark price chip
        val liveMark = position.markPrice?.takeIf { it > 0.0 }
        if (liveMark != null) {
          Spacer(modifier = Modifier.weight(1f))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.testTag("position_live_mark_${position.symbol}"),
          ) {
            PulsingStatusDot(
              color = pnlColor,
              isActive = true,
              dotSize = 4.dp,
            )
            Text(
              text = "Mark ${QuickTradeCalculator.formatPrice(liveMark, position.pricePlace)}",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
              maxLines = 1,
            )
          }
        }
      }

      // Always-visible enlarged interactive candlestick & level chart (compact 215dp -> expanded 320dp)
      PositionLevelChart(
        position = position,
        candles = candles,
        timeframe = timeframe,
        isLoadingCandles = isLoadingCandles,
        priceHistory = priceHistory,
        analytics = analytics,
        beLabel = beLabel,
        expanded = isExpanded,
        onTimeframeSelected = onTimeframeSelected,
        onExpandFullscreen = { showFullscreenChart = true },
      )

      if (showFullscreenChart) {
        FullscreenPositionChartDialog(
          exchange = exchange,
          position = position,
          candles = candles,
          timeframe = timeframe,
          isLoadingCandles = isLoadingCandles,
          priceHistory = priceHistory,
          analytics = analytics,
          beLabel = beLabel,
          isClosing = isClosing,
          onTimeframeSelected = onTimeframeSelected,
          onRequestClosePosition = {
            showFullscreenChart = false
            onRequestClose()
          },
          onDismiss = { showFullscreenChart = false },
        )
      }

      // Expandable extra technical details (Visual Improvement #3)
      AnimatedVisibility(
        visible = isExpanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        val qtyStr =
          BigDecimal.valueOf(position.size)
            .setScale(position.volumePlace.coerceIn(0, 8), RoundingMode.DOWN)
            .stripTrailingZeros()
            .toPlainString()
        val entryStr = QuickTradeCalculator.formatPrice(position.entryPrice, position.pricePlace)
        val beStr =
          position.breakEvenPrice?.let {
            QuickTradeCalculator.formatPrice(it, position.pricePlace)
          } ?: "--"
        val slStr =
          position.stopLossPrice?.let {
            QuickTradeCalculator.formatPrice(it, position.pricePlace)
          } ?: "--"
        val liqStr =
          position.liquidationPrice?.let {
            QuickTradeCalculator.formatPrice(it, position.pricePlace)
          } ?: "--"
        val tpStr =
          position.takeProfitPrice?.let {
            QuickTradeCalculator.formatPrice(it, position.pricePlace)
          }

        Column(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            StatColumn(label = "Entry", value = entryStr)
            StatColumn(
              label = if (exchange == ExchangeId.BITGET) "Equilibrio (BE)" else "Equilibrio (PE)",
              value = beStr,
              valueColor = tradingColors.consoleInfo,
            )
            StatColumn(
              label = if (analytics.isSlProtected) "SL ✓" else "SL",
              value = slStr,
              valueColor =
                when {
                  position.stopLossPrice == null -> MaterialTheme.colorScheme.onSurfaceVariant
                  analytics.isSlProtected -> tradingColors.longAccent
                  else -> tradingColors.shortAccent
                },
            )
            if (tpStr != null) {
              StatColumn(label = "TP", value = tpStr, valueColor = tradingColors.longAccent)
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            StatColumn(
              label = "Tamaño",
              value = "$qtyStr ($${QuickTradeCalculator.formatUsdt(analytics.notionalUsdt)})",
            )
            StatColumn(
              label = "Margen",
              value = "${QuickTradeCalculator.formatUsdt(position.marginUsed)} USDT",
            )
            StatColumn(
              label = "Liquidación",
              value = liqStr,
              valueColor = tradingColors.consoleWarn,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MetricMiniChip(
  text: String,
  color: androidx.compose.ui.graphics.Color,
) {
  Surface(
    color = color.copy(alpha = 0.11f),
    shape = CircleShape,
    modifier = Modifier.border(0.8.dp, color.copy(alpha = 0.28f), CircleShape),
  ) {
    Text(
      text = text,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 9.5.sp,
      fontWeight = FontWeight.Bold,
      color = color,
      maxLines = 1,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@Composable
fun PendingOrderCard(
  order: PendingOrder,
  marketPrice: Double?,
  isCanceling: Boolean,
  onCancel: () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  val isLong = order.direction == TradeDirection.LONG
  val dirColor = if (isLong) tradingColors.longAccent else tradingColors.shortAccent
  val pendingColor = tradingColors.consoleWarn
  val breathingBorder = rememberBreathingBorderColor(baseColor = pendingColor)

  val priceStr = QuickTradeCalculator.formatPrice(order.price, order.pricePlace)
  val slStr =
    order.stopLossPrice?.let { QuickTradeCalculator.formatPrice(it, order.pricePlace) } ?: "--"
  val tpStr =
    order.takeProfitPrice?.let { QuickTradeCalculator.formatPrice(it, order.pricePlace) }
  val qtyStr =
    BigDecimal.valueOf(order.qty)
      .setScale(order.volumePlace.coerceIn(0, 8), RoundingMode.DOWN)
      .stripTrailingZeros()
      .toPlainString()

  val marketDistanceText =
    marketPrice
      ?.takeIf { it > 0.0 }
      ?.let { mp ->
        val pctDiff = ((order.price - mp) / mp) * 100.0
        val sign = if (pctDiff >= 0.0) "+" else ""
        "$sign${String.format(Locale.US, "%.2f", pctDiff)}% del mercado"
      }

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .liquidGlassSurface(
          shape = RoundedCornerShape(28.dp),
          tintColor = pendingColor,
          tintAlpha = 0.08f,
          specularAccent = breathingBorder,
          borderWidth = 1.4.dp,
        )
        .testTag("pending_order_card_${order.orderId}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          PulsingStatusDot(
            color = pendingColor,
            isActive = true,
            dotSize = 7.dp,
          )
          Text(
            text = order.symbol,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Surface(
            color = dirColor.copy(alpha = 0.16f),
            shape = CircleShape,
          ) {
            val levText = order.leverage?.let { " ${it}x" } ?: ""
            Text(
              text = "${order.direction.label}$levText",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = dirColor,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
          Surface(
            color = pendingColor.copy(alpha = 0.16f),
            shape = CircleShape,
          ) {
            Text(
              text = "PENDIENTE",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold,
              color = pendingColor,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }

        OutlinedButton(
          onClick = onCancel,
          enabled = !isCanceling,
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
          colors =
            ButtonDefaults.outlinedButtonColors(
              contentColor = pendingColor,
            ),
          border = BorderStroke(1.dp, pendingColor.copy(alpha = 0.6f)),
          modifier = Modifier.heightIn(min = 38.dp).testTag("cancel_order_${order.orderId}"),
        ) {
          if (isCanceling) {
            CircularProgressIndicator(
              modifier = Modifier.size(13.dp),
              strokeWidth = 2.dp,
              color = pendingColor,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = stringResource(R.string.action_cancel),
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      if (marketDistanceText != null) {
        Surface(
          color = pendingColor.copy(alpha = 0.12f),
          shape = CircleShape,
          modifier = Modifier.testTag("pending_distance_${order.orderId}"),
        ) {
          Text(
            text = marketDistanceText,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = pendingColor,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatColumn(label = "Entry (LIMIT)", value = priceStr)
        StatColumn(label = "Qty", value = qtyStr)
        StatColumn(
          label = "SL",
          value = slStr,
          valueColor =
            if (order.stopLossPrice != null) tradingColors.shortAccent
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (tpStr != null) {
          StatColumn(
            label = "TP",
            value = tpStr,
            valueColor = tradingColors.longAccent,
          )
        }
      }
    }
  }
}

@Composable
private fun StatColumn(
  label: String,
  value: String,
  valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = label,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 10.sp,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
    Text(
      text = value,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 12.sp,
      fontWeight = FontWeight.Bold,
      color = valueColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

private data class PortfolioExposureSummary(
  val totalMargin: Double,
  val longCount: Int,
  val shortCount: Int,
  val longNotional: Double,
  val shortNotional: Double,
)
