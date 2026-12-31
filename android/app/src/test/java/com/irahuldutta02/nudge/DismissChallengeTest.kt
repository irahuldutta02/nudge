package com.irahuldutta02.nudge

import org.junit.Assert.assertEquals
import org.junit.Test

class DismissChallengeTest {
  private fun prefix(typed: String) = DismissChallenge.correctPrefix("Coffee first, then", typed)

  @Test
  fun stopsAtTheFirstWrongCharacter() {
    assertEquals(0, prefix(""))
    assertEquals(0, prefix("x"))
    assertEquals(3, prefix("Cofxee"))
  }

  @Test
  fun aWrongSpaceCounts() = assertEquals(13, prefix("Coffee first,.then"))

  @Test
  fun ignoresCaseAndTextPastTheEnd() {
    assertEquals(18, prefix("coffee FIRST, then"))
    assertEquals(18, prefix("Coffee first, then more"))
  }
}
