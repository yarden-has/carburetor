package com.carburetor.app.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

import androidx.compose.ui.graphics.Color

private val DarkColorScheme =
  darkColorScheme(
    primary = BrandAmber,
    onPrimary = BrandCharcoalDark,
    primaryContainer = BrandCharcoalSurface,
    onPrimaryContainer = BrandAmberLight,
    secondary = BrandOrange,
    onSecondary = EngineWhite,
    tertiary = BrandAmberLight,
    background = BrandCharcoalDark,
    surface = BrandCharcoal,
    onBackground = EngineWhite,
    onSurface = EngineWhite,
    surfaceVariant = BrandCharcoalSurface,
    onSurfaceVariant = EngineSlateLight,
    outline = EngineSlateDark,
    outlineVariant = BrandCharcoalSurface,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = BrandAmber,
    onPrimary = BrandCharcoalDark,
    primaryContainer = BrandAmberLight.copy(alpha = 0.35f),
    onPrimaryContainer = BrandCharcoalDark,
    secondary = BrandOrange,
    onSecondary = EngineWhite,
    tertiary = BrandAmberLight,
    background = Color(0xFFFAFAFA),
    surface = Color(0xFFFFFFFF),
    onBackground = BrandCharcoalDark,
    onSurface = BrandCharcoalDark,
    surfaceVariant = Color(0xFFF4F4F5),
    onSurfaceVariant = Color(0xFF52525B),
    outline = Color(0xFF71717A),
    outlineVariant = Color(0xFFE4E4E7),
  )

@Composable
fun CarburetorTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color disabled by default to preserve curated brand identity
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
