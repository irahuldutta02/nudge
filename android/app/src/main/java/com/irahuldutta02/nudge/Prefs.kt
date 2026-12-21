package com.irahuldutta02.nudge

import android.content.Context

/** Small settings and flags, in the same file the ring screen and receivers read. */
object Prefs {
  private fun p(ctx: Context) = ctx.getSharedPreferences("nudge_prefs", Context.MODE_PRIVATE)

  fun getInt(ctx: Context, key: String, default: Int) = p(ctx).getInt(key, default)
  fun setInt(ctx: Context, key: String, value: Int) = p(ctx).edit().putInt(key, value).apply()
  fun getFlag(ctx: Context, key: String) = p(ctx).getBoolean(key, false)
  fun setFlag(ctx: Context, key: String, value: Boolean) = p(ctx).edit().putBoolean(key, value).apply()

  fun takeUpdateError(ctx: Context): String? {
    val msg = p(ctx).getString("update_error", null)
    p(ctx).edit().remove("update_error").apply()
    return msg
  }
}
