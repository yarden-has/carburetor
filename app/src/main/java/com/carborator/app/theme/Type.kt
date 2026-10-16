package com.carburetor.app.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp

private val DefaultTypography = Typography()

// Set of Material typography styles configured with TextDirection.Content
// so RTL languages (e.g. Hebrew, Arabic) and mixed BiDi runs resolve their
// paragraph direction and start-alignment from content even in LTR UI locales.
val Typography =
  Typography(
    displayLarge = DefaultTypography.displayLarge.copy(textDirection = TextDirection.Content),
    displayMedium = DefaultTypography.displayMedium.copy(textDirection = TextDirection.Content),
    displaySmall = DefaultTypography.displaySmall.copy(textDirection = TextDirection.Content),
    headlineLarge = DefaultTypography.headlineLarge.copy(textDirection = TextDirection.Content),
    headlineMedium = DefaultTypography.headlineMedium.copy(textDirection = TextDirection.Content),
    headlineSmall = DefaultTypography.headlineSmall.copy(textDirection = TextDirection.Content),
    titleLarge = DefaultTypography.titleLarge.copy(textDirection = TextDirection.Content),
    titleMedium = DefaultTypography.titleMedium.copy(textDirection = TextDirection.Content),
    titleSmall = DefaultTypography.titleSmall.copy(textDirection = TextDirection.Content),
    bodyLarge =
      TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp,
        textDirection = TextDirection.Content,
      ),
    bodyMedium = DefaultTypography.bodyMedium.copy(textDirection = TextDirection.Content),
    bodySmall = DefaultTypography.bodySmall.copy(textDirection = TextDirection.Content),
    labelLarge = DefaultTypography.labelLarge.copy(textDirection = TextDirection.Content),
    labelMedium = DefaultTypography.labelMedium.copy(textDirection = TextDirection.Content),
    labelSmall = DefaultTypography.labelSmall.copy(textDirection = TextDirection.Content),
  )

