package com.irahuldutta02.nudge

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class NextTriggerTest {
  private val zone = ZoneId.of("UTC")
  private fun ms(y: Int, mo: Int, d: Int, h: Int, mi: Int = 0) =
    LocalDateTime.of(y, mo, d, h, mi).atZone(zone).toInstant().toEpochMilli()

  // 2026-01-05 is a Monday.
  private val now = ms(2026, 1, 5, 8, 0)

  @Test fun oneTimeAlarmRingsLaterToday() {
    val a = Alarm(hour = 9, minute = 30)
    assertEquals(ms(2026, 1, 5, 9, 30), NextTrigger.compute(a, now, zone))
  }

  @Test fun oneTimeAlarmThatPassedRingsTomorrow() {
    val a = Alarm(hour = 7, minute = 0)
    assertEquals(ms(2026, 1, 6, 7, 0), NextTrigger.compute(a, now, zone))
  }

  @Test fun disabledAlarmNeverRings() {
    assertNull(NextTrigger.compute(Alarm(hour = 9, enabled = false), now, zone))
  }

  @Test fun weeklyAlarmPicksTheNextSelectedDay() {
    // Wednesday only (bit 2 with Monday = bit 0).
    val a = Alarm(hour = 6, minute = 0, days = 1 shl 2)
    assertEquals(ms(2026, 1, 7, 6, 0), NextTrigger.compute(a, now, zone))
  }

  @Test fun selectedDatesAreUsedAndPastOnesIgnored() {
    val a = Alarm(hour = 9, dates = listOf("2026-01-01", "2026-02-03"))
    assertEquals(ms(2026, 2, 3, 9, 0), NextTrigger.compute(a, now, zone))
  }

  @Test fun datesAllInThePastNeverRing() {
    assertNull(NextTrigger.compute(Alarm(hour = 9, dates = listOf("2026-01-01")), now, zone))
  }

  @Test fun skippedDayIsPassedOver() {
    val a = Alarm(hour = 9, days = 127, skipDate = "2026-01-05")
    assertEquals(ms(2026, 1, 6, 9, 0), NextTrigger.compute(a, now, zone))
  }

  @Test fun endDateStopsTheSeries() {
    val a = Alarm(hour = 9, freq = "daily", anchor = "2026-01-01", endDate = "2026-01-04")
    assertNull(NextTrigger.compute(a, now, zone))
  }

  @Test fun everyOtherDayFollowsTheAnchor() {
    val a = Alarm(hour = 9, freq = "daily", interval = 2, anchor = "2026-01-01")
    // Jan 1, 3, 5, ...: today at 9:00 is on the pattern.
    assertEquals(ms(2026, 1, 5, 9, 0), NextTrigger.compute(a, now, zone))
  }

  @Test fun snoozeCanRingBeforeTheNormalTime() {
    val a = Alarm(hour = 9, snoozedUntil = ms(2026, 1, 5, 8, 10))
    val next = NextTrigger.compute(a, now, zone)
    assertNotNull(next)
    assertEquals(ms(2026, 1, 5, 8, 10), next)
  }

  @Test fun resultIsAlwaysInTheFuture() {
    val a = Alarm(hour = 8, minute = 0)
    assertTrue(NextTrigger.compute(a, now, zone)!! > now)
  }
}
