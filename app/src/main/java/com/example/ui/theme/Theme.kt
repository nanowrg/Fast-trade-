package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

val ExpressiveShapes =
  Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun BitgetQuickTradeTheme(
  themePreset: TerminalThemePreset,
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(LocalTradingColors provides themePreset.tradingColors) {
    MaterialTheme(
      colorScheme = themePreset.colorScheme,
      typography = QuickTradeTypography,
      shapes = ExpressiveShapes,
      content = content,
    )
  }
}
