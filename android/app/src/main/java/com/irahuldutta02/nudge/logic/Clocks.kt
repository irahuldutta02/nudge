package com.irahuldutta02.nudge.logic

/** Time counting down to zero. All times are in milliseconds; [endAt] is set only while it runs. */
data class Countdown(val total: Long, val endAt: Long? = null, val left: Long = total) {
  val running get() = endAt != null
  /** Not started, or put back to the start. */
  val fresh get() = !running && left == total

  fun remaining(now: Long) = maxOf(0L, endAt?.minus(now) ?: left)
  fun start(now: Long) = if (running) this else copy(endAt = now + left)
  fun pause(now: Long) = copy(endAt = null, left = remaining(now))
  fun add(ms: Long, now: Long) =
    if (remaining(now) == 0L) Countdown(ms).start(now) else copy(total = total + ms, endAt = endAt?.plus(ms), left = left + ms)
  fun shift(ms: Long) = copy(endAt = endAt?.plus(ms))
}

/** Time counting up. [splits] holds the total elapsed time at each lap, oldest first. */
data class Stopwatch(val startedAt: Long? = null, val banked: Long = 0, val splits: List<Long> = emptyList()) {
  val running get() = startedAt != null
  val fresh get() = !running && banked == 0L

  fun elapsed(now: Long) = banked + maxOf(0L, startedAt?.let { now - it } ?: 0L)
  fun start(now: Long) = if (running) this else copy(startedAt = now)
  fun pause(now: Long) = copy(startedAt = null, banked = elapsed(now))
  fun lap(now: Long) = if (running) copy(splits = splits + elapsed(now)) else this
  fun shift(ms: Long) = copy(startedAt = startedAt?.plus(ms))

  /** How long each finished lap took, oldest first. */
  val laps get() = splits.mapIndexed { i, t -> t - if (i == 0) 0L else splits[i - 1] }
}

enum class Phase(val title: String) { FOCUS("Focus"), BREAK("Short break"), LONG_BREAK("Long break") }

/** Pomodoro lengths in minutes. A long break follows every [rounds] focus sessions. */
data class Plan(val focus: Int = 25, val rest: Int = 5, val longRest: Int = 15, val rounds: Int = 4, val auto: Boolean = false) {
  fun minutes(p: Phase) = when (p) { Phase.FOCUS -> focus; Phase.BREAK -> rest; Phase.LONG_BREAK -> longRest }
  fun clock(p: Phase) = Countdown(minutes(p) * 60_000L)
}

data class Session(val phase: Phase, val round: Int, val clock: Countdown) {
  /** The phase after this one, not started yet. */
  fun next(plan: Plan): Session {
    val phase = if (phase != Phase.FOCUS) Phase.FOCUS else if (round < plan.rounds) Phase.BREAK else Phase.LONG_BREAK
    val round = when (this.phase) { Phase.FOCUS -> round; Phase.BREAK -> round + 1; Phase.LONG_BREAK -> 1 }
    return Session(phase, round, plan.clock(phase))
  }

  /** Applies changed lengths. A phase that has begun keeps its own length. */
  fun fit(plan: Plan) = copy(round = round.coerceAtMost(plan.rounds), clock = if (clock.fresh) plan.clock(phase) else clock)
}

/** Where a session is in its cycle: "Session 2 of 4", then "Session 2 of 4 done" during the break after it. */
fun roundText(s: Session, rounds: Int) = when (s.phase) {
  Phase.FOCUS -> "Session ${s.round} of $rounds"
  Phase.BREAK -> "Session ${s.round} of $rounds done"
  Phase.LONG_BREAK -> "All $rounds sessions done"
}

/** "4:05" or "1:04:05". */
fun formatClock(ms: Long): String {
  val s = ms / 1000
  val tail = "%02d".format(s % 60)
  return if (s < 3600) "${s / 60}:$tail" else "${s / 3600}:${"%02d".format(s / 60 % 60)}:$tail"
}

/** Time left, rounded up so it shows the full length at the start and 0:00 only at the end. */
fun formatLeft(ms: Long) = formatClock(ms + 999)

/** ".07": the hundredths that go after [formatClock]. */
fun formatHundredths(ms: Long) = ".%02d".format(ms / 10 % 100)
