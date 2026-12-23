package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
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
  val FluidExpand =
    spring<androidx.compose.ui.unit.IntSize>(
      dampingRatio = 0.80f,
      stiffness = Spring.StiffnessMediumLow,
    )
}

/**
 * Applies a layered frosted Liquid Glass surface with translucent vibrancy fill,
 * subtle optical sheen across the upper glass plane, and a diagonal specular hairline rim.
 */
fun Modifier.liquidGlassSurface(
  shape: Shape = RoundedCornerShape(28.dp),
  tintColor: Color? = null,
  tintAlpha: Float = 0.0f,
  borderWidth: Dp = 1.dp,
  specularAccent: Color? = null,
  elevated: Boolean = false,
): Modifier = composed {
  val glass = LocalLiquidGlassPalette.current
  val topFill =
    if (tintColor != null && tintAlpha > 0f) tintColor.copy(alpha = (tintAlpha * 1.15f).coerceAtMost(0.42f))
    else if (elevated) glass.navFillTop
    else glass.fillTop
  val bottomFill =
    if (tintColor != null && tintAlpha > 0f) tintColor.copy(alpha = (tintAlpha * 0.48f).coerceAtMost(0.24f))
    else if (elevated) glass.navFillBottom
    else glass.fillBottom

  val topBorder = specularAccent?.copy(alpha = if (glass.isLight) 0.56f else 0.48f) ?: if (elevated) glass.navBorderTop else glass.specularTop
  val bottomBorder = specularAccent?.copy(alpha = 0.14f) ?: if (elevated) glass.navBorderBottom else glass.specularBottom
  val sheen = glass.sheenTint

  this
    .clip(shape)
    .background(
      brush =
        Brush.verticalGradient(
          colors = listOf(topFill, bottomFill),
        ),
      shape = shape,
    )
    .drawBehind {
      // Soft diagonal liquid refraction glint along the top-left curve
      drawRect(
        brush =
          Brush.linearGradient(
            colors = listOf(sheen, Color.Transparent),
            start = Offset(0f, 0f),
            end = Offset(size.width * 0.65f, size.height * 0.52f),
          )
      )
    }
    .border(
      width = borderWidth,
      brush =
        Brush.linearGradient(
          colors = listOf(topBorder, bottomBorder, topBorder.copy(alpha = topBorder.alpha * 0.35f)),
          start = Offset.Zero,
          end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        ),
      shape = shape,
    )
}

/**
 * Ambient blurred liquid color orbs drifting softly behind frosted glass cards so
 * translucency and vibrancy feel genuinely alive on both light and dark themes.
 * Uses hardware RenderEffect blur on Android 12+ (API 31+) with smooth radial-gradient fallback.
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
          animation = tween(durationMillis = 9200, easing = FastOutSlowInEasing),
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
          animation = tween(durationMillis = 11800, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "orb_drift_b",
    )

  val orbBlurModifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(62.dp) else Modifier

  Box(modifier = modifier.fillMaxSize()) {
    // Hardware-accelerated ambient orb field (non-interactive, drawn once behind everything)
    Box(modifier = Modifier.fillMaxSize().then(orbBlurModifier)) {
      Box(
        modifier =
          Modifier.align(Alignment.TopStart)
            .offset {
              IntOffset(
                x = (-72.dp.toPx() + driftA * 56.dp.toPx()).roundToInt(),
                y = (-48.dp.toPx() + driftB * 38.dp.toPx()).roundToInt(),
              )
            }
            .size(290.dp)
            .background(
              brush =
                Brush.radialGradient(
                  colors =
                    listOf(
                      primaryAccent.copy(alpha = glass.orbPrimaryAlpha),
                      Color.Transparent,
                    )
                ),
              shape = CircleShape,
            )
      )

      Box(
        modifier =
          Modifier.align(Alignment.CenterEnd)
            .offset {
              IntOffset(
                x = (88.dp.toPx() - driftB * 48.dp.toPx()).roundToInt(),
                y = (-40.dp.toPx() + driftA * 54.dp.toPx()).roundToInt(),
              )
            }
            .size(260.dp)
            .background(
              brush =
                Brush.radialGradient(
                  colors =
                    listOf(
                      secColor.copy(alpha = glass.orbSecondaryAlpha),
                      Color.Transparent,
                    )
                ),
              shape = CircleShape,
            )
      )

      Box(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .offset {
              IntOffset(
                x = (-24.dp.toPx() + driftA * 48.dp.toPx()).roundToInt(),
                y = (76.dp.toPx() - driftB * 24.dp.toPx()).roundToInt(),
              )
            }
            .size(310.dp)
            .background(
              brush =
                Brush.radialGradient(
                  colors =
                    listOf(
                      primaryAccent.copy(alpha = glass.orbSecondaryAlpha * 0.9f),
                      Color.Transparent,
                    )
                ),
              shape = CircleShape,
            )
      )
    }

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
  minAlpha: Float = 0.16f,
  maxAlpha: Float = 0.68f,
  durationMs: Int = 1650,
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
    val r = cornerRadius.toPx()
    drawRoundRect(
      color = color.copy(alpha = alpha),
      topLeft = Offset(strokeWidth.toPx() / 2f, strokeWidth.toPx() / 2f),
      size = Size(size.width - strokeWidth.toPx(), size.height - strokeWidth.toPx()),
      cornerRadius = CornerRadius(r, r),
      style = Stroke(width = strokeWidth.toPx()),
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
 * Ultra-subtle liquid specular light sweep gliding slowly across glass hero cards or CTAs.
 */
fun Modifier.liquidShimmerSweep(
  isActive: Boolean = true,
  shimmerColor: Color = Color.White,
  alpha: Float = 0.14f,
  durationMs: Int = 3400,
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
