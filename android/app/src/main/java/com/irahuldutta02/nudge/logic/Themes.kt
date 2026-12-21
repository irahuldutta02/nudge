package com.irahuldutta02.nudge.logic

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** The colors of one theme in one scheme, as "#RRGGBB" strings. Role names follow Material 3. */
data class Palette(
  val dark: Boolean,
  val background: String,
  val surfaceContainer: String,
  val surfaceContainerHigh: String,
  val primary: String,
  val onPrimary: String,
  val primaryContainer: String,
  val onPrimaryContainer: String,
  val secondaryContainer: String,
  val onSecondaryContainer: String,
  val text: String,
  val textSecondary: String,
  val outline: String,
  val outlineVariant: String,
  val error: String,
  val success: String,
)

data class Palettes(val dark: Palette, val light: Palette)

/** HSL (degrees, percent, percent) to "#RRGGBB". */
fun hsl(h: Int, s: Int, l: Int): String {
  val sat = s / 100.0
  val light = l / 100.0
  fun k(n: Int) = (n + h / 30.0) % 12
  val a = sat * min(light, 1 - light)
  fun f(n: Int) = light - a * max(-1.0, min(k(n) - 3, min(9 - k(n), 1.0)))
  fun hex(x: Double) = "%02X".format((x * 255).roundToInt())
  return "#${hex(f(0))}${hex(f(8))}${hex(f(4))}"
}

/** Light and dark palettes built around one hue. */
fun palettesFromHue(h: Int) = Palettes(
  dark = Palette(
    dark = true,
    background = hsl(h, 22, 8),
    surfaceContainer = hsl(h, 20, 13),
    surfaceContainerHigh = hsl(h, 18, 18),
    primary = hsl(h, 85, 74),
    onPrimary = hsl(h, 70, 12),
    primaryContainer = hsl(h, 55, 27),
    onPrimaryContainer = hsl(h, 90, 88),
    secondaryContainer = hsl(h, 28, 26),
    onSecondaryContainer = hsl(h, 45, 90),
    text = hsl(h, 14, 91),
    textSecondary = hsl(h, 10, 76),
    outline = hsl(h, 8, 58),
    outlineVariant = hsl(h, 12, 28),
    error = "#F2B8B5",
    success = "#7DDC9A",
  ),
  light = Palette(
    dark = false,
    background = hsl(h, 40, 98),
    surfaceContainer = hsl(h, 30, 94),
    surfaceContainerHigh = hsl(h, 28, 90),
    primary = hsl(h, 70, 33),
    onPrimary = "#FFFFFF",
    primaryContainer = hsl(h, 90, 89),
    onPrimaryContainer = hsl(h, 80, 11),
    secondaryContainer = hsl(h, 45, 88),
    onSecondaryContainer = hsl(h, 55, 14),
    text = hsl(h, 20, 11),
    textSecondary = hsl(h, 10, 33),
    outline = hsl(h, 8, 46),
    outlineVariant = hsl(h, 20, 80),
    error = "#B3261C",
    success = "#1B6E36",
  ),
)

/** The app icon's colors, used for the Amber theme and when the system palette cannot be read. */
val BRAND_PALETTES = Palettes(
  dark = Palette(
    true, "#10131F", "#1C2030", "#262B3D", "#FFB627", "#3F2A00", "#5B3E00", "#FFDEA8",
    "#3A4268", "#DCE1FF", "#E3E1EC", "#C6C5D0", "#90909A", "#45464F", "#F2B8B5", "#7DDC9A",
  ),
  light = Palette(
    false, "#FBF8FF", "#EFEDF6", "#E9E7F0", "#8A5100", "#FFFFFF", "#FFDCBA", "#2C1700",
    "#DCE1FF", "#151B44", "#1B1B21", "#46464F", "#777680", "#C7C5D0", "#B3261C", "#1B6E36",
  ),
)

/** Material 3 tone mapping of the Android system tonal palette (keys like "accent1_600"). */
fun palettesFromSystem(p: Map<String, String>): Palettes {
  fun g(k: String): String = p[k] ?: BRAND_PALETTES.dark.primary
  return Palettes(
    dark = Palette(
      true, g("neutral1_900"), g("neutral1_800"), g("neutral1_700"), g("accent1_200"), g("accent1_800"),
      g("accent1_700"), g("accent1_100"), g("accent2_700"), g("accent2_100"), g("neutral1_100"),
      g("neutral2_200"), g("neutral2_400"), g("neutral2_700"), "#F2B8B5", "#7DDC9A",
    ),
    light = Palette(
      false, g("neutral1_10"), g("neutral1_50"), g("neutral1_100"), g("accent1_600"), g("accent1_0"),
      g("accent1_100"), g("accent1_900"), g("accent2_100"), g("accent2_900"), g("neutral1_900"),
      g("neutral2_700"), g("neutral2_500"), g("neutral2_200"), "#B3261C", "#1B6E36",
    ),
  )
}

data class ThemeOption(val id: String, val name: String, val hue: Int? = null, val swatch: String)

/** The themes on offer. "system" is filled in from the wallpaper colors (Material You). */
val THEMES = listOf(
  ThemeOption("system", "Material You", null, "#8AB4F8"),
  ThemeOption("amber", "Amber", null, "#FFB627"),
  ThemeOption("ocean", "Ocean", 205, hsl(205, 85, 62)),
  ThemeOption("forest", "Forest", 145, hsl(145, 55, 50)),
  ThemeOption("rose", "Rose", 340, hsl(340, 80, 64)),
  ThemeOption("violet", "Violet", 268, hsl(268, 75, 68)),
  ThemeOption("sunset", "Sunset", 14, hsl(14, 85, 60)),
)

/** Appearance modes, stored as numbers. */
enum class Mode(val id: Int, val label: String) {
  SYSTEM(0, "System"), LIGHT(1, "Light"), DARK(2, "Dark");

  companion object {
    fun of(id: Int) = entries.firstOrNull { it.id == id } ?: SYSTEM
  }
}

fun palettesFor(id: String, system: Palettes): Palettes {
  if (id == "system") return system
  if (id == "amber") return BRAND_PALETTES
  val hue = THEMES.firstOrNull { it.id == id }?.hue
  return if (hue != null) palettesFromHue(hue) else system
}

fun pickScheme(p: Palettes, mode: Mode, systemDark: Boolean): Palette {
  val light = mode == Mode.LIGHT || (mode != Mode.DARK && !systemDark)
  return if (light) p.light else p.dark
}

/** "#RRGGBB" as an opaque ARGB int, the way Android stores colors. */
fun hexToArgb(hex: String): Int = (0xFF000000L or hex.removePrefix("#").toLong(16)).toInt()

/** The colors the ring screen reads (it is plain Android views), keyed by their settings name. */
fun ringColors(p: Palette): Map<String, Int> = mapOf(
  "ring_bg" to hexToArgb(p.background),
  "ring_fg" to hexToArgb(p.text),
  "ring_muted" to hexToArgb(p.textSecondary),
  "ring_accent" to hexToArgb(p.primary),
  "ring_on_accent" to hexToArgb(p.onPrimary),
  "ring_secondary" to hexToArgb(p.secondaryContainer),
  "ring_on_secondary" to hexToArgb(p.onSecondaryContainer),
)
