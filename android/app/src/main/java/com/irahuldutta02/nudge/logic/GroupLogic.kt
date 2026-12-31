package com.irahuldutta02.nudge.logic

import java.time.Instant
import java.time.ZoneId
import com.irahuldutta02.nudge.Alarm
import com.irahuldutta02.nudge.AlarmGroup

const val MAX_GROUP_ALARMS = 48

/** An alarm with the next time it rings (epoch millis), as the list shows it. */
data class AlarmItem(val alarm: Alarm, val next: Long?)

/** A row on the Alarms page: one alarm, or a group with its member alarms. */
sealed interface Entry {
  val key: String

  data class Single(val item: AlarmItem) : Entry {
    override val key get() = "a${item.alarm.id}"
  }

  data class Group(val group: AlarmGroup, val members: List<AlarmItem>) : Entry {
    override val key get() = "g${group.id}"
  }
}

/** When an entry next rings; alarms that are off (no next time) sort after every ringing one. */
val Entry.nextRing: Long
  get() = when (this) {
    is Entry.Single -> item.next ?: Long.MAX_VALUE
    is Entry.Group -> members.minOfOrNull { it.next ?: Long.MAX_VALUE } ?: Long.MAX_VALUE
  }

/**
 * Turns the flat lists into the page rows, soonest next ring first: every ungrouped alarm is its own
 * entry and each group is one entry (ordered by its earliest member). Alarms that are off, and
 * groups with nothing ringing, come last in their original order.
 */
fun buildEntries(alarms: List<AlarmItem>, groups: List<AlarmGroup>): List<Entry> {
  val byId = groups.associate { it.id to mutableListOf<AlarmItem>() }
  val groupById = groups.associateBy { it.id }
  val out = ArrayList<Any>() // Entry.Single or group id (Long)
  val placed = HashSet<Long>()
  for (item in alarms) {
    val gid = item.alarm.groupId
    val members = gid?.let { byId[it] }
    if (gid == null || members == null) {
      out.add(Entry.Single(item))
      continue
    }
    members.add(item)
    if (placed.add(gid)) out.add(gid)
  }
  for (g in groups) if (placed.add(g.id)) out.add(g.id)
  return out.map {
    if (it is Entry.Single) it
    else Entry.Group(groupById.getValue(it as Long), byId.getValue(it).sortedBy { m -> m.next ?: Long.MAX_VALUE })
  }.sortedBy { it.nextRing }
}

/** The headings of the Alarms page. */
enum class Bucket(val title: String) { TODAY("Today"), TOMORROW("Tomorrow"), LATER("Later"), OFF("Off") }

fun bucketOf(nextRing: Long, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Bucket {
  if (nextRing == Long.MAX_VALUE) return Bucket.OFF
  val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
  val day = Instant.ofEpochMilli(nextRing).atZone(zone).toLocalDate()
  return when {
    day <= today -> Bucket.TODAY
    day == today.plusDays(1) -> Bucket.TOMORROW
    else -> Bucket.LATER
  }
}

/** "15 min", "1 h", "1 h 30 min". */
fun formatGap(minutes: Int): String {
  if (minutes < 60) return "$minutes min"
  val h = minutes / 60
  val m = minutes % 60
  return if (m != 0) "$h h $m min" else "$h h"
}

data class GroupSummary(val count: Int, val first: Alarm, val last: Alarm, val gapMinutes: Int?)

/** First and last time of day, and the gap between alarms when it is the same every time. */
fun summarizeGroup(members: List<Alarm>): GroupSummary? {
  if (members.isEmpty()) return null
  val sorted = members.sortedBy { it.minuteOfDay }
  val mins = sorted.map { it.minuteOfDay }
  var gap: Int? = null
  if (mins.size > 1) {
    val g = mins[1] - mins[0]
    val even = g > 0 && mins.withIndex().all { (i, m) -> i == 0 || m - mins[i - 1] == g }
    gap = if (even) g else null
  }
  return GroupSummary(sorted.size, sorted.first(), sorted.last(), gap)
}

/** Returns an error message for the "generate N alarms" form, or null when it is fine. */
fun validateGeneration(count: Int, intervalMinutes: Int): String? = when {
  count < 1 -> "Enter at least 1 alarm."
  count > MAX_GROUP_ALARMS -> "A group can generate at most $MAX_GROUP_ALARMS alarms at once."
  intervalMinutes < 1 -> "The interval must be at least 1 minute."
  (count - 1) * intervalMinutes >= 24 * 60 ->
    "The alarms would span more than a day. Use a shorter interval or fewer alarms."
  else -> null
}

/**
 * [count] alarms starting at [startHour]:[startMinute], one every [intervalMinutes], sharing
 * [template]'s settings. Times past midnight wrap to the next morning.
 */
fun generateGroupAlarms(
  startHour: Int,
  startMinute: Int,
  count: Int,
  intervalMinutes: Int,
  baseLabel: String,
  template: Alarm,
): List<Alarm> {
  validateGeneration(count, intervalMinutes)?.let { throw IllegalArgumentException(it) }
  return List(count) { i ->
    val total = (startHour * 60 + startMinute + i * intervalMinutes) % (24 * 60)
    template.copy(
      id = 0,
      hour = total / 60,
      minute = total % 60,
      label = "$baseLabel ${i + 1}".trim(),
      enabled = true,
    )
  }
}
