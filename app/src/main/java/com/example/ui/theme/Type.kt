package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// SF Pro–inspired geometric sans (bundled locally via Inter) aligned to Apple HIG Dynamic Type scale
val InterFontFamily = FontFamily(Font(R.font.inter, FontWeight.Normal))
val SpaceGroteskFontFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Bold))
val PlusJakartaSansFontFamily = InterFontFamily
val JetBrainsMonoFontFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))

/**
 * Aligned to official Apple Human Interface Guidelines Dynamic Type styles:
 * Large Title 34sp · Title 1 28sp · Title 2 22sp · Title 3 20sp · Headline 17sp ·
 * Body 17/15sp · Subhead 15sp · Footnote 13sp · Caption 1 12sp · Caption 2 11sp.
 * All values use `sp` so Android system font scaling (Dynamic Type equivalent) adapts seamlessly.
 */
val QuickTradeTypography =
  Typography(
    displayLarge =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Light,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-1.3).sp,
      ),
    displayMedium =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp, // iOS Large Title
        lineHeight = 41.sp,
        letterSpacing = (-0.8).sp,
      ),
    displaySmall =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp, // iOS Title 1
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp,
      ),
    headlineMedium =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp, // iOS Title 2
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp,
      ),
    headlineSmall =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp, // iOS Title 3
        lineHeight = 25.sp,
        letterSpacing = (-0.3).sp,
      ),
    titleLarge =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp, // iOS Headline
        lineHeight = 22.sp,
        letterSpacing = (-0.25).sp,
      ),
    titleMedium =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp, // iOS Subhead Emphasized
        lineHeight = 20.sp,
        letterSpacing = (-0.18).sp,
      ),
    bodyLarge =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp, // iOS Callout / comfortable Body
        lineHeight = 21.sp,
        letterSpacing = (-0.15).sp,
      ),
    bodyMedium =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp, // iOS Footnote
        lineHeight = 18.sp,
        letterSpacing = (-0.06).sp,
      ),
    bodySmall =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp, // iOS Caption 1
        lineHeight = 16.sp,
      ),
    labelLarge =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.08).sp,
      ),
    labelMedium =
      TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp, // iOS Caption 1 Emphasized
        lineHeight = 16.sp,
        letterSpacing = (-0.02).sp,
      ),
    labelSmall =
      TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp, // iOS Caption 2 (tabular mono)
        lineHeight = 13.sp,
      ),
  )
