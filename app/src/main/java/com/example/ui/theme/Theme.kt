package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val ExpressiveShapes =
  Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
  )

@Immutable
data class LiquidGlassPalette(
  val isLight: Boolean,
  val fillTop: Color,
  val fillBottom: Color,
  val specularTop: Color,
  val specularBottom: Color,
  val sheenTint: Color,
  val orbPrimaryAlpha: Float,
  val orbSecondaryAlpha: Float,
  val navFillTop: Color,
  val navFillBottom: Color,
  val navBorderTop: Color,
  val navBorderBottom: Color,
)

val LocalIsLightTheme = staticCompositionLocalOf { false }

val LocalLiquidGlassPalette = staticCompositionLocalOf {
  buildLiquidGlassPalette(
    isLight = false,
    cardElevated = Color(0xFF131513),
    outline = Color(0xFF2B2F2B),
  )
}

fun buildLiquidGlassPalette(
  isLight: Boolean,
  cardElevated: Color,
  outline: Color,
): LiquidGlassPalette =
  if (isLight) {
    LiquidGlassPalette(
      isLight = true,
      fillTop = Color.White.copy(alpha = 0.80f),
      fillBottom = cardElevated.copy(alpha = 0.64f),
      specularTop = Color.White.copy(alpha = 0.92f),
      specularBottom = outline.copy(alpha = 0.28f),
      sheenTint = Color.White.copy(alpha = 0.55f),
      orbPrimaryAlpha = 0.24f,
      orbSecondaryAlpha = 0.16f,
      navFillTop = Color.White.copy(alpha = 0.84f),
      navFillBottom = cardElevated.copy(alpha = 0.72f),
      navBorderTop = Color.White.copy(alpha = 0.96f),
      navBorderBottom = outline.copy(alpha = 0.30f),
    )
  } else {
    LiquidGlassPalette(
      isLight = false,
      fillTop = Color.White.copy(alpha = 0.085f),
      fillBottom = cardElevated.copy(alpha = 0.74f),
      specularTop = Color.White.copy(alpha = 0.24f),
      specularBottom = outline.copy(alpha = 0.22f),
      sheenTint = Color.White.copy(alpha = 0.12f),
      orbPrimaryAlpha = 0.19f,
      orbSecondaryAlpha = 0.11f,
      navFillTop = Color.White.copy(alpha = 0.12f),
      navFillBottom = cardElevated.copy(alpha = 0.84f),
      navBorderTop = Color.White.copy(alpha = 0.30f),
      navBorderBottom = Color.White.copy(alpha = 0.07f),
    )
  }

@Composable
fun BitgetQuickTradeTheme(
  themePreset: TerminalThemePreset,
  content: @Composable () -> Unit,
) {
  val glassPalette =
    remember(
      themePreset.isLight,
      themePreset.tradingColors.cardElevated,
      themePreset.colorScheme.outline,
    ) {
      buildLiquidGlassPalette(
        isLight = themePreset.isLight,
        cardElevated = themePreset.tradingColors.cardElevated,
        outline = themePreset.colorScheme.outline,
      )
    }

  CompositionLocalProvider(
    LocalTradingColors provides themePreset.tradingColors,
    LocalIsLightTheme provides themePreset.isLight,
    LocalLiquidGlassPalette provides glassPalette,
  ) {
    MaterialTheme(
      colorScheme = themePreset.colorScheme,
      typography = QuickTradeTypography,
      shapes = ExpressiveShapes,
      content = content,
    )
  }
}
