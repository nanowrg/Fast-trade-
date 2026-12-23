package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.math.QuickTradeCalculator
import com.example.domain.model.TradeDirection
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTradingColors
import java.util.Locale
import kotlin.math.abs

/**
 * #7 Subtle OLED ambient glow behind the top header using theme's primary accent.
 */
fun Modifier.terminalAmbientGlow(
  accentColor: Color,
  alpha: Float = 0.055f,
): Modifier =
  this.drawBehind {
    val radius = size.width * 0.95f
    drawRect(
      brush =
        Brush.radialGradient(
          colors = listOf(accentColor.copy(alpha = alpha), Color.Transparent),
          center = Offset(size.width * 0.5f, -radius * 0.18f),
          radius = radius,
        )
    )
  }

/**
 * #8 Lightweight tactile spring compression on press without blocking clicks.
 */
fun Modifier.pressScale(
  interactionSource: MutableInteractionSource,
  pressedScale: Float = 0.955f,
): Modifier = composed {
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) pressedScale else 1f,
      animationSpec = LiquidSpringSpecs.ElasticPress,
      label = "press_scale",
    )
  this.graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

/**
 * #4 Lightweight breathing status dot for LIVE ticker and active open positions.
 */
@Composable
fun PulsingStatusDot(
  color: Color,
  isActive: Boolean,
  dotSize: Dp = 7.dp,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.size(dotSize * 2.3f),
    contentAlignment = Alignment.Center,
  ) {
    if (isActive) {
      val transition = rememberInfiniteTransition(label = "status_dot_pulse")
      val haloScale by
        transition.animateFloat(
          initialValue = 1.0f,
          targetValue = 2.15f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "halo_scale",
        )
      val haloAlpha by
        transition.animateFloat(
          initialValue = 0.54f,
          targetValue = 0.0f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "halo_alpha",
        )
      val echoScale by
        transition.animateFloat(
          initialValue = 1.0f,
          targetValue = 1.65f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 1500, delayMillis = 280, easing = FastOutSlowInEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "echo_scale",
        )
      val echoAlpha by
        transition.animateFloat(
          initialValue = 0.36f,
          targetValue = 0.0f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 1500, delayMillis = 280, easing = FastOutSlowInEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "echo_alpha",
        )
      Box(
        modifier =
          Modifier.size(dotSize)
            .graphicsLayer {
              scaleX = haloScale
              scaleY = haloScale
              alpha = haloAlpha
            }
            .clip(CircleShape)
            .background(color)
      )
      Box(
        modifier =
          Modifier.size(dotSize)
            .graphicsLayer {
              scaleX = echoScale
              scaleY = echoScale
              alpha = echoAlpha
            }
            .clip(CircleShape)
            .background(color)
      )
    }
    Box(modifier = Modifier.size(dotSize).clip(CircleShape).background(color))
  }
}

/**
 * Lightweight GPU alpha-only breathing animation for pending unfilled LIMIT orders.
 */
@Composable
fun rememberBreathingBorderColor(
  baseColor: Color,
  minAlpha: Float = 0.25f,
  maxAlpha: Float = 0.9f,
): Color {
  val transition = rememberInfiniteTransition(label = "pending_order_breath")
  val alpha by
    transition.animateFloat(
      initialValue = minAlpha,
      targetValue = maxAlpha,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pending_border_alpha",
    )
  return baseColor.copy(alpha = alpha)
}

/**
 * #5 Fast odometer-style vertical slide transition for changing live numeric values.
 */
@Composable
fun OdometerText(
  text: String,
  style: TextStyle,
  color: Color,
  modifier: Modifier = Modifier,
) {
  AnimatedContent(
    targetState = text,
    transitionSpec = {
      (slideInVertically(animationSpec = tween(135)) { height -> height / 3 } +
        fadeIn(animationSpec = tween(135))) togetherWith
        (slideOutVertically(animationSpec = tween(110)) { height -> -height / 3 } +
          fadeOut(animationSpec = tween(110)))
    },
    label = "odometer_text",
    modifier = modifier,
  ) { target ->
    Text(
      text = target,
      style = style,
      color = color,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * #2 Minimalist 3-point safety distance micro-bar showing Entry, Stop Loss, and Liquidation spacing.
 */
@Composable
fun SafetyDistanceBar(
  direction: TradeDirection,
  entryPrice: Double,
  stopLossPrice: Double,
  liquidationPrice: Double,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val dirColor =
    if (direction == TradeDirection.LONG) tradingColors.longAccent else tradingColors.shortAccent
  val slColor = MaterialTheme.colorScheme.primary
  val liqColor = tradingColors.consoleWarn
  val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

  val totalSpan = abs(entryPrice - liquidationPrice).coerceAtLeast(1e-9)
  val slRatio = (abs(entryPrice - stopLossPrice) / totalSpan).toFloat().coerceIn(0.06f, 0.94f)

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
      val cy = size.height / 2f
      val pad = 6.dp.toPx()
      val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
      val holeColor = tradingColors.cardElevated

      val (entryX, slX, liqX) =
        if (direction == TradeDirection.LONG) {
          val lX = pad
          val eX = pad + usableW
          val sX = eX - usableW * slRatio
          Triple(eX, sX, lX)
        } else {
          val eX = pad
          val lX = pad + usableW
          val sX = eX + usableW * slRatio
          Triple(eX, sX, lX)
        }

      // Calibrated end ticks & hairline rail
      drawLine(trackColor, Offset(pad, cy - 4.dp.toPx()), Offset(pad, cy + 4.dp.toPx()), 1.2.dp.toPx())
      drawLine(
        trackColor,
        Offset(pad + usableW, cy - 4.dp.toPx()),
        Offset(pad + usableW, cy + 4.dp.toPx()),
        1.2.dp.toPx(),
      )
      drawLine(trackColor, Offset(pad, cy), Offset(pad + usableW, cy), 1.4.dp.toPx())

      // Safe SL buffer segment between Liq and SL
      val bufStart = minOf(liqX, slX)
      val bufEnd = maxOf(liqX, slX)
      drawRoundRect(
        color = liqColor.copy(alpha = 0.38f),
        topLeft = Offset(bufStart, cy - 2.2.dp.toPx()),
        size = Size((bufEnd - bufStart).coerceAtLeast(1f), 4.4.dp.toPx()),
        cornerRadius = CornerRadius(2.2.dp.toPx()),
      )

      // Active SL risk zone between Entry and SL
      val riskStart = minOf(entryX, slX)
      val riskEnd = maxOf(entryX, slX)
      drawRoundRect(
        color = dirColor.copy(alpha = 0.85f),
        topLeft = Offset(riskStart, cy - 2.4.dp.toPx()),
        size = Size((riskEnd - riskStart).coerceAtLeast(1f), 4.8.dp.toPx()),
        cornerRadius = CornerRadius(2.4.dp.toPx()),
      )

      drawCircle(color = liqColor, radius = 3.2.dp.toPx(), center = Offset(liqX, cy))
      drawRoundRect(
        color = slColor,
        topLeft = Offset(slX - 2.dp.toPx(), cy - 5.dp.toPx()),
        size = Size(4.dp.toPx(), 10.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx()),
      )
      // Signature hollow ring dot for Entry
      drawCircle(color = dirColor.copy(alpha = 0.25f), radius = 7.dp.toPx(), center = Offset(entryX, cy))
      drawCircle(color = dirColor, radius = 5.dp.toPx(), center = Offset(entryX, cy))
      drawCircle(color = holeColor, radius = 2.1.dp.toPx(), center = Offset(entryX, cy))
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      if (direction == TradeDirection.LONG) {
        Text(
          text = "Liq",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 9.sp,
          color = liqColor,
        )
        Text(
          text = "SL · Margen seguridad",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 9.sp,
          color = slColor,
        )
        Text(
          text = "Entry",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 9.sp,
          fontWeight = FontWeight.Bold,
          color = dirColor,
        )
      } else {
        Text(
          text = "Entry",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 9.sp,
          fontWeight = FontWeight.Bold,
          color = dirColor,
        )
        Text(
          text = "SL · Margen seguridad",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 9.sp,
          color = slColor,
        )
        Text(
          text = "Liq",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 9.sp,
          color = liqColor,
        )
      }
    }
  }
}

/**
 * Dual-zone outcome bar anchored at Entry (center):
 * Left = risk toward SL, Center = Entry (start), Right = BE -> profit / TP (if present).
 * Works identically for both LONG and SHORT so right always means winning and left always means SL risk.
 */
@Composable
fun DualOutcomeEntryBar(
  direction: TradeDirection,
  entryPrice: Double,
  stopLossPrice: Double?,
  breakEvenPrice: Double?,
  takeProfitPrice: Double?,
  markPrice: Double?,
  beLabel: String,
  pricePlace: Int,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val current = markPrice ?: entryPrice
  val signedMove =
    when (direction) {
      TradeDirection.LONG -> current - entryPrice
      TradeDirection.SHORT -> entryPrice - current
    }

  val beDist =
    breakEvenPrice?.let { abs(it - entryPrice) }?.takeIf { it > 0.0 } ?: (entryPrice * 0.001)
  val slDist =
    stopLossPrice?.let { abs(entryPrice - it) }?.takeIf { it > 0.0 } ?: (entryPrice * 0.02)
  val tpDist =
    takeProfitPrice?.let { abs(it - entryPrice) }?.takeIf { it > beDist }

  val entryAnchor = 0.44f
  val beAnchor = if (tpDist != null) 0.68f else 0.72f

  val markerFraction: Float =
    when {
      signedMove < 0.0 -> {
        val lossRatio = (abs(signedMove) / slDist).toFloat().coerceIn(0f, 1f)
        entryAnchor * (1f - lossRatio)
      }
      signedMove <= beDist -> {
        val feeRatio = (signedMove / beDist).toFloat().coerceIn(0f, 1f)
        entryAnchor + feeRatio * (beAnchor - entryAnchor)
      }
      else -> {
        val targetSpan =
          if (tpDist != null) (tpDist - beDist).coerceAtLeast(1e-9)
          else maxOf(beDist * 4.0, slDist * 0.5).coerceAtLeast(1e-9)
        val profitRatio = ((signedMove - beDist) / targetSpan).toFloat().coerceIn(0f, 1f)
        beAnchor + profitRatio * (1f - beAnchor)
      }
    }.coerceIn(0.02f, 0.98f)

  val isNegative = signedMove < 0.0
  val isPastBe = signedMove >= beDist
  val activeColor =
    when {
      isNegative -> tradingColors.shortAccent
      isPastBe -> tradingColors.longAccent
      else -> tradingColors.consoleInfo
    }

  val statusLabel =
    when {
      isNegative && stopLossPrice != null -> {
        val pctToSl = ((abs(signedMove) / slDist) * 100.0).coerceIn(0.0, 100.0)
        "-${String.format(Locale.US, "%.0f", pctToSl)}% al SL"
      }
      isNegative -> "En negativo"
      isPastBe && tpDist != null -> {
        val pctToTp =
          (((signedMove - beDist) / (tpDist - beDist).coerceAtLeast(1e-9)) * 100.0).coerceIn(
            0.0,
            100.0,
          )
        "Sobre $beLabel · ${String.format(Locale.US, "%.0f", pctToTp)}% TP"
      }
      isPastBe -> "Sobre $beLabel ✓"
      else -> "Hacia $beLabel"
    }

  val entryStr = QuickTradeCalculator.formatPrice(entryPrice, pricePlace)
  val slStr = stopLossPrice?.let { QuickTradeCalculator.formatPrice(it, pricePlace) } ?: "--"
  val beStr = breakEvenPrice?.let { QuickTradeCalculator.formatPrice(it, pricePlace) } ?: "--"
  val tpStr = takeProfitPrice?.let { QuickTradeCalculator.formatPrice(it, pricePlace) }

  val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
  val slColor =
    if (stopLossPrice != null) tradingColors.shortAccent
    else MaterialTheme.colorScheme.onSurfaceVariant
  val entryColor = MaterialTheme.colorScheme.onSurface
  val beColor = if (isPastBe) tradingColors.longAccent else tradingColors.consoleInfo

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    // Aligned price headers directly over the 3 outcome anchors (SL <- Entry -> BE [+ TP])
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      Column(horizontalAlignment = Alignment.Start) {
        Text(
          text = "SL",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 9.sp,
          color = slColor.copy(alpha = 0.85f),
        )
        Text(
          text = slStr,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = slColor,
          maxLines = 1,
        )
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "Entry",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 9.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = entryStr,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = entryColor,
          maxLines = 1,
        )
      }

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = beLabel,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 9.sp,
          color = beColor.copy(alpha = 0.9f),
        )
        Text(
          text = beStr,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = beColor,
          maxLines = 1,
        )
      }

      if (tpStr != null) {
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "TP",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.sp,
            color = tradingColors.longAccent.copy(alpha = 0.85f),
          )
          Text(
            text = tpStr,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = tradingColors.longAccent,
            maxLines = 1,
          )
        }
      }
    }

    Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
      val cy = size.height / 2f
      val pad = 4.dp.toPx()
      val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
      val entryX = pad + usableW * entryAnchor
      val beX = pad + usableW * beAnchor
      val markerX = pad + usableW * markerFraction

      // Base full track
      drawRoundRect(
        color = trackColor,
        topLeft = Offset(pad, cy - 1.5.dp.toPx()),
        size = Size(usableW, 3.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx()),
      )

      // Active outcome span from Entry to current live marker
      val fillStart = minOf(entryX, markerX)
      val fillEnd = maxOf(entryX, markerX)
      drawRoundRect(
        color = activeColor.copy(alpha = 0.8f),
        topLeft = Offset(fillStart, cy - 1.5.dp.toPx()),
        size = Size((fillEnd - fillStart).coerceAtLeast(2.dp.toPx()), 3.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx()),
      )

      // SL left anchor dot
      drawCircle(
        color = slColor.copy(alpha = 0.75f),
        radius = 2.4.dp.toPx(),
        center = Offset(pad, cy),
      )

      // Entry center tick
      drawLine(
        color = entryColor.copy(alpha = 0.7f),
        start = Offset(entryX, cy - 4.dp.toPx()),
        end = Offset(entryX, cy + 4.dp.toPx()),
        strokeWidth = 1.6.dp.toPx(),
      )

      // BE milestone dot
      drawCircle(
        color = beColor,
        radius = 2.6.dp.toPx(),
        center = Offset(beX, cy),
      )

      // Optional TP right anchor dot
      if (tpStr != null) {
        drawCircle(
          color = tradingColors.longAccent,
          radius = 2.6.dp.toPx(),
          center = Offset(pad + usableW, cy),
        )
      }

      // Live position marker dot with soft outer halo
      drawCircle(
        color = activeColor.copy(alpha = 0.28f),
        radius = 5.4.dp.toPx(),
        center = Offset(markerX, cy),
      )
      drawCircle(
        color = activeColor,
        radius = 3.3.dp.toPx(),
        center = Offset(markerX, cy),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = statusLabel,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 9.sp,
        fontWeight = FontWeight.SemiBold,
        color = activeColor,
      )
      markPrice?.let { mp ->
        Text(
          text = "Mark ${QuickTradeCalculator.formatPrice(mp, pricePlace)}",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 9.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
