package com.irahuldutta02.nudge.ui

import android.content.ContextWrapper
import android.app.Activity
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.irahuldutta02.nudge.logic.Palette

/** Colors M3 has no role for. */
data class ExtraColors(val success: Color)

val LocalExtraColors = staticCompositionLocalOf { ExtraColors(Color(0xFF1B6E36)) }

private fun c(hex: String) = Color(android.graphics.Color.parseColor(hex))

fun Palette.toColorScheme(): ColorScheme {
  val base = if (dark) darkColorScheme() else lightColorScheme()
  // Light pages are softly tinted with brighter cards on top, as in Android's Settings; dark pages are the reverse.
  val page = c(if (dark) background else surfaceContainer)
  val card = c(if (dark) surfaceContainer else background)
  return base.copy(
    primary = c(primary),
    onPrimary = c(onPrimary),
    primaryContainer = c(primaryContainer),
    onPrimaryContainer = c(onPrimaryContainer),
    secondary = c(onSecondaryContainer),
    onSecondary = c(secondaryContainer),
    secondaryContainer = c(secondaryContainer),
    onSecondaryContainer = c(onSecondaryContainer),
    background = page,
    onBackground = c(text),
    surface = page,
    onSurface = c(text),
    surfaceVariant = c(surfaceContainerHigh),
    onSurfaceVariant = c(textSecondary),
    surfaceContainerLowest = page,
    surfaceContainerLow = page,
    surfaceContainer = card,
    surfaceBright = card,
    surfaceDim = page,
    surfaceTint = c(primary),
    surfaceContainerHigh = c(surfaceContainerHigh),
    surfaceContainerHighest = c(surfaceContainerHigh),
    outline = c(outline),
    outlineVariant = c(outlineVariant),
    // The palettes have no third accent. Left out, pickers and snackbars fall back to Material's default pink and purple.
    tertiary = c(primary),
    onTertiary = c(onPrimary),
    tertiaryContainer = c(primaryContainer),
    onTertiaryContainer = c(onPrimaryContainer),
    inverseSurface = c(text),
    inverseOnSurface = c(background),
    inversePrimary = c(primaryContainer),
    error = c(error),
    onError = if (dark) Color(0xFF601410) else Color.White,
  )
}

@Composable
fun NudgeTheme(palette: Palette, content: @Composable () -> Unit) {
  // The app can be light on a dark phone or the reverse, so the status and navigation icons follow the app.
  val view = LocalView.current
  SideEffect {
    val window = generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()?.window ?: return@SideEffect
    WindowCompat.getInsetsController(window, view).apply {
      isAppearanceLightStatusBars = !palette.dark
      isAppearanceLightNavigationBars = !palette.dark
    }
  }
  CompositionLocalProvider(LocalExtraColors provides ExtraColors(c(palette.success))) {
    MaterialTheme(colorScheme = palette.toColorScheme(), typography = roomyTypography(), content = content)
  }
}


/**
 * Material's type scale, but each line is as tall as the font itself says (with its own padding) instead of Material's
 * fixed line height. Fixed heights clip the top of wrapped lines on phone fonts that have tall glyphs.
 */
private fun roomyTypography(): Typography {
  @Suppress("DEPRECATION")
  fun TextStyle.roomy() = copy(
    lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified,
    lineHeightStyle = null,
    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = true),
  )
  fun TextStyle.medium() = copy(fontWeight = FontWeight.Medium)
  val d = Typography()
  return d.copy(
    displayLarge = d.displayLarge.roomy(), displayMedium = d.displayMedium.roomy(), displaySmall = d.displaySmall.roomy(),
    headlineLarge = d.headlineLarge.roomy().medium(), headlineMedium = d.headlineMedium.roomy().medium(), headlineSmall = d.headlineSmall.roomy().medium(),
    titleLarge = d.titleLarge.roomy().medium(), titleMedium = d.titleMedium.roomy(), titleSmall = d.titleSmall.roomy(),
    bodyLarge = d.bodyLarge.roomy(), bodyMedium = d.bodyMedium.roomy(), bodySmall = d.bodySmall.roomy(),
    labelLarge = d.labelLarge.roomy(), labelMedium = d.labelMedium.roomy(), labelSmall = d.labelSmall.roomy(),
  )
}
