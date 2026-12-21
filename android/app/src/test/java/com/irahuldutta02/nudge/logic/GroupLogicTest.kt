package com.irahuldutta02.nudge.logic

import com.irahuldutta02.nudge.Alarm
import com.irahuldutta02.nudge.AlarmGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class GroupLogicTest {
  @Test fun validateRejectsBadInput() {
    assertNotNull(validateGeneration(0, 5))
    assertNotNull(validateGeneration(MAX_GROUP_ALARMS + 1, 1))
    assertNotNull(validateGeneration(3, 0))
    assertNotNull(validateGeneration(10, 200))
    assertNull(validateGeneration(4, 10))
  }

  @Test fun generateSpacesAlarmsAndWrapsPastMidnight() {
    val list = generateGroupAlarms(23, 50, 3, 10, "Wake", Alarm())
    assertEquals(listOf(23 to 50, 0 to 0, 0 to 10), list.map { it.hour to it.minute })
    assertEquals(listOf("Wake", "Wake", "Wake"), list.map { it.label }.map { it.substringBefore(" ") })
  }

  @Test fun generateThrowsOnInvalid() {
    assertThrows(IllegalArgumentException::class.java) { generateGroupAlarms(6, 0, 0, 5, "x", Alarm()) }
  }

  @Test fun summaryFindsEvenGap() {
    val s = summarizeGroup(listOf(Alarm(hour = 6, minute = 0), Alarm(hour = 6, minute = 10), Alarm(hour = 6, minute = 20)))!!
    assertEquals(3, s.count)
    assertEquals(10, s.gapMinutes)
    assertEquals(6, s.first.hour)
  }

  @Test fun summaryHasNoGapWhenUneven() {
    val s = summarizeGroup(listOf(Alarm(hour = 6, minute = 0), Alarm(hour = 6, minute = 5), Alarm(hour = 6, minute = 20)))!!
    assertNull(s.gapMinutes)
  }

  @Test fun summaryOfNothingIsNull() = assertNull(summarizeGroup(emptyList()))

  @Test fun gapReadsNaturally() {
    assertEquals("5 min", formatGap(5))
    assertEquals("1 h", formatGap(60))
  }

  @Test fun entriesGroupMembersAndKeepLooseAlarms() {
    val g = com.irahuldutta02.nudge.AlarmGroup(id = 1, name = "G")
    val items = listOf(
      AlarmItem(Alarm(id = 1, groupId = 1, hour = 6), 10L),
      AlarmItem(Alarm(id = 2, hour = 7), 20L),
      AlarmItem(Alarm(id = 3, groupId = 1, hour = 6, minute = 10), 30L),
    )
    val entries = buildEntries(items, listOf(g))
    assertEquals(2, entries.size)
    val group = entries.filterIsInstance<Entry.Group>().single()
    assertEquals(listOf(1L, 3L), group.members.map { it.alarm.id })
  }

  @Test
  fun entriesAreSortedByNextRing() {
    val g = AlarmGroup(id = 1, name = "G")
    val items = listOf(
      AlarmItem(Alarm(id = 1, hour = 9), 90L),
      AlarmItem(Alarm(id = 2, hour = 5, enabled = false), null),
      AlarmItem(Alarm(id = 3, groupId = 1, hour = 8), 80L),
      AlarmItem(Alarm(id = 4, groupId = 1, hour = 6), 20L),
      AlarmItem(Alarm(id = 5, hour = 7), 50L),
    )
    val entries = buildEntries(items, listOf(g))
    assertEquals(listOf("g1", "a5", "a1", "a2"), entries.map { it.key })
    assertEquals(listOf(4L, 3L), (entries[0] as Entry.Group).members.map { it.alarm.id })
  }
}
