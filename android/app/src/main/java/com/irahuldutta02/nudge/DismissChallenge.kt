package com.irahuldutta02.nudge

import kotlin.random.Random

/** The puzzles an alarm can ask for before it stops ringing (Alarm.DISMISS_MATH and DISMISS_TYPING). */
object DismissChallenge {
  class MathProblem(val prompt: String, val answer: Int)

  private val SENTENCES = listOf(
    "The early bird catches the worm",
    "Rise and shine, a new day has begun",
    "Every morning is a fresh start",
    "I am awake and ready for today",
    "Good things come to those who wake up",
    "A journey of a thousand miles begins with one step",
    "Today is a good day to get things done",
    "Coffee first, then conquer the world",
  )

  fun math(random: Random = Random): MathProblem = when (random.nextInt(3)) {
    0 -> {
      val a = random.nextInt(20, 100)
      val b = random.nextInt(20, 100)
      MathProblem("$a + $b", a + b)
    }
    1 -> {
      val a = random.nextInt(50, 100)
      val b = random.nextInt(11, 50)
      MathProblem("$a \u2212 $b", a - b)
    }
    else -> {
      val a = random.nextInt(4, 13)
      val b = random.nextInt(4, 13)
      MathProblem("$a \u00D7 $b", a * b)
    }
  }

  fun sentence(random: Random = Random): String = SENTENCES.random(random)

  /** How many characters of [typed] match the start of [sentence], ignoring case. */
  fun correctPrefix(sentence: String, typed: String): Int {
    var n = 0
    while (n < typed.length && n < sentence.length && typed[n].equals(sentence[n], ignoreCase = true)) n++
    return n
  }

  /** Ignores case and extra spaces, so only the words have to be right. */
  fun sameSentence(expected: String, typed: String): Boolean = normalize(expected) == normalize(typed)

  private fun normalize(s: String) = s.trim().replace(Regex("\\s+"), " ").lowercase()
}
