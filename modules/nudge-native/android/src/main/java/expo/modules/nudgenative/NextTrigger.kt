package expo.modules.nudgenative

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** Next ring time of an alarm. Mirrors src/features/alarms/nextTrigger.js (which has the unit tests). */
object NextTrigger {
  /** Epoch millis of the next ring after [nowMs], or null when the alarm will never ring again. */
  fun compute(a: Alarm, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Long? {
    if (!a.enabled) return null
    val base = occurrence(a, nowMs, zone)
    val snooze = if (a.snoozedUntil > nowMs) a.snoozedUntil else null
    return when {
      base == null -> snooze
      snooze == null -> base
      else -> minOf(base, snooze)
    }
  }

  /** The next scheduled occurrence ignoring any snooze (skip date still applies). */
  fun occurrence(a: Alarm, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Long? {
    val time = LocalTime.of(a.hour, a.minute)
    fun at(d: LocalDate) = ZonedDateTime.of(d, time, zone).toInstant().toEpochMilli()

    if (a.dates.isNotEmpty()) {
      for (s in a.dates.sorted()) {
        val d = runCatching { LocalDate.parse(s) }.getOrNull() ?: continue
        val t = at(d)
        if (t > nowMs && s != a.skipDate) return t
      }
      return null
    }

    val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
    val anchor = a.anchor.takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val end = a.endDate.takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val start = if (anchor != null && anchor.isAfter(today)) anchor else today
    val interval = a.interval.coerceAtLeast(1)
    // A skipped occurrence needs one more period of look-ahead to find the one after it.
    val reach = horizonDays(a.freq, interval) * (if (a.skipDate != null) 2 else 1)
    for (offset in 0..reach) {
      val d = start.plusDays(offset.toLong())
      if (end != null && d.isAfter(end)) return null
      val t = at(d)
      if (t <= nowMs) continue
      if (d.toString() == a.skipDate) continue
      if (matches(d, a, interval, anchor ?: start)) return t
    }
    return null
  }

  /** How many days ahead a search has to look to be sure it finds the next match. */
  private fun horizonDays(freq: String, interval: Int): Int = when (freq) {
    "daily" -> interval + 1
    "monthly" -> 31 * interval + 62
    "yearly" -> 366 * interval + 7
    else -> 7 * interval + 7
  }

  /** Whether [d] is a ring day. Never before the anchor; the anchor also fixes every-N phases. */
  private fun matches(d: LocalDate, a: Alarm, interval: Int, anchor: LocalDate): Boolean {
    if (d.isBefore(anchor)) return false
    when (a.freq) {
      "daily" -> return ChronoUnit.DAYS.between(anchor, d) % interval == 0L
      "monthly" -> {
        val months = ChronoUnit.MONTHS.between(anchor.withDayOfMonth(1), d.withDayOfMonth(1))
        // A 31st alarm rings on the last day of shorter months.
        return months % interval == 0L && d.dayOfMonth == minOf(anchor.dayOfMonth, d.lengthOfMonth())
      }
      "yearly" -> {
        val years = (d.year - anchor.year).toLong()
        val day = minOf(anchor.dayOfMonth, YearMonth.of(d.year, anchor.monthValue).lengthOfMonth())
        // Feb 29 rings on Feb 28 in non-leap years.
        return years % interval == 0L && d.monthValue == anchor.monthValue && d.dayOfMonth == day
      }
    }
    if (a.days == 0) return true
    if (a.days and (1 shl (d.dayOfWeek.value - 1)) == 0) return false
    fun monday(x: LocalDate) = x.minusDays((x.dayOfWeek.value - 1).toLong())
    return ChronoUnit.WEEKS.between(monday(anchor), monday(d)) % interval == 0L
  }

  fun dateOf(epochMs: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate().toString()
}
