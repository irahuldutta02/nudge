package com.irahuldutta02.nudge.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClocksTest {
  @Test
  fun countdownPausesAndResumes() {
    val running = Countdown(60_000).start(1_000)
    assertEquals(50_000, running.remaining(11_000))
    val paused = running.pause(11_000)
    assertEquals(50_000, paused.remaining(999_000))
    assertEquals(1_050_000L, paused.start(1_000_000).endAt)
    assertEquals(0, running.remaining(999_000))
  }

  @Test
  fun addingTimeWorksInEveryState() {
    val c = Countdown(60_000)
    assertEquals(110_000, c.start(0).add(60_000, 10_000).remaining(10_000))
    assertEquals(120_000, c.add(60_000, 0).remaining(5))
    val again = c.start(0).add(60_000, 70_000)
    assertTrue(again.running)
    assertEquals(60_000, again.remaining(70_000))
    assertEquals(60_000, again.total)
  }

  @Test
  fun stopwatchKeepsTimeAcrossPausesAndSplitsLaps() {
    val s = Stopwatch().start(0).lap(3_000).lap(5_000).pause(6_000).start(100_000)
    assertEquals(7_000, s.elapsed(101_000))
    assertEquals(listOf(3_000L, 2_000L), s.laps)
    assertEquals(s.pause(101_000), s.pause(101_000).lap(200_000))
  }

  @Test
  fun aClockChangeMovesOnlyWhatRuns() {
    assertEquals(50_000, Countdown(60_000).start(0).shift(3_600_000).remaining(3_610_000))
    assertEquals(4_000, Stopwatch().start(0).shift(-1_000).elapsed(3_000))
    assertEquals(Countdown(60_000), Countdown(60_000).shift(5))
  }

  @Test
  fun pomodoroGoesThroughAFullCycle() {
    val plan = Plan(rounds = 2)
    var s = Session(Phase.FOCUS, 1, plan.clock(Phase.FOCUS))
    val seen = List(5) { s = s.next(plan); s.phase to s.round }
    assertEquals(
      listOf(Phase.BREAK to 1, Phase.FOCUS to 2, Phase.LONG_BREAK to 2, Phase.FOCUS to 1, Phase.BREAK to 1), seen,
    )
    assertFalse(s.clock.running)
  }

  @Test
  fun newLengthsLeaveAStartedPhaseAlone() {
    val old = Session(Phase.FOCUS, 4, Plan().clock(Phase.FOCUS))
    val plan = Plan(focus = 50, rounds = 2)
    assertEquals(Session(Phase.FOCUS, 2, Countdown(3_000_000)), old.fit(plan))
    val begun = old.copy(clock = old.clock.start(0))
    assertEquals(begun.clock, begun.fit(plan).clock)
  }

  @Test
  fun roundTextFollowsTheCycle() {
    val plan = Plan(rounds = 2)
    var s = Session(Phase.FOCUS, 1, plan.clock(Phase.FOCUS))
    val seen = List(4) { roundText(s, plan.rounds).also { s = s.next(plan) } }
    assertEquals(listOf("Session 1 of 2", "Session 1 of 2 done", "Session 2 of 2", "All 2 sessions done"), seen)
  }

  @Test
  fun formats() {
    assertEquals("0:00", formatLeft(0))
    assertEquals("0:01", formatLeft(1))
    assertEquals("5:00", formatLeft(300_000))
    assertEquals("1:01:05", formatClock(3_665_999))
    assertEquals(".07", formatHundredths(12_079))
  }
}
