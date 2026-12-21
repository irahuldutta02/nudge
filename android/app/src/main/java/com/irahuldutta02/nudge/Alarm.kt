package com.irahuldutta02.nudge

import org.json.JSONArray
import org.json.JSONObject

private fun JSONObject.strOrNull(key: String): String? =
  if (!has(key) || isNull(key)) null else getString(key).takeIf { it.isNotEmpty() }

private fun JSONObject.longOrNull(key: String): Long? =
  if (!has(key) || isNull(key)) null else getLong(key)

/**
 * One alarm. `days` is a bitmask (Mon = bit 0 ... Sun = bit 6). With no days and no dates the alarm
 * is one-time. `dates` are explicit calendar dates (yyyy-MM-dd) and take priority over `days`.
 *
 * `freq` ("daily", "monthly", "yearly"; empty = weekly `days` or one-time) repeats every `interval`
 * `ignoreDnd` rings even in Do Not Disturb (otherwise only a quiet notification is posted). `volume`
 * is 0 to follow the device alarm volume, or 100 to ring at full volume regardless of it (older alarms may hold 1 to 99).
 * `dismissAction` is how the ring is stopped: a button, a swipe, a math problem or a typed sentence.
 *
 * `freq` ("daily", "monthly", "yearly"; empty = weekly `days` or one-time) repeats every `interval`
 * units starting at `anchor` (yyyy-MM-dd), and `endDate` (empty = never) is the last day it rings.
 */
data class Alarm(
  val id: Long = 0,
  val groupId: Long? = null,
  val label: String = "",
  val hour: Int = 7,
  val minute: Int = 0,
  val days: Int = 0,
  val dates: List<String> = emptyList(),
  val freq: String = "",
  val interval: Int = 1,
  val anchor: String = "",
  val endDate: String = "",
  val enabled: Boolean = true,
  val ringStyle: Int = RING_FULL,
  val soundUri: String? = null,
  val vibrate: Boolean = true,
  val ignoreDnd: Boolean = false,
  val volume: Int = 0,
  val dismissAction: Int = DISMISS_BUTTON,
  val snoozeMinutes: Int = 10,
  val skipDate: String? = null,
  val snoozedUntil: Long = 0,
  val createdAt: Long = System.currentTimeMillis(),
) {
  val isRepeating: Boolean get() = days != 0 || dates.isNotEmpty() || freq.isNotEmpty()

  fun toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("groupId", groupId ?: JSONObject.NULL)
    put("label", label)
    put("hour", hour)
    put("minute", minute)
    put("days", days)
    put("dates", JSONArray(dates))
    put("freq", freq)
    put("interval", interval)
    put("anchor", anchor)
    put("endDate", endDate)
    put("enabled", enabled)
    put("ringStyle", ringStyle)
    put("soundUri", soundUri ?: JSONObject.NULL)
    put("vibrate", vibrate)
    put("ignoreDnd", ignoreDnd)
    put("volume", volume)
    put("dismissAction", dismissAction)
    put("snoozeMinutes", snoozeMinutes)
    put("skipDate", skipDate ?: JSONObject.NULL)
    put("snoozedUntil", snoozedUntil)
    put("createdAt", createdAt)
  }

  companion object {
    const val RING_FULL = 0
    const val RING_NOTIFICATION = 1
    const val RING_SILENT = 2
    const val DISMISS_BUTTON = 0
    const val DISMISS_SWIPE = 1
    const val DISMISS_MATH = 2
    const val DISMISS_TYPING = 3
    val FREQS = setOf("daily", "monthly", "yearly")

    /** Tolerant of missing fields so older backups keep importing. */
    fun fromJson(o: JSONObject): Alarm {
      val dates = o.optJSONArray("dates")
      return Alarm(
        id = o.optLong("id", 0),
        groupId = o.longOrNull("groupId"),
        label = o.optString("label", ""),
        hour = o.optInt("hour", 7).coerceIn(0, 23),
        minute = o.optInt("minute", 0).coerceIn(0, 59),
        days = o.optInt("days", 0) and 0x7F,
        dates = if (dates == null) emptyList() else (0 until dates.length()).map { dates.getString(it) },
        freq = o.optString("freq", "").takeIf { it in FREQS } ?: "",
        interval = o.optInt("interval", 1).coerceIn(1, 99),
        anchor = o.optString("anchor", ""),
        endDate = o.optString("endDate", ""),
        enabled = o.optBoolean("enabled", true),
        ringStyle = o.optInt("ringStyle", RING_FULL).coerceIn(RING_FULL, RING_SILENT),
        soundUri = o.strOrNull("soundUri"),
        vibrate = o.optBoolean("vibrate", true),
        ignoreDnd = o.optBoolean("ignoreDnd", true),
        volume = o.optInt("volume", 0).coerceIn(0, 100),
        dismissAction = o.optInt("dismissAction", DISMISS_BUTTON).coerceIn(DISMISS_BUTTON, DISMISS_TYPING),
        snoozeMinutes = o.optInt("snoozeMinutes", 10).coerceIn(0, 120),
        skipDate = o.strOrNull("skipDate"),
        snoozedUntil = o.optLong("snoozedUntil", 0),
        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
      )
    }
  }
}

data class AlarmGroup(
  val id: Long = 0,
  val name: String = "",
  val enabled: Boolean = true,
  val createdAt: Long = System.currentTimeMillis(),
) {
  fun toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("name", name)
    put("enabled", enabled)
    put("createdAt", createdAt)
  }

  companion object {
    fun fromJson(o: JSONObject) = AlarmGroup(
      id = o.optLong("id", 0),
      name = o.optString("name", "Group"),
      enabled = o.optBoolean("enabled", true),
      createdAt = o.optLong("createdAt", System.currentTimeMillis()),
    )
  }
}
