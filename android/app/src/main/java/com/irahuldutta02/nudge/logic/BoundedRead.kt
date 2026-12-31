package com.irahuldutta02.nudge.logic

import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Everything in [input], or null as soon as it is longer than [max] bytes. */
fun readAtMost(input: InputStream, max: Int): ByteArray? {
  val out = ByteArrayOutputStream()
  val chunk = ByteArray(8192)
  while (true) {
    val n = input.read(chunk)
    if (n < 0) return out.toByteArray()
    if (out.size() + n > max) return null
    out.write(chunk, 0, n)
  }
}
