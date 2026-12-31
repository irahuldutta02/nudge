package com.irahuldutta02.nudge.logic

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class BucketTest {
  private val zone = ZoneId.of("Asia/Kolkata")
  private fun at(s: String) = LocalDateTime.parse(s).atZone(zone).toInstant().toEpochMilli()
  private val now = at("2027-01-01T23:50")

  @Test
  fun splitsByCalendarDayNotByHours() {
    assertEquals(Bucket.TODAY, bucketOf(at("2027-01-01T23:55"), now, zone))
    assertEquals(Bucket.TOMORROW, bucketOf(at("2027-01-02T00:05"), now, zone))
    assertEquals(Bucket.TOMORROW, bucketOf(at("2027-01-02T23:59"), now, zone))
    assertEquals(Bucket.LATER, bucketOf(at("2027-01-03T00:00"), now, zone))
  }

  @Test
  fun nothingToRingIsOff() = assertEquals(Bucket.OFF, bucketOf(Long.MAX_VALUE, now, zone))
}
