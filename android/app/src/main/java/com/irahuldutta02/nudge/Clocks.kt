package com.irahuldutta02.nudge

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import com.irahuldutta02.nudge.logic.Countdown
import com.irahuldutta02.nudge.logic.Phase
import com.irahuldutta02.nudge.logic.Plan
import com.irahuldutta02.nudge.logic.Session
import com.irahuldutta02.nudge.logic.Stopwatch
import com.irahuldutta02.nudge.logic.dateKey
import com.irahuldutta02.nudge.logic.roundText
import com.irahuldutta02.nudge.logic.today
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

data class ClocksState(
  /** Null when no timer is set. Not running with nothing left means it has finished. */
  val timer: Countdown? = null,
  val lastTimer: Long = 5 * 60_000L,
  val stopwatch: Stopwatch = Stopwatch(),
  val plan: Plan = Plan(),
  val session: Session = Session(Phase.FOCUS, 1, Plan().clock(Phase.FOCUS)),
  /** Focus sessions finished on [day]. */
  val day: String = "",
  val focusCount: Int = 0,
  val focusMinutes: Int = 0,
)

/**
 * The timer, stopwatch and Pomodoro. Nothing has to stay alive for them to run: the start or end
 * time is saved, AlarmManager fires at the end, and the system counts in the notification.
 */
object Clocks {
  private const val MINUTE = 60_000L
  /** A countdown that ended longer ago than this (the phone was off) is reported instead of rung. */
  private const val LATE = MINUTE
  private var flow: MutableStateFlow<ClocksState>? = null

  private fun prefs(ctx: Context) = ctx.getSharedPreferences("nudge_clocks", Context.MODE_PRIVATE)

  fun state(ctx: Context): StateFlow<ClocksState> = mutable(ctx)

  @Synchronized
  private fun mutable(ctx: Context): MutableStateFlow<ClocksState> = flow ?: MutableStateFlow(
    prefs(ctx).getString("state", null)?.let { s ->
      runCatching { decode(JSONObject(s)) }.onFailure { Log.e("NudgeClocks", "Cannot read saved clocks", it) }.getOrNull()
    } ?: ClocksState(),
  ).also { flow = it }

  /** Changes the state, saves it, then brings the system alarms and notifications in line with it. */
  @Synchronized
  private fun update(ctx: Context, force: Boolean = false, change: (ClocksState, Long) -> ClocksState) {
    val f = mutable(ctx)
    val old = f.value
    val now = System.currentTimeMillis()
    val moved = clockMoved(ctx, now)
    val base = if (moved == 0L) old else old.copy(
      timer = old.timer?.shift(moved), stopwatch = old.stopwatch.shift(moved),
      session = old.session.copy(clock = old.session.clock.shift(moved)),
    )
    val new = change(base, now)
    if (new != old) {
      prefs(ctx).edit().putString("state", encode(new).toString()).apply()
      f.value = new
    }
    if (force || new.timer != old.timer) {
      arm(ctx, AlarmScheduler.TIMER_ID, new.timer)
      NotificationHelper.showTimer(ctx, new.timer, now)
    }
    if (force || new.stopwatch != old.stopwatch) NotificationHelper.showStopwatch(ctx, new.stopwatch, now)
    if (force || new.session != old.session) arm(ctx, AlarmScheduler.POMODORO_ID, new.session.clock)
    if (force || new.session != old.session || new.plan.rounds != old.plan.rounds) {
      NotificationHelper.showPomodoro(ctx, new.session, new.plan.rounds, now)
      AlarmScheduler.tick(ctx, ClockReceiver.POMODORO_TICK, new.session.clock.running)
    }
  }

  /** Moves the bar in the Pomodoro notification, about once a minute while the phone is awake. */
  @Synchronized
  fun tickPomodoro(ctx: Context) {
    val s = state(ctx).value
    val now = System.currentTimeMillis()
    if (!s.session.clock.running || s.session.clock.remaining(now) == 0L || !NotificationHelper.pomodoroShown(ctx)) return
    NotificationHelper.showPomodoro(ctx, s.session, s.plan.rounds, now)
    AlarmScheduler.tick(ctx, ClockReceiver.POMODORO_TICK, true)
  }

  private fun arm(ctx: Context, id: Long, c: Countdown?) =
    c?.endAt?.let { AlarmScheduler.scheduleAt(ctx, id, it) } ?: AlarmScheduler.cancel(ctx, id)

  /** How far the phone's clock was set forward or back since last time, so what is running is not thrown off. */
  private fun clockMoved(ctx: Context, now: Long): Long {
    val p = prefs(ctx)
    val boot = Settings.Global.getInt(ctx.contentResolver, Settings.Global.BOOT_COUNT, 0)
    val offset = now - SystemClock.elapsedRealtime()
    val moved = if (p.getInt("boot", -1) == boot) offset - p.getLong("offset", offset) else 0L
    if (abs(moved) < 1000 && p.getInt("boot", -1) == boot) return 0L
    p.edit().putInt("boot", boot).putLong("offset", offset).apply()
    return moved
  }

  // ---- Timer

  fun startTimer(ctx: Context, ms: Long) = update(ctx) { s, now -> s.copy(timer = Countdown(ms).start(now), lastTimer = ms) }

  fun toggleTimer(ctx: Context) = update(ctx) { s, now -> s.copy(timer = s.timer?.let { if (it.running) it.pause(now) else it.start(now) }) }

  fun addMinute(ctx: Context) {
    update(ctx) { s, now -> s.copy(timer = s.timer?.add(MINUTE, now)) }
    silence(ctx, AlarmScheduler.TIMER_ID)
  }

  fun clearTimer(ctx: Context) {
    update(ctx) { s, _ -> s.copy(timer = null) }
    silence(ctx, AlarmScheduler.TIMER_ID)
  }

  // ---- Stopwatch

  fun toggleStopwatch(ctx: Context) = update(ctx) { s, now -> s.copy(stopwatch = s.stopwatch.let { if (it.running) it.pause(now) else it.start(now) }) }
  fun lap(ctx: Context) = update(ctx) { s, now -> s.copy(stopwatch = s.stopwatch.lap(now)) }
  fun setStopwatch(ctx: Context, value: Stopwatch) = update(ctx) { s, _ -> s.copy(stopwatch = value) }

  // ---- Pomodoro

  fun togglePomodoro(ctx: Context) {
    update(ctx) { s, now -> s.copy(session = s.session.copy(clock = s.session.clock.let { if (it.running) it.pause(now) else it.start(now) })) }
    silence(ctx, AlarmScheduler.POMODORO_ID)
  }

  /** Moves to the next phase without counting this one as done. It keeps running if it was. */
  fun skipPhase(ctx: Context) {
    update(ctx) { s, now -> s.copy(session = s.session.next(s.plan).let { if (s.session.clock.running) it.copy(clock = it.clock.start(now)) else it }) }
    silence(ctx, AlarmScheduler.POMODORO_ID)
  }

  fun setSession(ctx: Context, value: Session) {
    update(ctx) { s, _ -> s.copy(session = value) }
    silence(ctx, AlarmScheduler.POMODORO_ID)
  }

  fun resetPomodoro(ctx: Context) = setSession(ctx, state(ctx).value.plan.let { Session(Phase.FOCUS, 1, it.clock(Phase.FOCUS)) })
  fun setPlan(ctx: Context, plan: Plan) = update(ctx) { s, _ -> s.copy(plan = plan, session = s.session.fit(plan)) }

  private fun finishPhase(s: ClocksState): ClocksState {
    val next = s.copy(session = s.session.next(s.plan))
    if (s.session.phase != Phase.FOCUS) return next
    val today = dateKey(today())
    val same = s.day == today
    return next.copy(
      day = today,
      focusCount = (if (same) s.focusCount else 0) + 1,
      focusMinutes = (if (same) s.focusMinutes else 0) + (s.session.clock.total / MINUTE).toInt(),
    )
  }

  // ---- Ringing

  /** AlarmManager says a countdown is over. A stale call, for one paused or changed just before, does nothing. */
  fun fired(ctx: Context, id: Long) {
    var ring = false
    update(ctx) { s, now ->
      val c = if (id == AlarmScheduler.TIMER_ID) s.timer else s.session.clock
      if (c?.endAt == null || c.endAt > now + 500) return@update s
      ring = true
      if (id == AlarmScheduler.TIMER_ID) s.copy(timer = c.pause(now).copy(left = 0))
      else finishPhase(s).let { n -> if (n.plan.auto) n.copy(session = n.session.copy(clock = n.session.clock.start(now))) else n }
    }
    if (!ring) return
    // An alarm that is ringing is never replaced: stopping a timer would stop the alarm with it.
    if ((RingService.ringingId ?: -1L) >= 0) NotificationHelper.postFinished(ctx, id) else RingService.start(ctx, id)
  }

  /** What the ring service rings for [id]. The snooze slot is the one-tap way on: more time, or the next phase. */
  fun ringAlarm(ctx: Context, id: Long): Alarm {
    val s = state(ctx).value
    if (id == AlarmScheduler.TIMER_ID) return Alarm(id = id, label = "Time\u2019s up", snoozeMinutes = 1)
    return Alarm(
      id = id,
      label = when (s.session.phase) {
        Phase.FOCUS -> "Time to focus"
        Phase.BREAK -> "Time for a break"
        Phase.LONG_BREAK -> "Time for a long break"
      },
      ringStyle = Alarm.RING_NOTIFICATION,
      snoozeMinutes = if (s.session.clock.running) 0 else s.plan.minutes(s.session.phase),
    )
  }

  fun pomodoroText(ctx: Context) = state(ctx).value.let { roundText(it.session, it.plan.rounds) }

  fun snoozeText(ctx: Context, alarm: Alarm) = when (alarm.id) {
    AlarmScheduler.TIMER_ID -> "Add 1 min"
    AlarmScheduler.POMODORO_ID -> "Start ${alarm.snoozeMinutes} min ${if (state(ctx).value.session.phase == Phase.FOCUS) "focus" else "break"}"
    else -> "Snooze ${alarm.snoozeMinutes} min"
  }

  /** The user (or the time limit) ended the ring for [id]; [goOn] is the snooze slot. */
  fun ringEnded(ctx: Context, id: Long, goOn: Boolean) = update(ctx) { s, now ->
    when {
      id == AlarmScheduler.POMODORO_ID -> if (goOn) s.copy(session = s.session.copy(clock = s.session.clock.start(now))) else s
      goOn -> s.copy(timer = s.timer?.add(MINUTE, now))
      // Time may have been added in the app meanwhile; only a finished timer is cleared.
      s.timer?.remaining(now) == 0L -> s.copy(timer = null)
      else -> s
    }
  }

  private fun silence(ctx: Context, id: Long) {
    if (RingService.ringingId == id) runCatching { RingService.dismiss(ctx) }
  }

  /** After a reboot, update, clock change or app start. */
  fun rearm(ctx: Context) {
    val missed = mutableListOf<Long>()
    update(ctx, force = true) { s, now ->
      var n = s
      fun late(c: Countdown?) = c?.endAt != null && c.endAt < now - LATE
      if (late(s.timer)) {
        missed += AlarmScheduler.TIMER_ID
        n = n.copy(timer = null)
      }
      if (late(s.session.clock)) {
        missed += AlarmScheduler.POMODORO_ID
        n = finishPhase(n)
      }
      n
    }
    for (id in missed) NotificationHelper.postFinished(ctx, id)
  }

  // ---- Saving

  private fun encode(c: Countdown) = JSONObject().put("total", c.total).put("left", c.left).put("endAt", c.endAt ?: 0L)
  private fun countdown(o: JSONObject) = Countdown(o.getLong("total"), o.getLong("endAt").takeIf { it > 0 }, o.getLong("left"))

  private fun encode(s: ClocksState) = JSONObject().apply {
    s.timer?.let { put("timer", encode(it)) }
    put("lastTimer", s.lastTimer)
    put("swStart", s.stopwatch.startedAt ?: 0L).put("swBanked", s.stopwatch.banked).put("swSplits", JSONArray(s.stopwatch.splits))
    put("focus", s.plan.focus).put("rest", s.plan.rest).put("longRest", s.plan.longRest).put("rounds", s.plan.rounds).put("auto", s.plan.auto)
    put("phase", s.session.phase.name).put("round", s.session.round).put("clock", encode(s.session.clock))
    put("day", s.day).put("focusCount", s.focusCount).put("focusMinutes", s.focusMinutes)
  }

  private fun decode(o: JSONObject): ClocksState {
    val splits = o.getJSONArray("swSplits")
    return ClocksState(
      timer = o.optJSONObject("timer")?.let(::countdown),
      lastTimer = o.getLong("lastTimer"),
      stopwatch = Stopwatch(o.getLong("swStart").takeIf { it > 0 }, o.getLong("swBanked"), List(splits.length()) { splits.getLong(it) }),
      plan = Plan(o.getInt("focus"), o.getInt("rest"), o.getInt("longRest"), o.getInt("rounds"), o.getBoolean("auto")),
      session = Session(Phase.valueOf(o.getString("phase")), o.getInt("round"), countdown(o.getJSONObject("clock"))),
      day = o.getString("day"), focusCount = o.getInt("focusCount"), focusMinutes = o.getInt("focusMinutes"),
    )
  }
}

/** The buttons in the timer, stopwatch and Pomodoro notifications. */
class ClockReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val ctx = context.applicationContext
    when (intent.action) {
      TIMER_TOGGLE -> Clocks.toggleTimer(ctx)
      TIMER_ADD -> Clocks.addMinute(ctx)
      TIMER_CLEAR -> Clocks.clearTimer(ctx)
      STOPWATCH_TOGGLE -> Clocks.toggleStopwatch(ctx)
      STOPWATCH_LAP -> Clocks.lap(ctx)
      POMODORO_TOGGLE -> Clocks.togglePomodoro(ctx)
      POMODORO_SKIP -> Clocks.skipPhase(ctx)
      POMODORO_END -> Clocks.resetPomodoro(ctx)
      POMODORO_TICK -> Clocks.tickPomodoro(ctx)
    }
  }

  companion object {
    const val TIMER_TOGGLE = "timer.toggle"
    const val TIMER_ADD = "timer.add"
    const val TIMER_CLEAR = "timer.clear"
    const val STOPWATCH_TOGGLE = "stopwatch.toggle"
    const val STOPWATCH_LAP = "stopwatch.lap"
    const val POMODORO_TOGGLE = "pomodoro.toggle"
    const val POMODORO_SKIP = "pomodoro.skip"
    const val POMODORO_END = "pomodoro.end"
    const val POMODORO_TICK = "pomodoro.tick"
  }
}
