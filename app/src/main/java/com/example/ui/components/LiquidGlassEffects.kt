package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.LocalTradingColors
import kotlin.math.roundToInt

/**
 * Shared spring physics presets modeled after fluid iOS motion curves.
 */
object LiquidSpringSpecs {
  val ElasticPress =
    spring<Float>(
      dampingRatio = 0.62f,
      stiffness = Spring.StiffnessMediumLow,
    )
  val CrispSnap =
    spring<Float>(
      dampingRatio = 0.78f,
      stiffness = Spring.StiffnessMedium,
    )
  val CrispDp =
    spring<Dp>(
      dampingRatio = 0.76f,
      stiffness = Spring.StiffnessMediumLow,
    )
  val FluidExpand =
    spring<IntSize>(
      dampingRatio = 0.80f,
      stiffness = Spring.StiffnessMediumLow,
    )
}

/**
 * Applies a layered frosted Liquid Glass surface with translucent vibrancy fill,
 * soft upper-plane optical sheen, and a deterministic GPU diagonal specular hairline rim
 * (uses real DrawScope bounds rather than infinite gradients for consistent Skia/HWUI rendering).
 */
fun Modifier.liquidGlassSurface(
  shape: Shape = RoundedCornerShape(28.dp),
  cornerRadius: Dp = 28.dp,
  tintColor: Color? = null,
  tintAlpha: Float = 0.0f,
  borderWidth: Dp = 1.dp,
  specularAccent: Color? = null,
  elevated: Boolean = false,
): Modifier = composed {
  val glass = LocalLiquidGlassPalette.current
  val topFill =
    if (tintColor != null && tintAlpha > 0f) {
      tintColor.copy(alpha = (tintAlpha * 1.15f).coerceAtMost(0.42f))
    } else if (elevated) {
      glass.navFillTop
    } else {
      glass.fillTop
    }
  val bottomFill =
    if (tintColor != null && tintAlpha > 0f) {
      tintColor.copy(alpha = (tintAlpha * 0.48f).coerceAtMost(0.24f))
    } else if (elevated) {
      glass.navFillBottom
    } else {
      glass.fillBottom
    }

  val topBorder =
    specularAccent?.copy(alpha = if (glass.isLight) 0.54f else 0.46f)
      ?: if (elevated) glass.navBorderTop else glass.specularTop
  val bottomBorder =
    specularAccent?.copy(alpha = 0.14f)
      ?: if (elevated) glass.navBorderBottom else glass.specularBottom
  val sheen = glass.sheenTint
  val isCircle = shape == CircleShape

  this
    .clip(shape)
    .background(
      brush = Brush.verticalGradient(colors = listOf(topFill, bottomFill)),
      shape = shape,
    )
    .drawBehind {
      drawRect(
        brush =
          Brush.linearGradient(
            colors = listOf(sheen, Color.Transparent),
            start = Offset.Zero,
            end = Offset(size.width * 0.68f, size.height * 0.50f),
          )
      )
    }
    .drawWithContent {
      drawContent()
      val strokePx = borderWidth.toPx()
      val half = strokePx / 2f
      val r = if (isCircle) size.minDimension / 2f else cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
      drawRoundRect(
        brush =
          Brush.linearGradient(
            colors = listOf(topBorder, bottomBorder, topBorder.copy(alpha = topBorder.alpha * 0.42f)),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
          ),
        topLeft = Offset(half, half),
        size = Size((size.width - strokePx).coerceAtLeast(1f), (size.height - strokePx).coerceAtLeast(1f)),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = strokePx),
      )
    }
}

/**
 * High-performance ambient bokeh orb backdrop modeled after iOS spatial depth.
 * Uses naturally feathered radial gradients driven purely by GPU translationX/Y
 * (no full-screen RenderEffect blur passes or per-frame layout invalidations -> silky 120fps).
 */
@Composable
fun LiquidGlassAmbientBackdrop(
  primaryAccent: Color,
  secondaryAccent: Color? = null,
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val glass = LocalLiquidGlassPalette.current
  val tradingColors = LocalTradingColors.current
  val secColor = secondaryAccent ?: tradingColors.longAccent

  val driftTransition = rememberInfiniteTransition(label = "liquid_orbs_drift")
  val driftA by
    driftTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 10400, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "orb_drift_a",
    )
  val driftB by
    driftTransition.animateFloat(
      initialValue = 1f,
      targetValue = 0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 13200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "orb_drift_b",
    )

  val orbPrimaryBrush =
    remember(primaryAccent, glass.orbPrimaryAlpha) {
      Brush.radialGradient(
        colors =
          listOf(
            primaryAccent.copy(alpha = glass.orbPrimaryAlpha),
            primaryAccent.copy(alpha = glass.orbPrimaryAlpha * 0.35f),
            Color.Transparent,
          )
      )
    }
  val orbSecondaryBrush =
    remember(secColor, glass.orbSecondaryAlpha) {
      Brush.radialGradient(
        colors =
          listOf(
            secColor.copy(alpha = glass.orbSecondaryAlpha),
            secColor.copy(alpha = glass.orbSecondaryAlpha * 0.28f),
            Color.Transparent,
          )
      )
    }
  val orbBottomBrush =
    remember(primaryAccent, glass.orbSecondaryAlpha) {
      Brush.radialGradient(
        colors =
          listOf(
            primaryAccent.copy(alpha = glass.orbSecondaryAlpha * 0.85f),
            Color.Transparent,
          )
      )
    }

  Box(modifier = modifier.fillMaxSize()) {
    // Pure GPU translation-only ambient field (zero relayout, zero offscreen blur overhead)
    Box(
      modifier =
        Modifier.align(Alignment.TopStart)
          .size(340.dp)
          .graphicsLayer {
            translationX = (-104.dp.toPx() + driftA * 60.dp.toPx())
            translationY = (-80.dp.toPx() + driftB * 44.dp.toPx())
          }
          .background(brush = orbPrimaryBrush, shape = CircleShape)
    )

    Box(
      modifier =
        Modifier.align(Alignment.CenterEnd)
          .size(320.dp)
          .graphicsLayer {
            translationX = (118.dp.toPx() - driftB * 52.dp.toPx())
            translationY = (-46.dp.toPx() + driftA * 58.dp.toPx())
          }
          .background(brush = orbSecondaryBrush, shape = CircleShape)
    )

    Box(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .size(360.dp)
          .graphicsLayer {
            translationX = (-28.dp.toPx() + driftA * 54.dp.toPx())
            translationY = (112.dp.toPx() - driftB * 28.dp.toPx())
          }
          .background(brush = orbBottomBrush, shape = CircleShape)
    )

    content()
  }
}

/**
 * Elastic spring compression modifier modeled after iOS tactile button/card bounce.
 */
fun Modifier.springPress(
  interactionSource: MutableInteractionSource,
  pressedScale: Float = 0.955f,
): Modifier = composed {
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) pressedScale else 1f,
      animationSpec = LiquidSpringSpecs.ElasticPress,
      label = "spring_press_scale",
    )
  this.graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

/**
 * Subtle GPU-driven breathing pulse halo around a live card, order, or primary CTA.
 */
fun Modifier.pulsingGlowBorder(
  color: Color,
  cornerRadius: Dp = 28.dp,
  isActive: Boolean = true,
  strokeWidth: Dp = 1.4.dp,
  minAlpha: Float = 0.14f,
  maxAlpha: Float = 0.62f,
  durationMs: Int = 1800,
): Modifier = composed {
  if (!isActive) return@composed this
  val transition = rememberInfiniteTransition(label = "pulsing_glow_border")
  val alpha by
    transition.animateFloat(
      initialValue = minAlpha,
      targetValue = maxAlpha,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "glow_border_alpha",
    )
  this.drawWithContent {
    drawContent()
    val sw = strokeWidth.toPx()
    val r = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
    drawRoundRect(
      color = color.copy(alpha = alpha),
      topLeft = Offset(sw / 2f, sw / 2f),
      size = Size((size.width - sw).coerceAtLeast(1f), (size.height - sw).coerceAtLeast(1f)),
      cornerRadius = CornerRadius(r, r),
      style = Stroke(width = sw),
    )
  }
}

/**
 * Gentle breathing scale pulse for critical live indicators or ready-to-execute CTA pills.
 */
fun Modifier.pulsingBreathScale(
  isActive: Boolean = true,
  maxScale: Float = 1.022f,
  durationMs: Int = 1800,
): Modifier = composed {
  if (!isActive) return@composed this
  val transition = rememberInfiniteTransition(label = "breath_scale")
  val scale by
    transition.animateFloat(
      initialValue = 1.0f,
      targetValue = maxScale,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "breath_scale_val",
    )
  this.graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

/**
 * Ultra-subtle liquid specular light sweep gliding smoothly across glass hero cards or CTAs.
 */
fun Modifier.liquidShimmerSweep(
  isActive: Boolean = true,
  shimmerColor: Color = Color.White,
  alpha: Float = 0.14f,
  durationMs: Int = 3600,
): Modifier = composed {
  if (!isActive) return@composed this
  val transition = rememberInfiniteTransition(label = "liquid_shimmer")
  val progress by
    transition.animateFloat(
      initialValue = -0.45f,
      targetValue = 1.45f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = durationMs, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "shimmer_progress",
    )
  this.drawWithContent {
    drawContent()
    val w = size.width
    val h = size.height
    val centerX = w * progress
    val bandW = (w * 0.34f).coerceAtLeast(1f)
    drawRect(
      brush =
        Brush.linearGradient(
          colors = listOf(Color.Transparent, shimmerColor.copy(alpha = alpha), Color.Transparent),
          start = Offset(centerX - bandW, 0f),
          end = Offset(centerX + bandW, h * 0.7f),
        )
    )
  }
}

/**
 * Authentic iOS-style Segmented Control with capsule track, spring-sliding elevated thumb,
 * and subtle haptic tap feedback. Keeps 48dp minimum touch height for Android accessibility.
 */
@Composable
fun <T> IosSegmentedControl(
  items: List<T>,
  selectedIndex: Int,
  onSelect: (Int, T) -> Unit,
  modifier: Modifier = Modifier,
  containerHeight: Dp = 48.dp,
  itemTestTag: ((T) -> String)? = null,
  itemContent: @Composable (item: T, selected: Boolean) -> Unit,
) {
  if (items.isEmpty()) return
  val glass = LocalLiquidGlassPalette.current
  val haptics = LocalHapticFeedback.current
  val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)

  val trackColor = glass.tertiaryFill
  val thumbColor = if (glass.isLight) Color.White else Color(0xFF3A3A3E)

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxWidth()
        .height(containerHeight)
        .clip(CircleShape)
        .background(trackColor, CircleShape)
        .border(0.75.dp, glass.separator.copy(alpha = 0.45f), CircleShape)
        .padding(4.dp),
  ) {
    val segWidth = maxWidth / items.size
    val thumbOffset by
      animateDpAsState(
        targetValue = segWidth * safeIndex,
        animationSpec = LiquidSpringSpecs.CrispDp,
        label = "ios_segmented_thumb_offset",
      )

    // Sliding iOS elevated pill thumb
    Box(
      modifier =
        Modifier.width(segWidth)
          .fillMaxHeight()
          .offset { IntOffset(x = thumbOffset.roundToPx(), y = 0) }
          .shadow(
            elevation = if (glass.isLight) 3.dp else 1.dp,
            shape = CircleShape,
            ambientColor = Color.Black.copy(alpha = 0.14f),
            spotColor = Color.Black.copy(alpha = 0.16f),
          )
          .clip(CircleShape)
          .background(thumbColor, CircleShape)
          .border(
            width = 0.6.dp,
            color = if (glass.isLight) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.16f),
            shape = CircleShape,
          )
    )

    Row(modifier = Modifier.fillMaxSize()) {
      items.forEachIndexed { idx, item ->
        val selected = idx == safeIndex
        val interaction = remember { MutableInteractionSource() }
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.weight(1f)
              .fillMaxHeight()
              .clip(CircleShape)
              .clickable(
                interactionSource = interaction,
                indication = null,
              ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(idx, item)
              }
              .let { mod ->
                val tag = itemTestTag?.invoke(item)
                if (tag != null) mod.testTag(tag) else mod
              },
        ) {
          itemContent(item, selected)
        }
      }
    }
  }
}

/**
 * Authentic iOS pill Toggle Switch (official systemGreen active track, pure white spring thumb)
 * inside a guaranteed 48dp touch target.
 */
@Composable
fun IosToggleSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  activeTrackColor: Color? = null,
) {
  val glass = LocalLiquidGlassPalette.current
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current
  val onColor = activeTrackColor ?: tradingColors.longAccent
  val offColor = if (glass.isLight) Color(0xFFE5E5EA) else Color(0xFF39393D)

  val trackColor by
    animateColorAsState(
      targetValue = if (checked) onColor else offColor,
      animationSpec = tween(durationMillis = 180),
      label = "ios_switch_track",
    )
  val knobOffset by
    animateDpAsState(
      targetValue = if (checked) 20.dp else 0.dp,
      animationSpec = LiquidSpringSpecs.CrispDp,
      label = "ios_switch_knob",
    )
  val interaction = remember { MutableInteractionSource() }

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .width(56.dp)
        .clickable(
          interactionSource = interaction,
          indication = null,
        ) {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onCheckedChange(!checked)
        },
  ) {
    Box(
      modifier =
        Modifier.width(51.dp)
          .height(31.dp)
          .clip(CircleShape)
          .background(trackColor, CircleShape)
          .padding(2.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      Box(
        modifier =
          Modifier.size(27.dp)
            .offset { IntOffset(x = knobOffset.roundToPx(), y = 0) }
            .shadow(
              elevation = 3.dp,
              shape = CircleShape,
              ambientColor = Color.Black.copy(alpha = 0.2f),
              spotColor = Color.Black.copy(alpha = 0.25f),
            )
            .background(Color.White, CircleShape)
      )
    }
  }
}

/**
 * Compact Apple-style pill label helper with consistent optical typography.
 */
@Composable
fun IosCapsuleLabel(
  text: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    color = color,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier,
  )
}
