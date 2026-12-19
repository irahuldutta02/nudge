package expo.modules.nudgenative

import android.content.Context

/** Reads the Android system (Material You) tonal palette. minSdk is 35, so these always exist. */
object SystemPalette {
  private val families = listOf("accent1", "accent2", "accent3", "neutral1", "neutral2")
  private val tones = listOf(0, 10, 50, 100, 200, 300, 400, 500, 600, 700, 800, 900, 1000)

  fun read(context: Context): Map<String, String> {
    val out = LinkedHashMap<String, String>()
    for (family in families) for (tone in tones) {
      val id = context.resources.getIdentifier("system_${family}_$tone", "color", "android")
      if (id != 0) {
        val rgb = 0xFFFFFF and context.resources.getColor(id, context.theme)
        out["${family}_$tone"] = String.format("#%06X", rgb)
      }
    }
    return out
  }
}
