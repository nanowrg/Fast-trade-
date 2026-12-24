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

/**
 * Concentric corner scale aligned to Apple iOS HIG continuous squircle geometry:
 * outer cards 28dp (padding 14-16dp) -> inner controls 12-14dp or CircleShape capsules.
 */
val ExpressiveShapes =
  Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Immutable
data class LiquidGlassPalette(
  val isLight: Boolean,
  // Liquid Glass translucency & specular tokens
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
  // Official Apple HIG semantic layer tokens (adapted cleanly per active theme)
  val separator: Color,
  val tertiaryFill: Color,
  val secondaryFill: Color,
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
      fillTop = Color.White.copy(alpha = 0.86f),
      fillBottom = cardElevated.copy(alpha = 0.76f),
      specularTop = Color.White.copy(alpha = 0.96f),
      specularBottom = outline.copy(alpha = 0.30f),
      sheenTint = Color.White.copy(alpha = 0.50f),
      orbPrimaryAlpha = 0.20f,
      orbSecondaryAlpha = 0.14f,
      navFillTop = Color.White.copy(alpha = 0.88f),
      navFillBottom = cardElevated.copy(alpha = 0.80f),
      navBorderTop = Color.White.copy(alpha = 0.98f),
      navBorderBottom = outline.copy(alpha = 0.28f),
      separator = Color(0x4A3C3C43), // Official iOS Light separator (~29% alpha)
      tertiaryFill = Color(0x1F767680), // Official iOS Light tertiarySystemFill
      secondaryFill = Color(0x29787880), // Official iOS Light secondarySystemFill
    )
  } else {
    LiquidGlassPalette(
      isLight = false,
      fillTop = Color.White.copy(alpha = 0.085f),
      fillBottom = cardElevated.copy(alpha = 0.80f),
      specularTop = Color.White.copy(alpha = 0.24f),
      specularBottom = outline.copy(alpha = 0.26f),
      sheenTint = Color.White.copy(alpha = 0.10f),
      orbPrimaryAlpha = 0.17f,
      orbSecondaryAlpha = 0.11f,
      navFillTop = Color.White.copy(alpha = 0.13f),
      navFillBottom = cardElevated.copy(alpha = 0.86f),
      navBorderTop = Color.White.copy(alpha = 0.30f),
      navBorderBottom = Color.White.copy(alpha = 0.08f),
      separator = Color(0x99545458), // Official iOS Dark separator (~60% alpha)
      tertiaryFill = Color(0x3D767680), // Official iOS Dark tertiarySystemFill
      secondaryFill = Color(0x52787880), // Official iOS Dark secondarySystemFill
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
