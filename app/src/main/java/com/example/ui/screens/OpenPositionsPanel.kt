package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.domain.math.QuickTradeCalculator
import com.example.domain.model.ExchangeId
import com.example.domain.model.OpenPosition
import com.example.domain.model.PendingOrder
import com.example.domain.model.TradeDirection
import com.example.ui.components.DualOutcomeEntryBar
import com.example.ui.components.OdometerText
import com.example.ui.components.PulsingStatusDot
import com.example.ui.components.rememberBreathingBorderColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTradingColors
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

@Composable
fun OperationsTabView(
  exchange: ExchangeId,
  positions: List<OpenPosition>,
  pendingOrders: List<PendingOrder>,
  pendingSymbolPrices: Map<String, Double>,
  closingPositionIds: Set<String>,
  cancelingOrderIds: Set<String>,
  onRequestClosePosition: (OpenPosition) -> Unit,
  onCancelPendingOrder: (PendingOrder) -> Unit,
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
    // Summary strip focused on live PnL & active/pending counts
    Surface(
      color = tradingColors.cardElevated,
      shape = RoundedCornerShape(22.dp),
      tonalElevation = 2.dp,
      modifier =
        Modifier.fillMaxWidth()
          .border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
            shape = RoundedCornerShape(22.dp),
          ),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PulsingStatusDot(
            color =
              when {
                positions.isNotEmpty() -> tradingColors.longAccent
                pendingOrders.isNotEmpty() -> tradingColors.consoleWarn
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              },
            isActive = positions.isNotEmpty() || pendingOrders.isNotEmpty(),
            dotSize = 8.dp,
          )
          Column {
            Text(
              text = stringResource(R.string.tab_operations),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text =
                "${exchange.displayName} · ${positions.size} abierta(s) · ${pendingOrders.size} pendiente(s)",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (positions.isNotEmpty()) {
          Surface(
            color = totalPnlColor.copy(alpha = 0.16f),
            shape = CircleShape,
          ) {
            OdometerText(
              text = "$totalPrefix$${QuickTradeCalculator.formatUsdt(abs(totalPnl))}",
              style =
                TextStyle(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                ),
              color = totalPnlColor,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
      }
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
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = CircleShape,
          modifier =
            Modifier.weight(1f)
              .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                shape = CircleShape,
              ),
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

        Surface(
          color = netColor.copy(alpha = 0.10f),
          shape = CircleShape,
          modifier =
            Modifier.weight(1f)
              .border(
                width = 1.dp,
                color = netColor.copy(alpha = 0.30f),
                shape = CircleShape,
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
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(22.dp),
        modifier =
          Modifier.fillMaxWidth()
            .border(
              width = 1.dp,
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
              shape = RoundedCornerShape(22.dp),
            ),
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
              isClosing = pos.id in closingPositionIds,
              onRequestClose = { onRequestClosePosition(pos) },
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
  isClosing: Boolean,
  onRequestClose: () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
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
    if (exchange == ExchangeId.BITGET && position.isBreakEvenExchangeNative) "BE" else "BE(Data)"
  val cardShape = RoundedCornerShape(22.dp)

  Surface(
    color = tradingColors.cardElevated,
    shape = cardShape,
    tonalElevation = 1.dp,
    modifier =
      Modifier.fillMaxWidth()
        .clip(cardShape)
        .border(
          width = 1.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
          shape = cardShape,
        )
        // Subtle 2dp vertical PnL state strip along the left edge
        .drawBehind {
          drawRect(
            color = pnlColor,
            topLeft = Offset.Zero,
            size = Size(2.dp.toPx(), size.height),
          )
        }
        .testTag("open_position_card_${position.symbol}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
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
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = dirColor,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OdometerText(
            text =
              "$pnlPrefix$${QuickTradeCalculator.formatUsdt(abs(position.unrealizedPnl))}$roeStr",
            style =
              TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              ),
            color = pnlColor,
          )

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
            modifier = Modifier.heightIn(min = 38.dp).testTag("close_position_${position.id}"),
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
                modifier = Modifier.size(14.dp),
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
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

      DualOutcomeEntryBar(
        direction = position.direction,
        entryPrice = position.entryPrice,
        stopLossPrice = position.stopLossPrice,
        breakEvenPrice = position.breakEvenPrice,
        takeProfitPrice = position.takeProfitPrice,
        markPrice = position.markPrice,
        beLabel = beLabel,
        pricePlace = position.pricePlace,
      )
    }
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

  Surface(
    color = tradingColors.cardElevated,
    shape = RoundedCornerShape(22.dp),
    tonalElevation = 1.dp,
    modifier =
      Modifier.fillMaxWidth()
        .border(
          width = 1.6.dp,
          color = breathingBorder,
          shape = RoundedCornerShape(22.dp),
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
