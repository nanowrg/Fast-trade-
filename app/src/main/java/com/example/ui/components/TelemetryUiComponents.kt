package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Core obsidian squircle card with subtle hairline border inspired by sleek sports telemetry UI.
 */
@Composable
fun TelemetrySquircleCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 28.dp,
  backgroundColor: Color? = null,
  borderColor: Color? = null,
  borderWidth: Dp = 1.dp,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .liquidGlassSurface(
          shape = shape,
          cornerRadius = cornerRadius,
          tintColor = backgroundColor,
          tintAlpha = if (backgroundColor != null) 0.16f else 0f,
          borderWidth = borderWidth,
          specularAccent = borderColor,
        ),
  ) {
    Column(modifier = Modifier.fillMaxWidth(), content = content)
  }
}

/**
 * Circular hairline arrow pill button (48dp touch target) matching the card action affordance.
 */
@Composable
fun TelemetryArrowCircleButton(
  onClick: () -> Unit,
  contentDescription: String,
  modifier: Modifier = Modifier,
  tint: Color? = null,
  backgroundColor: Color? = null,
  rotatedDegrees: Float = 0f,
) {
  val iconColor = tint ?: MaterialTheme.colorScheme.onSurface
  val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
  val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .size(48.dp)
        .springPress(interaction)
        .liquidGlassSurface(
          shape = CircleShape,
          tintColor = backgroundColor,
          tintAlpha = if (backgroundColor != null) 0.22f else 0f,
          elevated = true,
        )
        .clickable(
          interactionSource = interaction,
          indication = null,
          onClick = {
            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            onClick()
          },
        ),
  ) {
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
      contentDescription = contentDescription,
      tint = iconColor,
      modifier = Modifier.size(18.dp),
    )
  }
}

/**
 * Minimalist horizontal calibrated ruler track with end-ticks, rounded marker pills,
 * and the signature glowing emerald ring dot.
 */
@Composable
fun CalibratedRulerTrack(
  progress: Float,
  modifier: Modifier = Modifier,
  activeColor: Color? = null,
  markers: List<Float> = listOf(0.22f, 0.50f, 0.78f),
  rangeStart: Float? = null,
  rangeEnd: Float? = null,
) {
  val tradingColors = LocalTradingColors.current
  val accent = activeColor ?: tradingColors.longAccent
  val lineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
  val markerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
  val rangeBandColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f)
  val holeColor = tradingColors.cardElevated
  val clampedProgress = progress.coerceIn(0f, 1f)

  Canvas(modifier = modifier.fillMaxWidth().height(18.dp)) {
    val cy = size.height / 2f
    val pad = 8.dp.toPx()
    val usableW = (size.width - pad * 2f).coerceAtLeast(1f)

    // Left & right end ticks
    val tickHalf = 4.dp.toPx()
    drawLine(
      color = lineColor,
      start = Offset(pad, cy - tickHalf),
      end = Offset(pad, cy + tickHalf),
      strokeWidth = 1.2.dp.toPx(),
    )
    drawLine(
      color = lineColor,
      start = Offset(pad + usableW, cy - tickHalf),
      end = Offset(pad + usableW, cy + tickHalf),
      strokeWidth = 1.2.dp.toPx(),
    )

    // Hairline baseline
    drawLine(
      color = lineColor.copy(alpha = 0.7f),
      start = Offset(pad, cy),
      end = Offset(pad + usableW, cy),
      strokeWidth = 1.4.dp.toPx(),
    )

    // Optional shaded range span (like the soft gray band around the green dot)
    if (rangeStart != null && rangeEnd != null) {
      val s = minOf(rangeStart, rangeEnd).coerceIn(0f, 1f)
      val e = maxOf(rangeStart, rangeEnd).coerceIn(0f, 1f)
      val rx = pad + s * usableW
      val rw = ((e - s) * usableW).coerceAtLeast(2.dp.toPx())
      drawRoundRect(
        color = rangeBandColor,
        topLeft = Offset(rx, cy - 3.dp.toPx()),
        size = Size(rw, 6.dp.toPx()),
        cornerRadius = CornerRadius(3.dp.toPx()),
      )
    }

    // Small rounded white reference pills
    markers.forEach { frac ->
      val mx = pad + frac.coerceIn(0f, 1f) * usableW
      val pw = 10.dp.toPx()
      val ph = 4.5.dp.toPx()
      drawRoundRect(
        color = markerColor,
        topLeft = Offset(mx - pw / 2f, cy - ph / 2f),
        size = Size(pw, ph),
        cornerRadius = CornerRadius(2.5.dp.toPx()),
      )
    }

    // Signature hollow emerald ring indicator
    val px = pad + clampedProgress * usableW
    drawCircle(
      color = accent.copy(alpha = 0.24f),
      radius = 9.dp.toPx(),
      center = Offset(px, cy),
    )
    drawCircle(
      color = accent,
      radius = 6.dp.toPx(),
      center = Offset(px, cy),
    )
    drawCircle(
      color = holeColor,
      radius = 2.6.dp.toPx(),
      center = Offset(px, cy),
    )
  }
}

/**
 * Interactive calibrated horizontal slider styled directly after the reference track & hollow ring dot.
 */
@Composable
fun CalibratedRulerSlider(
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
  activeColor: Color? = null,
  zeroMarkerValue: Float? = 0f,
  testTag: String? = null,
) {
  val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-5f)
  val progress = ((value - valueRange.start) / span).coerceIn(0f, 1f)
  val zeroFraction =
    zeroMarkerValue?.let { ((it - valueRange.start) / span).coerceIn(0f, 1f) }
  val tradingColors = LocalTradingColors.current
  val accent = activeColor ?: tradingColors.longAccent
  val lineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
  val holeColor = tradingColors.cardElevated

  fun updateFromX(x: Float, totalWidth: Float) {
    val frac = (x / totalWidth.coerceAtLeast(1f)).coerceIn(0f, 1f)
    onValueChange(valueRange.start + frac * span)
  }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .pointerInput(valueRange) {
          detectTapGestures { offset -> updateFromX(offset.x, size.width.toFloat()) }
        }
        .pointerInput(valueRange) {
          detectHorizontalDragGestures(
            onDragStart = { offset -> updateFromX(offset.x, size.width.toFloat()) },
            onHorizontalDrag = { change, _ ->
              change.consume()
              updateFromX(change.position.x, size.width.toFloat())
            },
          )
        }
        .let { if (testTag != null) it.testTag(testTag) else it },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
      val cy = size.height / 2f
      val pad = 10.dp.toPx()
      val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
      val tickH = 5.dp.toPx()

      // End ticks
      drawLine(lineColor, Offset(pad, cy - tickH), Offset(pad, cy + tickH), 1.3.dp.toPx())
      drawLine(
        lineColor,
        Offset(pad + usableW, cy - tickH),
        Offset(pad + usableW, cy + tickH),
        1.3.dp.toPx(),
      )

      // Base rail
      drawLine(lineColor.copy(alpha = 0.7f), Offset(pad, cy), Offset(pad + usableW, cy), 1.6.dp.toPx())

      // Zero/base anchor pill marker + span band to current thumb
      val thumbX = pad + progress * usableW
      if (zeroFraction != null) {
        val zeroX = pad + zeroFraction * usableW
        val spanStart = minOf(zeroX, thumbX)
        val spanW = abs(thumbX - zeroX).coerceAtLeast(2.dp.toPx())
        drawRoundRect(
          color = accent.copy(alpha = 0.34f),
          topLeft = Offset(spanStart, cy - 3.dp.toPx()),
          size = Size(spanW, 6.dp.toPx()),
          cornerRadius = CornerRadius(3.dp.toPx()),
        )
        drawRoundRect(
          color = Color.White.copy(alpha = 0.88f),
          topLeft = Offset(zeroX - 2.dp.toPx(), cy - 6.dp.toPx()),
          size = Size(4.dp.toPx(), 12.dp.toPx()),
          cornerRadius = CornerRadius(2.dp.toPx()),
        )
      }

      // Signature hollow ring thumb
      drawCircle(accent.copy(alpha = 0.25f), 11.dp.toPx(), Offset(thumbX, cy))
      drawCircle(accent, 7.5.dp.toPx(), Offset(thumbX, cy))
      drawCircle(holeColor, 3.3.dp.toPx(), Offset(thumbX, cy))
    }
  }
}

/**
 * Compact 3-column mini metric gauge matching the Sweet Spot / Swing Speed / Shot Control row.
 */
@Composable
fun MiniMetricGauge(
  valueText: String,
  label: String,
  progress: Float,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Text(
      text = valueText,
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 14.sp,
      color = accentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = label,
      fontFamily = PlusJakartaSansFontFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 11.sp,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Canvas(modifier = Modifier.fillMaxWidth().height(9.dp).padding(top = 3.dp)) {
      val cy = size.height / 2f
      val tickH = 3.dp.toPx()
      drawLine(trackColor, Offset(0f, cy - tickH), Offset(0f, cy + tickH), 1.dp.toPx())
      drawLine(trackColor, Offset(size.width, cy - tickH), Offset(size.width, cy + tickH), 1.dp.toPx())
      drawLine(trackColor, Offset(0f, cy), Offset(size.width, cy), 1.2.dp.toPx())
      val barW = (size.width * progress.coerceIn(0.08f, 1f))
      drawRoundRect(
        color = accentColor,
        topLeft = Offset(0f, cy - 1.9.dp.toPx()),
        size = Size(barW, 3.8.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx()),
      )
    }
  }
}

/**
 * Twin giant squircle highlight card matching the vibrant green ("Most Consistent")
 * and matte obsidian charcoal ("Least Consistent") cards with geometric perforated dot-ring art.
 */
@Composable
fun HighlightStatCard(
  title: String,
  subtitle: String,
  heroValue: String,
  deltaText: String?,
  isVibrantPositive: Boolean,
  modifier: Modifier = Modifier,
  heroUnit: String? = null,
  deltaColor: Color? = null,
  onClick: (() -> Unit)? = null,
  showArtwork: Boolean = true,
  minHeight: Dp = 132.dp,
  cornerRadius: Dp = 30.dp,
  badgeSlot: (@Composable () -> Unit)? = null,
) {
  val tradingColors = LocalTradingColors.current
  val glass = com.example.ui.theme.LocalLiquidGlassPalette.current
  val shape = RoundedCornerShape(cornerRadius)
  val bgBrush =
    remember(isVibrantPositive, tradingColors.longAccent, tradingColors.cardElevated, glass.isLight) {
      if (isVibrantPositive) {
        Brush.verticalGradient(
          colors = listOf(Color(0xFF83EA7E), Color(0xFF4EC755), Color(0xFF2EA33B)),
        )
      } else {
        Brush.verticalGradient(
          colors = listOf(glass.fillTop, glass.fillBottom),
        )
      }
    }
  val titleColor = if (isVibrantPositive) Color.White else MaterialTheme.colorScheme.onSurface
  val subtitleColor =
    if (isVibrantPositive) Color.White.copy(alpha = 0.84f)
    else MaterialTheme.colorScheme.onSurfaceVariant
  val valueColor = if (isVibrantPositive) Color.White else MaterialTheme.colorScheme.onSurface
  val resolvedDeltaColor =
    deltaColor
      ?: if (isVibrantPositive) Color.White.copy(alpha = 0.90f)
      else tradingColors.shortAccent
  val borderBrush =
    if (isVibrantPositive) {
      Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.12f)),
      )
    } else {
      Brush.linearGradient(
        colors = listOf(glass.specularTop, glass.specularBottom),
      )
    }

  val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 10f)) }
  val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }

  Box(
    modifier =
      modifier
        .heightIn(min = minHeight)
        .let { if (onClick != null) it.springPress(interaction) else it }
        .clip(shape)
        .background(bgBrush)
        .liquidShimmerSweep(isActive = isVibrantPositive, alpha = 0.16f, durationMs = 3800)
        .border(1.dp, borderBrush, shape)
        .let {
          if (onClick != null) {
            it.clickable(interactionSource = interaction, indication = null, onClick = onClick)
          } else it
        },
  ) {
    if (showArtwork) {
      Canvas(modifier = Modifier.matchParentSize()) {
        val cx = size.width * 0.56f
        val cy = size.height * 0.86f
        val baseR = size.minDimension * 0.34f
        val dotColor =
          if (isVibrantPositive) Color.White.copy(alpha = 0.18f)
          else if (glass.isLight) Color.Black.copy(alpha = 0.08f)
          else Color.White.copy(alpha = 0.09f)
        val ringColor =
          if (isVibrantPositive) Color.White.copy(alpha = 0.80f)
          else if (glass.isLight) Color.Black.copy(alpha = 0.38f)
          else Color.White.copy(alpha = 0.65f)
        val centerDotColor =
          if (isVibrantPositive) Color(0xFF1A5A20) else tradingColors.shortAccent

        // Concentric perforated telemetry rings
        for (ring in 1..3) {
          val radius = baseR * (0.42f + ring * 0.28f)
          val count = 10 + ring * 6
          for (i in 0 until count) {
            val angle = (2.0 * PI * i) / count
            val dx = cx + (cos(angle) * radius).toFloat()
            val dy = cy + (sin(angle) * radius).toFloat()
            if (dy <= size.height && dy >= size.height * 0.38f) {
              drawCircle(color = dotColor, radius = 2.dp.toPx(), center = Offset(dx, dy))
            }
          }
        }

        // Dashed target reticle ring
        drawCircle(
          color = ringColor,
          radius = baseR * 0.62f,
          center = Offset(cx, cy),
          style = Stroke(width = 1.4.dp.toPx(), pathEffect = dashEffect),
        )

        // Subtle telemetry scatter nodes
        val node1 = Offset(cx + baseR * 0.55f, cy - baseR * 0.28f)
        val node2 = Offset(cx - baseR * 0.50f, cy - baseR * 0.34f)
        drawCircle(Color.White, 4.dp.toPx(), node1)
        drawCircle(if (isVibrantPositive) Color(0xFF1D6E25) else Color(0xFF0A0C0A), 1.8.dp.toPx(), node1)

        if (!isVibrantPositive) {
          drawCircle(tradingColors.shortAccent, 4.dp.toPx(), node2)
          drawCircle(Color(0xFF0A0C0A), 1.8.dp.toPx(), node2)
        } else {
          drawCircle(Color.White, 5.dp.toPx(), Offset(cx, cy))
          drawCircle(centerDotColor, 2.2.dp.toPx(), Offset(cx, cy))
        }
      }
    }

    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
          Text(
            text = title,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = subtitle,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 10.5.sp,
            color = subtitleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        badgeSlot?.invoke()
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = heroValue,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 26.sp,
            letterSpacing = (-0.8).sp,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (heroUnit != null) {
            Text(
              text = heroUnit,
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Normal,
              fontSize = 11.sp,
              color = subtitleColor,
              modifier = Modifier.padding(bottom = 4.dp),
            )
          }
        }
        if (deltaText != null) {
          Text(
            text = deltaText,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            color = resolvedDeltaColor,
            maxLines = 1,
            modifier = Modifier.padding(bottom = 4.dp),
          )
        }
      }
    }
  }
}

/**
 * Calibrated visual comparison bar for Settings BTC example showing Entry, SL,
 * base Liquidation, and adjusted Liquidation shifting live in real time.
 */
@Composable
fun ComparisonLiquidationTrack(
  direction: com.example.domain.model.TradeDirection,
  entryPrice: Double,
  stopLossPrice: Double,
  baseLiqPrice: Double,
  adjustedLiqPrice: Double,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val lineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
  val slColor = tradingColors.shortAccent
  val baseLiqColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
  val adjLiqColor = tradingColors.longAccent
  val entryColor = MaterialTheme.colorScheme.onSurface
  val holeColor = tradingColors.cardElevated

  val minP = minOf(entryPrice, stopLossPrice, baseLiqPrice, adjustedLiqPrice)
  val maxP = maxOf(entryPrice, stopLossPrice, baseLiqPrice, adjustedLiqPrice)
  val span = (maxP - minP).coerceAtLeast(1e-6)

  fun norm(price: Double): Float {
    val raw = ((price - minP) / span).toFloat().coerceIn(0f, 1f)
    // LONG: Liq (left) -> SL -> Entry (right); SHORT: Entry (left) -> SL -> Liq (right)
    return if (direction == com.example.domain.model.TradeDirection.LONG) raw else 1f - raw
  }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
      val cy = size.height / 2f
      val pad = 8.dp.toPx()
      val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
      val xBase = pad + norm(baseLiqPrice) * usableW
      val xAdj = pad + norm(adjustedLiqPrice) * usableW
      val xSl = pad + norm(stopLossPrice) * usableW
      val xEntry = pad + norm(entryPrice) * usableW

      drawLine(lineColor, Offset(pad, cy), Offset(pad + usableW, cy), 1.5.dp.toPx())
      drawLine(lineColor, Offset(pad, cy - 4.dp.toPx()), Offset(pad, cy + 4.dp.toPx()), 1.2.dp.toPx())
      drawLine(lineColor, Offset(pad + usableW, cy - 4.dp.toPx()), Offset(pad + usableW, cy + 4.dp.toPx()), 1.2.dp.toPx())

      // Risk segment Entry <-> SL
      drawRoundRect(
        color = slColor.copy(alpha = 0.45f),
        topLeft = Offset(minOf(xEntry, xSl), cy - 2.2.dp.toPx()),
        size = Size(abs(xEntry - xSl).coerceAtLeast(2.dp.toPx()), 4.4.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx()),
      )

      // Shift span between Base Liq and Adjusted Liq
      drawRoundRect(
        color = adjLiqColor.copy(alpha = 0.4f),
        topLeft = Offset(minOf(xBase, xAdj), cy - 2.5.dp.toPx()),
        size = Size(abs(xBase - xAdj).coerceAtLeast(2.dp.toPx()), 5.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx()),
      )

      // Base Liq hollow dim marker
      drawCircle(baseLiqColor, 4.dp.toPx(), Offset(xBase, cy), style = Stroke(1.5.dp.toPx()))
      // Adjusted Liq signature emerald ring marker
      drawCircle(adjLiqColor.copy(alpha = 0.25f), 8.dp.toPx(), Offset(xAdj, cy))
      drawCircle(adjLiqColor, 5.5.dp.toPx(), Offset(xAdj, cy))
      drawCircle(holeColor, 2.3.dp.toPx(), Offset(xAdj, cy))
      // SL tick
      drawRoundRect(
        color = slColor,
        topLeft = Offset(xSl - 2.dp.toPx(), cy - 5.dp.toPx()),
        size = Size(4.dp.toPx(), 10.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx()),
      )
      // Entry crisp white dot
      drawCircle(entryColor, 4.dp.toPx(), Offset(xEntry, cy))
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      val leftLabel = if (direction == com.example.domain.model.TradeDirection.LONG) "Liq ajust." else "Entry"
      val rightLabel = if (direction == com.example.domain.model.TradeDirection.LONG) "Entry" else "Liq ajust."
      Text(
        text = leftLabel,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 9.5.sp,
        color = if (direction == com.example.domain.model.TradeDirection.LONG) adjLiqColor else entryColor,
      )
      Text(
        text = "○ Liq base  ·  │ SL",
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 9.5.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = rightLabel,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 9.5.sp,
        color = if (direction == com.example.domain.model.TradeDirection.LONG) entryColor else adjLiqColor,
      )
    }
  }
}
