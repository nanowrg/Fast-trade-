package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.math.QuickTradeCalculator
import com.example.domain.model.TradeDirection
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.LocalTradingColors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private data class ChartPriceTag(
  val id: String,
  val label: String,
  val targetY: Float,
  val resolvedY: Float,
  val bgColor: Color,
  val fgColor: Color,
  val borderColor: Color? = null,
)

/**
 * Interactive-style live visual preview chart anchored to the real BTCUSDT price.
 * Renders Entry, Stop Loss, Base Liquidation (0.00%), and animated Adjusted Liquidation
 * with a shaded buffer zone, breach detection, and collision-free right-side price tags.
 */
@Composable
fun LiquidationPreviewChart(
  direction: TradeDirection,
  entryPrice: Double,
  stopLossPrice: Double,
  baseLiqPrice: Double?,
  adjustedLiqPrice: Double?,
  isSlCrossed: Boolean,
  statusWarning: String?,
  isLiveBtc: Boolean,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val glass = LocalLiquidGlassPalette.current
  val textMeasurer = rememberTextMeasurer()

  val isLong = direction == TradeDirection.LONG
  val entryColor = MaterialTheme.colorScheme.onSurface
  val slColor = tradingColors.shortAccent
  val baseLiqColor = MaterialTheme.colorScheme.onSurfaceVariant
  val adjColor = if (isSlCrossed) tradingColors.shortAccent else accentColor
  val gridColor = glass.separator.copy(alpha = if (glass.isLight) 0.42f else 0.30f)
  val chartBgTop =
    if (glass.isLight) Color(0xFFF6F8FB).copy(alpha = 0.90f)
    else Color(0xFF0A0E14).copy(alpha = 0.72f)
  val chartBgBottom =
    if (glass.isLight) Color(0xFFEDF1F7).copy(alpha = 0.85f)
    else Color(0xFF0D1219).copy(alpha = 0.82f)
  val axisLabelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
  val pillDarkText = Color(0xFF08100C)
  val curveStrokeColor =
    if (isLong) tradingColors.longAccent.copy(alpha = 0.85f)
    else tradingColors.shortAccent.copy(alpha = 0.85f)

  // Animate delta relative to Entry in Float so BTC ~$95k keeps sub-cent precision
  val targetAdjDelta = ((adjustedLiqPrice ?: baseLiqPrice ?: entryPrice) - entryPrice).toFloat()
  val animatedAdjDelta by
    animateFloatAsState(
      targetValue = targetAdjDelta,
      animationSpec = spring(dampingRatio = 0.82f, stiffness = 340f),
      label = "liq_preview_adj_delta",
    )
  val animatedAdjPrice =
    if (adjustedLiqPrice != null) entryPrice + animatedAdjDelta.toDouble() else null

  // Compute safe vertical bounds so extreme user offsets remain readable without crashing
  val priceBounds =
    remember(entryPrice, stopLossPrice, baseLiqPrice, animatedAdjPrice, isLong) {
      val anchorPrices = buildList {
        add(entryPrice)
        add(stopLossPrice)
        if (baseLiqPrice != null && baseLiqPrice.isFinite()) add(baseLiqPrice)
        if (animatedAdjPrice != null && animatedAdjPrice.isFinite()) add(animatedAdjPrice)
      }
      var rawMin = anchorPrices.minOrNull() ?: entryPrice * 0.98
      var rawMax = anchorPrices.maxOrNull() ?: entryPrice * 1.02

      // Ensure comfortable breathing room beyond Entry and worst level
      val slGap = abs(entryPrice - stopLossPrice).coerceAtLeast(entryPrice * 0.004)
      val rawSpan = (rawMax - rawMin).coerceAtLeast(slGap * 2.2)

      // Clamp extreme visual zoom-out for gigantic % offsets so SL & Entry stay legible
      val maxDisplaySpan = entryPrice * 0.65
      val effectiveSpan = rawSpan.coerceAtMost(maxDisplaySpan)
      val center =
        if (rawSpan > maxDisplaySpan) {
          if (isLong) entryPrice - effectiveSpan * 0.42 else entryPrice + effectiveSpan * 0.42
        } else {
          (rawMin + rawMax) / 2.0
        }
      rawMin = center - effectiveSpan * 0.5
      rawMax = center + effectiveSpan * 0.5

      // Add 14% top/bottom padding
      val pad = (rawMax - rawMin) * 0.16
      (rawMin - pad).coerceAtLeast(0.0) to (rawMax + pad)
    }

  val minPrice = priceBounds.first
  val maxPrice = priceBounds.second
  val span = (maxPrice - minPrice).coerceAtLeast(1e-6)

  val slDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f) }
  val baseDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 7f), 0f) }
  val gridDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(4f, 6f), 0f) }
  val tagStyle =
    remember {
      TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
      )
    }
  val gridTextStyle =
    remember {
      TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 8.5.sp,
        fontWeight = FontWeight.Normal,
      )
    }

  // Deterministic preview candles leading into live BTC entry price
  val waveOffsets =
    remember(isLong) {
      if (isLong) {
        listOf(-0.42f, -0.28f, -0.50f, -0.22f, -0.35f, -0.10f, -0.18f, 0.08f, -0.06f, 0.14f, 0.02f, 0.0f)
      } else {
        listOf(0.42f, 0.25f, 0.48f, 0.20f, 0.34f, 0.12f, 0.22f, -0.05f, 0.10f, -0.12f, -0.02f, 0.0f)
      }
    }

  val chartShape = RoundedCornerShape(18.dp)
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(chartShape)
        .background(Brush.verticalGradient(listOf(chartBgTop, chartBgBottom)))
        .border(
          width = 0.75.dp,
          color =
            if (isSlCrossed) tradingColors.shortAccent.copy(alpha = 0.45f)
            else glass.separator.copy(alpha = 0.55f),
          shape = chartShape,
        )
        .padding(horizontal = 10.dp, vertical = 9.dp)
        .testTag("liq_preview_chart"),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    // Compact chart header & legend
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        PulsingStatusDot(
          color = if (isLiveBtc) tradingColors.longAccent else MaterialTheme.colorScheme.primary,
          dotSize = 6.dp,
          isActive = isLiveBtc,
        )
        Text(
          text = if (isLiveBtc) "BTCUSDT · En vivo" else "BTCUSDT · Ref.",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 10.sp,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        LegendChip(label = "SL", color = slColor)
        LegendChip(label = "Base", color = baseLiqColor)
        LegendChip(label = "Ajust.", color = adjColor)
      }
    }

    // Main Canvas chart frame
    Box(modifier = Modifier.fillMaxWidth().height(198.dp)) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val axisReservedW = 92.dp.toPx()
        val plotLeft = 4.dp.toPx()
        val plotRight = (size.width - axisReservedW).coerceAtLeast(plotLeft + 40f)
        val plotWidth = plotRight - plotLeft
        val plotTop = 8.dp.toPx()
        val plotBottom = size.height - 8.dp.toPx()
        val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)

        fun priceToY(price: Double): Float {
          val norm = ((price - minPrice) / span).toFloat().coerceIn(0f, 1f)
          return plotBottom - norm * plotHeight
        }

        // 1. Subtle horizontal grid
        val gridSteps = 4
        for (i in 0..gridSteps) {
          val frac = i / gridSteps.toFloat()
          val gy = plotBottom - frac * plotHeight
          drawLine(
            color = gridColor,
            start = Offset(plotLeft, gy),
            end = Offset(plotRight, gy),
            strokeWidth = 0.8.dp.toPx(),
            pathEffect = gridDashEffect,
          )
          val gPrice = minPrice + frac * span
          val gLabel = QuickTradeCalculator.formatPrice(gPrice, 0)
          val measured = textMeasurer.measure(gLabel, style = gridTextStyle)
          drawText(
            textLayoutResult = measured,
            color = axisLabelColor.copy(alpha = 0.35f),
            topLeft = Offset(plotRight + 6.dp.toPx(), gy - measured.size.height / 2f),
          )
        }

        val yEntry = priceToY(entryPrice)
        val ySl = priceToY(stopLossPrice)
        val yBase = baseLiqPrice?.let { priceToY(it) }
        val yAdj = animatedAdjPrice?.let { priceToY(it) }

        // 2. Shaded zones: Risk (Entry -> SL) and Buffer (SL -> Adjusted Liq)
        val riskTop = min(yEntry, ySl)
        val riskH = abs(ySl - yEntry).coerceAtLeast(1f)
        drawRect(
          brush =
            Brush.verticalGradient(
              colors =
                listOf(
                  slColor.copy(alpha = if (glass.isLight) 0.12f else 0.14f),
                  slColor.copy(alpha = 0.03f),
                ),
              startY = riskTop,
              endY = riskTop + riskH,
            ),
          topLeft = Offset(plotLeft, riskTop),
          size = Size(plotWidth, riskH),
        )

        if (yAdj != null) {
          val bufTop = min(ySl, yAdj)
          val bufH = abs(yAdj - ySl).coerceAtLeast(2f)
          val bufColor = if (isSlCrossed) tradingColors.shortAccent else adjColor
          drawRect(
            brush =
              Brush.verticalGradient(
                colors =
                  listOf(
                    bufColor.copy(alpha = if (isSlCrossed) 0.26f else 0.20f),
                    bufColor.copy(alpha = if (isSlCrossed) 0.10f else 0.06f),
                  ),
                startY = bufTop,
                endY = bufTop + bufH,
              ),
            topLeft = Offset(plotLeft, bufTop),
            size = Size(plotWidth, bufH),
          )

          // Vertical shift arrow on left showing Base -> Adjusted movement
          if (yBase != null && abs(yBase - yAdj) > 4.dp.toPx()) {
            val arrowX = plotLeft + 10.dp.toPx()
            drawLine(
              color = adjColor.copy(alpha = 0.68f),
              start = Offset(arrowX, yBase),
              end = Offset(arrowX, yAdj),
              strokeWidth = 1.6.dp.toPx(),
              cap = StrokeCap.Round,
            )
            val dirSign = if (yAdj > yBase) 1f else -1f
            val head = 4.dp.toPx()
            val arrowPath =
              Path().apply {
                moveTo(arrowX - head, yAdj - dirSign * head)
                lineTo(arrowX, yAdj)
                lineTo(arrowX + head, yAdj - dirSign * head)
              }
            drawPath(
              path = arrowPath,
              color = adjColor,
              style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
          }
        }

        // 3. Stylized BTC price curve anchored at Entry
        val curveEndX = plotLeft + plotWidth * 0.78f
        val curveAmp = (abs(ySl - yEntry) * 0.72f).coerceIn(10.dp.toPx(), plotHeight * 0.28f)
        val stepX = (curveEndX - plotLeft) / (waveOffsets.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()
        waveOffsets.forEachIndexed { idx, w ->
          val cx = plotLeft + idx * stepX
          val cy = (yEntry + w * curveAmp).coerceIn(plotTop + 2f, plotBottom - 2f)
          if (idx == 0) {
            linePath.moveTo(cx, cy)
            fillPath.moveTo(cx, plotBottom)
            fillPath.lineTo(cx, cy)
          } else {
            val prevX = plotLeft + (idx - 1) * stepX
            val prevY = (yEntry + waveOffsets[idx - 1] * curveAmp).coerceIn(plotTop + 2f, plotBottom - 2f)
            val midX = (prevX + cx) / 2f
            linePath.cubicTo(midX, prevY, midX, cy, cx, cy)
            fillPath.cubicTo(midX, prevY, midX, cy, cx, cy)
          }
        }
        fillPath.lineTo(curveEndX, plotBottom)
        fillPath.close()

        drawPath(
          path = fillPath,
          brush =
            Brush.verticalGradient(
              colors = listOf(curveStrokeColor.copy(alpha = 0.22f), Color.Transparent),
              startY = plotTop,
              endY = plotBottom,
            ),
        )
        drawPath(
          path = linePath,
          color = curveStrokeColor,
          style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Subtle mini projection line from curve anchor towards Stop Loss direction
        val entryDot = Offset(curveEndX, yEntry)

        // 4. Horizontal Price Levels
        // Base Liquidation (0.00%)
        if (yBase != null) {
          drawLine(
            color = baseLiqColor.copy(alpha = 0.72f),
            start = Offset(plotLeft, yBase),
            end = Offset(plotRight, yBase),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = baseDashEffect,
          )
        }

        // Stop Loss line
        drawLine(
          color = slColor,
          start = Offset(plotLeft, ySl),
          end = Offset(plotRight, ySl),
          strokeWidth = 1.6.dp.toPx(),
          pathEffect = slDashEffect,
        )

        // Entry hairline
        drawLine(
          color = entryColor.copy(alpha = 0.78f),
          start = Offset(plotLeft, yEntry),
          end = Offset(plotRight, yEntry),
          strokeWidth = 1.2.dp.toPx(),
        )
        // Entry glowing anchor node
        drawCircle(entryColor.copy(alpha = 0.22f), 7.5.dp.toPx(), entryDot)
        drawCircle(entryColor, 3.8.dp.toPx(), entryDot)

        // Adjusted Liquidation line with soft glow halo
        if (yAdj != null) {
          drawLine(
            color = adjColor.copy(alpha = 0.24f),
            start = Offset(plotLeft, yAdj),
            end = Offset(plotRight, yAdj),
            strokeWidth = 6.dp.toPx(),
          )
          drawLine(
            color = adjColor,
            start = Offset(plotLeft, yAdj),
            end = Offset(plotRight, yAdj),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
          )
          drawCircle(
            color = adjColor,
            radius = 3.5.dp.toPx(),
            center = Offset(plotRight - 2.dp.toPx(), yAdj),
          )
        }

        // 5. Right-side collision-free price pill tags
        val tagH = 16.dp.toPx()
        val rawTags = buildList {
          add(
            ChartPriceTag(
              id = "entry",
              label = "ENT ${QuickTradeCalculator.formatPrice(entryPrice, 0)}",
              targetY = yEntry,
              resolvedY = yEntry,
              bgColor = entryColor,
              fgColor = if (glass.isLight) Color.White else Color(0xFF0A0D10),
            )
          )
          add(
            ChartPriceTag(
              id = "sl",
              label = "SL ${QuickTradeCalculator.formatPrice(stopLossPrice, 0)}",
              targetY = ySl,
              resolvedY = ySl,
              bgColor = slColor,
              fgColor = Color.White,
            )
          )
          if (baseLiqPrice != null && yBase != null) {
            add(
              ChartPriceTag(
                id = "base",
                label = "BAS ${QuickTradeCalculator.formatPrice(baseLiqPrice, 0)}",
                targetY = yBase,
                resolvedY = yBase,
                bgColor = if (glass.isLight) Color(0xFFE7EBF2) else Color(0xFF202833),
                fgColor = baseLiqColor,
                borderColor = baseLiqColor.copy(alpha = 0.5f),
              )
            )
          }
          if (animatedAdjPrice != null && yAdj != null) {
            val isLightAdj = !isSlCrossed && (adjColor.red * 0.299f + adjColor.green * 0.587f + adjColor.blue * 0.114f) > 0.6f
            add(
              ChartPriceTag(
                id = "adj",
                label = "LIQ ${QuickTradeCalculator.formatPrice(animatedAdjPrice, 0)}",
                targetY = yAdj,
                resolvedY = yAdj,
                bgColor = adjColor,
                fgColor = if (isLightAdj) pillDarkText else Color.White,
              )
            )
          }
        }

        // Resolve vertical collisions top -> bottom then clamp bottom -> top
        val sortedTags = rawTags.sortedBy { it.targetY }.toMutableList()
        val minGap = tagH + 3.dp.toPx()
        for (i in 1 until sortedTags.size) {
          val prev = sortedTags[i - 1]
          val curr = sortedTags[i]
          if (curr.resolvedY < prev.resolvedY + minGap) {
            sortedTags[i] = curr.copy(resolvedY = prev.resolvedY + minGap)
          }
        }
        val maxY = size.height - tagH / 2f - 2.dp.toPx()
        if (sortedTags.isNotEmpty() && sortedTags.last().resolvedY > maxY) {
          sortedTags[sortedTags.lastIndex] = sortedTags.last().copy(resolvedY = maxY)
          for (i in sortedTags.lastIndex - 1 downTo 0) {
            val next = sortedTags[i + 1]
            val curr = sortedTags[i]
            if (curr.resolvedY > next.resolvedY - minGap) {
              sortedTags[i] = curr.copy(resolvedY = next.resolvedY - minGap)
            }
          }
        }
        val minY = tagH / 2f + 2.dp.toPx()
        sortedTags.forEachIndexed { idx, t ->
          if (t.resolvedY < minY) sortedTags[idx] = t.copy(resolvedY = minY)
        }

        sortedTags.forEach { tag ->
          val pillX = plotRight + 6.dp.toPx()
          val pillW = (axisReservedW - 8.dp.toPx()).coerceAtLeast(48.dp.toPx())
          val pillTop = tag.resolvedY - tagH / 2f

          // Subtle leader connector if shifted away from actual line
          if (abs(tag.resolvedY - tag.targetY) > 3.dp.toPx()) {
            drawLine(
              color = tag.bgColor.copy(alpha = 0.5f),
              start = Offset(plotRight, tag.targetY),
              end = Offset(pillX, tag.resolvedY),
              strokeWidth = 0.9.dp.toPx(),
            )
          }

          drawRoundRect(
            color = tag.bgColor,
            topLeft = Offset(pillX, pillTop),
            size = Size(pillW, tagH),
            cornerRadius = CornerRadius(5.dp.toPx()),
          )
          tag.borderColor?.let { bc ->
            drawRoundRect(
              color = bc,
              topLeft = Offset(pillX, pillTop),
              size = Size(pillW, tagH),
              cornerRadius = CornerRadius(5.dp.toPx()),
              style = Stroke(width = 0.8.dp.toPx()),
            )
          }

          val textLayout = textMeasurer.measure(tag.label, style = tagStyle, maxLines = 1)
          drawText(
            textLayoutResult = textLayout,
            color = tag.fgColor,
            topLeft =
              Offset(
                pillX + (pillW - textLayout.size.width) / 2f,
                pillTop + (tagH - textLayout.size.height) / 2f,
              ),
          )
        }
      }

      // If no adjusted liquidation line can be plotted (denom <= 0 or lev < 1x), show centered badge
      if (adjustedLiqPrice == null && statusWarning != null) {
        Surface(
          color =
            if (glass.isLight) Color.White.copy(alpha = 0.92f)
            else Color(0xFF14181F).copy(alpha = 0.92f),
          shape = RoundedCornerShape(14.dp),
          modifier =
            Modifier.align(Alignment.Center)
              .padding(end = 82.dp, start = 8.dp)
              .border(
                width = 1.dp,
                color = tradingColors.shortAccent.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
              ),
        ) {
          Text(
            text = statusWarning,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = tradingColors.shortAccent,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      }
    }

    // Bottom axis warning pill when SL is crossed or capped at pair max leverage
    if (adjustedLiqPrice != null && statusWarning != null) {
      Surface(
        color =
          if (isSlCrossed) tradingColors.shortAccent.copy(alpha = 0.14f)
          else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = statusWarning,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 9.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = if (isSlCrossed) tradingColors.shortAccent else MaterialTheme.colorScheme.primary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
      }
    }
  }
}

@Composable
private fun LegendChip(label: String, color: Color) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
    Text(
      text = label,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 9.sp,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}
