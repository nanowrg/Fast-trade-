package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.math.QuickTradeCalculator
import com.example.domain.model.EquityPoint
import com.example.domain.model.EquityRange
import com.example.domain.model.ExchangeId
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTradingColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Characteristic brand accent colors for each supported exchange, tuned for crisp legibility
 * across both dark and light Material 3 themes.
 */
fun exchangeBrandColor(exchange: ExchangeId, isLightTheme: Boolean): Color =
  when (exchange) {
    ExchangeId.BITGET -> if (isLightTheme) Color(0xFF008A99) else Color(0xFF00E5EE)
    ExchangeId.BITUNIX -> if (isLightTheme) Color(0xFF008D56) else Color(0xFF00E08E)
  }

/**
 * Lightweight vector-canvas brand emblem drawn right beside the exchange name so users can
 * distinguish Bitget vs Bitunix at a glance.
 */
@Composable
fun ExchangeBrandEmblem(
  exchange: ExchangeId,
  brandColor: Color,
  size: Dp = 22.dp,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = brandColor.copy(alpha = 0.14f),
    shape = RoundedCornerShape(7.dp),
    modifier =
      modifier
        .size(size)
        .border(1.dp, brandColor.copy(alpha = 0.42f), RoundedCornerShape(7.dp)),
  ) {
    Canvas(modifier = Modifier.padding(4.dp)) {
      val w = this.size.width
      val h = this.size.height
      val stroke = Stroke(width = (w * 0.16f).coerceAtLeast(1.8.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)
      when (exchange) {
        ExchangeId.BITGET -> {
          // Bitget signature opposing dual chevrons
          val upper =
            Path().apply {
              moveTo(w * 0.18f, h * 0.16f)
              lineTo(w * 0.62f, h * 0.48f)
              lineTo(w * 0.18f, h * 0.72f)
            }
          val lower =
            Path().apply {
              moveTo(w * 0.82f, h * 0.28f)
              lineTo(w * 0.38f, h * 0.56f)
              lineTo(w * 0.82f, h * 0.86f)
            }
          drawPath(path = upper, color = brandColor, style = stroke)
          drawPath(path = lower, color = brandColor.copy(alpha = 0.82f), style = stroke)
        }
        ExchangeId.BITUNIX -> {
          // Bitunix crisp interlocking X-diamond fintech mark
          val leftWing =
            Path().apply {
              moveTo(w * 0.14f, h * 0.22f)
              lineTo(w * 0.50f, h * 0.50f)
              lineTo(w * 0.14f, h * 0.78f)
            }
          val rightWing =
            Path().apply {
              moveTo(w * 0.86f, h * 0.22f)
              lineTo(w * 0.50f, h * 0.50f)
              lineTo(w * 0.86f, h * 0.78f)
            }
          drawPath(path = leftWing, color = brandColor, style = stroke)
          drawPath(path = rightWing, color = brandColor, style = stroke)
          drawCircle(
            color = brandColor,
            radius = (w * 0.11f).coerceAtLeast(1.5.dp.toPx()),
            center = Offset(w * 0.5f, h * 0.20f),
          )
        }
      }
    }
  }
}

private data class ComputedCurveGeometry(
  val offsets: List<Offset>,
  val strokePath: Path,
  val fillPath: Path,
  val minVal: Double,
  val maxVal: Double,
)

@Composable
fun AccountEquityCurveCard(
  totalEquityUsdt: Double?,
  points: List<EquityPoint>,
  selectedRange: EquityRange,
  expanded: Boolean,
  backgroundSyncActive: Boolean = false,
  availableUsdt: Double? = null,
  unrealizedPnlUsdt: Double = 0.0,
  exposedRiskUsdt: Double? = null,
  exchangeLabel: String? = null,
  onToggleExpand: () -> Unit,
  onSelectRange: (EquityRange) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current

  val startEquity = points.firstOrNull()?.balanceUsdt
  val endEquity = totalEquityUsdt ?: points.lastOrNull()?.balanceUsdt
  val overallDelta =
    if (startEquity != null && endEquity != null && points.size >= 2) endEquity - startEquity
    else 0.0
  val overallDeltaPct =
    if (startEquity != null && startEquity > 0.0 && points.size >= 2)
      (overallDelta / startEquity) * 100.0
    else 0.0

  val isOverallPositive = overallDelta >= 0.0
  val trendColor =
    when {
      points.size < 2 -> MaterialTheme.colorScheme.primary
      isOverallPositive -> tradingColors.longAccent
      else -> tradingColors.shortAccent
    }

  // Keep scrub state stable across live 750ms equity ticks so finger drag never resets mid-gesture
  var scrubbedIndex by remember(selectedRange, expanded) { mutableStateOf<Int?>(null) }
  var chartSize by remember { mutableStateOf(IntSize.Zero) }
  val latestPointCount by rememberUpdatedState(points.size)

  val safeScrubIdx = scrubbedIndex?.takeIf { points.isNotEmpty() }?.coerceIn(0, points.lastIndex)
  val activePoint = safeScrubIdx?.let { points.getOrNull(it) }
  val displayedValue = activePoint?.balanceUsdt ?: endEquity
  val displayedDelta =
    if (startEquity != null && displayedValue != null && points.size >= 2)
      displayedValue - startEquity
    else 0.0
  val displayedDeltaPct =
    if (startEquity != null && startEquity > 0.0 && displayedValue != null && points.size >= 2)
      (displayedDelta / startEquity) * 100.0
    else 0.0

  // Compute progress fraction for the signature calibrated ruler track
  val rulerProgress =
    remember(points, displayedValue) {
      if (points.size >= 2 && displayedValue != null) {
        val minP = points.minOf { it.balanceUsdt }
        val maxP = points.maxOf { it.balanceUsdt }
        val span = (maxP - minP).takeIf { it > 1e-6 }
        if (span != null) ((displayedValue - minP) / span).toFloat().coerceIn(0.08f, 0.94f)
        else 0.50f
      } else {
        0.50f
      }
    }

  val cardShape = RoundedCornerShape(30.dp)
  val toggleInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .liquidGlassSurface(
          shape = cardShape,
          cornerRadius = 30.dp,
          specularAccent = if (expanded) trendColor else null,
        )
        .pulsingGlowBorder(
          color = trendColor,
          cornerRadius = 30.dp,
          isActive = backgroundSyncActive || expanded,
          strokeWidth = 1.dp,
          minAlpha = 0.06f,
          maxAlpha = if (expanded) 0.30f else 0.18f,
          durationMs = 2600,
        )
        .testTag("equity_curve_card"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Hero telemetry header (tappable anywhere, minimum 48dp touch height)
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .springPress(toggleInteraction, pressedScale = 0.985f)
            .clip(cardShape)
            .clickable(
              interactionSource = toggleInteraction,
              indication = null,
            ) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onToggleExpand()
            }
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("equity_curve_toggle"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Text(
                text = "Balance total",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (backgroundSyncActive) {
                PulsingStatusDot(
                  color = tradingColors.longAccent,
                  isActive = true,
                  dotSize = 4.5.dp,
                )
              }
            }
            Text(
              text =
                buildString {
                  append(exchangeLabel ?: "Equity en vivo")
                  append(" · ${selectedRange.label}")
                  if (backgroundSyncActive) append(" · 24/7")
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(40.dp)
                .liquidGlassSurface(shape = CircleShape, elevated = true),
          ) {
            Icon(
              imageVector =
                if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
              contentDescription = if (expanded) "Contraer gráfica" else "Ver gráfica de balance",
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        // Giant ultra-clean hero balance + delta on right
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            OdometerText(
              text =
                displayedValue?.let { QuickTradeCalculator.formatUsdt(it) } ?: "---",
              style =
                TextStyle(
                  fontFamily = com.example.ui.theme.PlusJakartaSansFontFamily,
                  fontWeight = FontWeight.Normal,
                  fontSize = 36.sp,
                  letterSpacing = (-1.2).sp,
                ),
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "USDT",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 12.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(bottom = 7.dp),
            )
          }

          if (points.size >= 2) {
            val sign = if (displayedDelta >= 0.0) "+" else "-"
            Text(
              text = "$sign${String.format(Locale.US, "%.2f", abs(displayedDeltaPct))}% / ${selectedRange.label}",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = trendColor,
              modifier = Modifier.padding(bottom = 7.dp),
            )
          } else if (!expanded) {
            MiniInlineSparkline(
              points = points,
              color = trendColor,
              modifier = Modifier.width(46.dp).height(18.dp).padding(bottom = 4.dp),
            )
          }
        }

        // Signature calibrated horizontal ruler track with glowing emerald ring indicator
        CalibratedRulerTrack(
          progress = rulerProgress,
          activeColor = trendColor,
          rangeStart = (rulerProgress - 0.16f).coerceAtLeast(0f),
          rangeEnd = (rulerProgress + 0.16f).coerceAtMost(1f),
        )

        // 3-column mini telemetry gauges separated by subtle vertical hairlines
        val eqRef = (endEquity ?: availableUsdt ?: 0.0).coerceAtLeast(1e-6)
        val availVal = availableUsdt ?: endEquity
        val availPct =
          if (availVal != null && eqRef > 0.001) ((availVal / eqRef) * 100.0).coerceIn(0.0, 100.0)
          else 100.0
        val pnlPct =
          if (eqRef > 0.001 && abs(unrealizedPnlUsdt) > 0.001)
            (unrealizedPnlUsdt / eqRef) * 100.0
          else displayedDeltaPct
        val pnlColor =
          when {
            pnlPct > 0.001 -> tradingColors.longAccent
            pnlPct < -0.001 -> tradingColors.shortAccent
            else -> MaterialTheme.colorScheme.onSurface
          }
        val riskVal = exposedRiskUsdt ?: 0.0
        val riskPct = if (eqRef > 0.001) ((riskVal / eqRef) * 100.0).coerceIn(0.0, 100.0) else 0.0
        val riskColor =
          when {
            riskVal <= 0.001 -> tradingColors.longAccent
            riskPct >= 5.0 -> tradingColors.shortAccent
            else -> MaterialTheme.colorScheme.onSurface
          }

        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          MiniMetricGauge(
            valueText = if (availVal != null) "${String.format(Locale.US, "%.0f", availPct)}%" else "--",
            label = "Disponible",
            progress = (availPct / 100.0).toFloat(),
            accentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
            modifier = Modifier.weight(1f),
          )
          Box(
            modifier =
              Modifier.width(1.dp)
                .height(32.dp)
                .padding(vertical = 2.dp)
                .let { mod ->
                  val dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                  mod.border(0.5.dp, dividerColor)
                }
          )
          MiniMetricGauge(
            valueText = "${if (pnlPct >= 0.0) "+" else ""}${String.format(Locale.US, "%.2f", pnlPct)}%",
            label = "PnL vivo",
            progress = (abs(pnlPct) / 10.0).toFloat().coerceIn(0.12f, 1f),
            accentColor = pnlColor,
            modifier = Modifier.weight(1f),
          )
          Box(
            modifier =
              Modifier.width(1.dp)
                .height(32.dp)
                .padding(vertical = 2.dp)
                .let { mod ->
                  val dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                  mod.border(0.5.dp, dividerColor)
                }
          )
          MiniMetricGauge(
            valueText = if (riskVal > 0.001) "-${String.format(Locale.US, "%.1f", riskPct)}%" else "0.0%",
            label = "Riesgo SL",
            progress = if (riskVal > 0.001) (riskPct / 10.0).toFloat().coerceIn(0.14f, 1f) else 0.08f,
            accentColor =
              if (riskPct >= 5.0) tradingColors.shortAccent
              else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            modifier = Modifier.weight(1f),
          )
        }
      }

      AnimatedVisibility(
        visible = expanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Time range pills + active scrubbed readout
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            if (activePoint != null) {
              val fmtPattern =
                if (selectedRange == EquityRange.WEEK_7D) "dd/MM HH:mm" else "HH:mm:ss"
              val dateFormatter =
                remember(fmtPattern) { SimpleDateFormat(fmtPattern, Locale.US) }
              val timeStr =
                remember(activePoint.timestampMillis, dateFormatter) {
                  dateFormatter.format(Date(activePoint.timestampMillis))
                }
              val sign = if (displayedDelta >= 0.0) "+" else "-"
              val suffixLabel = activePoint.label?.let { " · $it" } ?: ""
              Text(
                text = "$timeStr · $sign$${QuickTradeCalculator.formatUsdt(abs(displayedDelta))}$suffixLabel",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = trendColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 6.dp),
              )
            } else {
              val sign = if (overallDelta >= 0.0) "+" else "-"
              Text(
                text =
                  if (points.size >= 2)
                    "${selectedRange.label}: $sign$${QuickTradeCalculator.formatUsdt(abs(overallDelta))} USDT"
                  else "Esperando puntos de cuenta...",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 6.dp),
              )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              if (backgroundSyncActive) {
                Surface(
                  color = tradingColors.longAccent.copy(alpha = 0.14f),
                  shape = CircleShape,
                ) {
                  Text(
                    text = "24/7",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = tradingColors.longAccent,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                  )
                }
              }
              EquityRange.entries.forEach { range ->
                val isSel = range == selectedRange
                Surface(
                  color =
                    if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    else MaterialTheme.colorScheme.surface,
                  shape = CircleShape,
                  modifier =
                    Modifier.clip(CircleShape)
                      .clickable { onSelectRange(range) }
                      .testTag("equity_range_${range.name.lowercase()}"),
                ) {
                  Text(
                    text = range.label,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                    color =
                      if (isSel) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }

          if (points.size < 2) {
            Box(
              modifier = Modifier.fillMaxWidth().height(72.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Se mostrará la curva conforme cambie tu equity o cierres operaciones.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            val geometry =
              remember(points, chartSize) {
                if (chartSize.width <= 0 || chartSize.height <= 0) null
                else buildSmoothCurveGeometry(points, chartSize)
              }

            val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            val surfaceBg = MaterialTheme.colorScheme.surface
            val baselineDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 8f)) }
            val fillBrush =
              remember(trendColor, chartSize.height) {
                Brush.verticalGradient(
                  colors = listOf(trendColor.copy(alpha = 0.28f), trendColor.copy(alpha = 0.01f)),
                  startY = 0f,
                  endY = chartSize.height.toFloat().coerceAtLeast(1f),
                )
              }

            Canvas(
              modifier =
                Modifier.fillMaxWidth()
                  .height(104.dp)
                  .onSizeChanged { chartSize = it }
                  .pointerInput(Unit) {
                    detectTapGestures(
                      onTap = { offset ->
                        val count = latestPointCount
                        if (count >= 2) {
                          val idx = nearestPointIndex(offset.x, size.width.toFloat(), count)
                          scrubbedIndex = if (scrubbedIndex == idx) null else idx
                        }
                      }
                    )
                  }
                  .pointerInput(Unit) {
                    detectDragGestures(
                      onDragStart = { offset ->
                        val count = latestPointCount
                        if (count >= 2) {
                          scrubbedIndex = nearestPointIndex(offset.x, size.width.toFloat(), count)
                        }
                      },
                      onDrag = { change, _ ->
                        change.consume()
                        val count = latestPointCount
                        if (count >= 2) {
                          val idx = nearestPointIndex(change.position.x, size.width.toFloat(), count)
                          if (idx != scrubbedIndex) {
                            scrubbedIndex = idx
                          }
                        }
                      },
                      onDragEnd = { scrubbedIndex = null },
                      onDragCancel = { scrubbedIndex = null },
                    )
                  }
                  .testTag("equity_curve_canvas")
            ) {
              val geo = geometry ?: return@Canvas
              // Baseline dotted line at starting equity height
              val startY = geo.offsets.firstOrNull()?.y ?: (size.height / 2f)
              drawLine(
                color = outlineColor,
                start = Offset(0f, startY),
                end = Offset(size.width, startY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = baselineDashEffect,
              )

              // Soft gradient fill under curve
              drawPath(
                path = geo.fillPath,
                brush = fillBrush,
              )

              // Crisp smooth curve stroke
              drawPath(
                path = geo.strokePath,
                color = trendColor,
                style =
                  Stroke(
                    width = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                  ),
              )

              // Scrub crosshair or live end node
              val activeIdx = safeScrubIdx ?: geo.offsets.lastIndex
              val node = geo.offsets.getOrNull(activeIdx)
              if (node != null) {
                if (safeScrubIdx != null) {
                  drawLine(
                    color = trendColor.copy(alpha = 0.5f),
                    start = Offset(node.x, 4.dp.toPx()),
                    end = Offset(node.x, size.height - 4.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                  )
                }
                drawCircle(
                  color = trendColor.copy(alpha = 0.25f),
                  radius = 6.5.dp.toPx(),
                  center = node,
                )
                drawCircle(
                  color = surfaceBg,
                  radius = 3.8.dp.toPx(),
                  center = node,
                )
                drawCircle(
                  color = trendColor,
                  radius = 2.6.dp.toPx(),
                  center = node,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MiniInlineSparkline(
  points: List<EquityPoint>,
  color: Color,
  modifier: Modifier = Modifier,
) {
  var boxSize by remember { mutableStateOf(IntSize.Zero) }
  val strokePath =
    remember(points, boxSize) {
      if (boxSize.width <= 0 || boxSize.height <= 0 || points.size < 2) null
      else buildSmoothCurveGeometry(points, boxSize, padVerticalDp = 2f).strokePath
    }
  Canvas(modifier = modifier.onSizeChanged { boxSize = it }) {
    val path = strokePath ?: return@Canvas
    drawPath(
      path = path,
      color = color,
      style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
  }
}

private fun nearestPointIndex(touchX: Float, totalWidth: Float, count: Int): Int {
  if (count <= 1 || totalWidth <= 0f) return 0
  val ratio = (touchX / totalWidth).coerceIn(0f, 1f)
  return (ratio * (count - 1)).roundToInt().coerceIn(0, count - 1)
}

private fun buildSmoothCurveGeometry(
  points: List<EquityPoint>,
  size: IntSize,
  padVerticalDp: Float = 10f,
): ComputedCurveGeometry {
  val w = size.width.toFloat()
  val h = size.height.toFloat()
  val padX = 4f
  val padY = padVerticalDp.coerceAtMost(h * 0.25f)
  val usableW = (w - padX * 2f).coerceAtLeast(1f)
  val usableH = (h - padY * 2f).coerceAtLeast(1f)

  val minVal = points.minOf { it.balanceUsdt }
  val maxVal = points.maxOf { it.balanceUsdt }
  val span = (maxVal - minVal).takeIf { it > 1e-6 } ?: maxOf(maxVal * 0.002, 0.1)

  val offsets =
    points.mapIndexed { idx, pt ->
      val x =
        if (points.size == 1) padX + usableW / 2f
        else padX + (idx.toFloat() / (points.size - 1)) * usableW
      val normY = ((pt.balanceUsdt - minVal) / span).toFloat().coerceIn(0f, 1f)
      val y = padY + (1f - normY) * usableH
      Offset(x, y)
    }

  val strokePath = Path()
  val fillPath = Path()
  if (offsets.isNotEmpty()) {
    strokePath.moveTo(offsets[0].x, offsets[0].y)
    fillPath.moveTo(offsets[0].x, h)
    fillPath.lineTo(offsets[0].x, offsets[0].y)

    for (i in 0 until offsets.lastIndex) {
      val p0 = offsets[i]
      val p1 = offsets[i + 1]
      val ctrlX = (p0.x + p1.x) / 2f
      strokePath.cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
      fillPath.cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
    }

    val last = offsets.last()
    fillPath.lineTo(last.x, h)
    fillPath.close()
  }

  return ComputedCurveGeometry(
    offsets = offsets,
    strokePath = strokePath,
    fillPath = fillPath,
    minVal = minVal,
    maxVal = maxVal,
  )
}
