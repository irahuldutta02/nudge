package com.irahuldutta02.nudge.logic

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BoundedReadTest {
  @Test
  fun readsAFileUpToTheLimit() {
    val bytes = ByteArray(20_000) { it.toByte() }
    assertArrayEquals(bytes, readAtMost(bytes.inputStream(), bytes.size))
  }

  @Test
  fun refusesALongerFile() {
    assertNull(readAtMost(ByteArray(20_001).inputStream(), 20_000))
  }
}
