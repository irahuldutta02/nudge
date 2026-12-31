package com.irahuldutta02.nudge.logic

import com.irahuldutta02.nudge.Alarm
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** A weekday as the alarm bitmask sees it (Monday = bit 0 ... Sunday = bit 6). */
data class Day(val bit: Int, val short: String, val name: String, val abbr: String)

val DAYS = listOf(
  Day(1, "M", "Monday", "Mon"),
  Day(2, "T", "Tuesday", "Tue"),
  Day(4, "W", "Wednesday", "Wed"),
  Day(8, "T", "Thursday", "Thu"),
  Day(16, "F", "Friday", "Fri"),
  Day(32, "S", "Saturday", "Sat"),
  Day(64, "S", "Sunday", "Sun"),
)

const val WEEKDAYS = 1 or 2 or 4 or 8 or 16
const val WEEKEND = 32 or 64
const val EVERY_DAY = 127

val SNOOZE_OPTIONS = listOf(0, 5, 10, 15, 30)

enum class RepeatMode(val label: String) {
  ONCE("Once"), DAILY("Daily"), WEEK("Weekly"), MONTHLY("Monthly"), YEARLY("Yearly"), DATES("Custom dates"),
}

/** The editor's repeat mode for a saved alarm. */
fun repeatModeOf(a: Alarm): RepeatMode = when {
  a.dates.isNotEmpty() -> RepeatMode.DATES
  a.freq == "daily" -> RepeatMode.DAILY
  a.freq == "monthly" -> RepeatMode.MONTHLY
  a.freq == "yearly" -> RepeatMode.YEARLY
  a.days != 0 -> RepeatMode.WEEK
  else -> RepeatMode.ONCE
}

/** Local yyyy-MM-dd. */
fun dateKey(d: LocalDate): String = "%04d-%02d-%02d".format(d.year, d.monthValue, d.dayOfMonth)

fun parseDateKey(key: String): LocalDate = LocalDate.parse(key)

fun today(): LocalDate = LocalDate.now()

/**
 * The alarm with the fields of [mode] switched on and those of the other modes cleared. `anchor`
 * supplies the start date and, for weekly, the day to start from.
 */
fun withRepeatMode(a: Alarm, mode: RepeatMode, now: LocalDate = today()): Alarm {
  val anchor = a.anchor.ifBlank { dateKey(now) }
  val cleared = a.copy(freq = "", days = 0, dates = emptyList())
  return when (mode) {
    RepeatMode.DAILY -> cleared.copy(freq = "daily", anchor = anchor)
    RepeatMode.MONTHLY -> cleared.copy(freq = "monthly", anchor = anchor)
    RepeatMode.YEARLY -> cleared.copy(freq = "yearly", anchor = anchor)
    RepeatMode.WEEK -> {
      val bit = 1 shl (parseDateKey(anchor).dayOfWeek.value - 1)
      cleared.copy(days = if (a.days != 0) a.days else bit, anchor = anchor)
    }
    RepeatMode.DATES -> cleared.copy(dates = a.dates, interval = 1, endDate = "")
    RepeatMode.ONCE -> cleared.copy(interval = 1, endDate = "")
  }
}

fun is24Hour(ctx: android.content.Context) = android.text.format.DateFormat.is24HourFormat(ctx)

/** "7:05 AM" or "07:05" depending on the device's settings. */
fun formatTime(ctx: android.content.Context, hour: Int, minute: Int): String =
  android.text.format.DateFormat.getTimeFormat(ctx).format(
    Calendar.getInstance().apply { set(2000, 0, 1, hour, minute, 0) }.time,
  )

/** "7:05 AM" / "07:05" without a Context, for tests and previews. */
fun formatTime(hour: Int, minute: Int, use24: Boolean = false): String =
  if (use24) "%02d:%02d".format(hour, minute)
  else "%d:%02d %s".format(if (hour % 12 == 0) 12 else hour % 12, minute, if (hour < 12) "AM" else "PM")

/** Splits "7:05 AM" into the clock and its AM/PM suffix, so the suffix can be drawn smaller. */
fun splitTime(text: String): Pair<String, String> {
  val m = Regex("^(.*?)\\s*([AaPp]\\.?\\s?[Mm]\\.?)$").find(text) ?: return text to ""
  return m.groupValues[1] to m.groupValues[2].replace(".", "").uppercase()
}

fun ordinal(n: Int): String {
  val v = n % 100
  if (v in 11..13) return "${n}th"
  return n.toString() + when (n % 10) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" }
}

private fun shortDate(d: LocalDate, withYear: Boolean, locale: Locale = Locale.getDefault()): String {
  val month = d.month.getDisplayName(TextStyle.SHORT, locale)
  return if (withYear) "$month ${d.dayOfMonth}, ${d.year}" else "$month ${d.dayOfMonth}"
}

private fun dayList(d: Int) = DAYS.filter { d and it.bit != 0 }.joinToString(", ") { it.abbr }

private fun weeklySummary(d: Int) = when (d) {
  EVERY_DAY -> "Every day"
  WEEKDAYS -> "Weekdays"
  WEEKEND -> "Weekends"
  else -> dayList(d)
}

/** "Weekdays", "Mon, Wed", "Every day", "Every 2 weeks: Mon", "Monthly on the 5th", "3 dates", "Once". */
fun repeatSummary(a: Alarm): String {
  val n = a.interval
  val mode = repeatModeOf(a)
  val until = if (a.endDate.isNotEmpty()) " until ${shortDate(parseDateKey(a.endDate), true)}" else ""
  return when {
    mode == RepeatMode.DAILY -> (if (n == 1) "Every day" else "Every $n days") + until
    mode == RepeatMode.MONTHLY ->
      (if (n == 1) "Monthly" else "Every $n months") + " on the ${ordinal(parseDateKey(a.anchor).dayOfMonth)}" + until
    mode == RepeatMode.YEARLY ->
      (if (n == 1) "Yearly" else "Every $n years") + " on ${shortDate(parseDateKey(a.anchor), false)}" + until
    mode == RepeatMode.WEEK && n > 1 -> "Every $n weeks: ${dayList(a.days)}$until"
    mode == RepeatMode.WEEK && until.isNotEmpty() -> weeklySummary(a.days) + until
    a.dates.isNotEmpty() ->
      if (a.dates.size == 1) shortDate(parseDateKey(a.dates[0]), false) else "${a.dates.size} dates"
    else -> if (a.days == 0) "Once" else weeklySummary(a.days)
  }
}

/** "in 2 h 5 min", "in 12 min", "in 3 days". */
fun formatCountdown(nextMs: Long, nowMs: Long = System.currentTimeMillis()): String {
  val mins = maxOf(0L, Math.round((nextMs - nowMs) / 60000.0))
  if (mins < 1) return "in under a minute"
  if (mins < 60) return "in $mins min"
  val hours = mins / 60
  if (hours < 24) {
    val rest = mins % 60
    return if (rest != 0L) "in $hours h $rest min" else "in $hours h"
  }
  val days = hours / 24
  return "in $days ${if (days == 1L) "day" else "days"}"
}

/** "Today 7:00 AM", "Tomorrow 7:00 AM", "Mon, Mar 9 7:00 AM". */
fun formatNext(ctx: android.content.Context, nextMs: Long, nowMs: Long = System.currentTimeMillis()): String {
  val zone = ZoneId.systemDefault()
  val next = Date(nextMs).toInstant().atZone(zone)
  val todayDate = Date(nowMs).toInstant().atZone(zone).toLocalDate()
  val time = formatTime(ctx, next.hour, next.minute)
  return when (next.toLocalDate()) {
    todayDate -> "Today $time"
    todayDate.plusDays(1) -> "Tomorrow $time"
    else -> {
      val weekday = next.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
      val month = next.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
      "$weekday, $month ${next.dayOfMonth} $time"
    }
  }
}

/** Minutes since midnight. */
val Alarm.minuteOfDay: Int get() = hour * 60 + minute

/** "Tue, Jan 5": the day of a ring, for places that already show the time. */
fun formatDay(ms: Long): String {
  val d = Date(ms).toInstant().atZone(ZoneId.systemDefault())
  val locale = Locale.getDefault()
  return "${d.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)}, ${d.month.getDisplayName(TextStyle.SHORT, locale)} ${d.dayOfMonth}"
}
