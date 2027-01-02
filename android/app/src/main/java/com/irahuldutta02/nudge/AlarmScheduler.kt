package com.irahuldutta02.nudge

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

/** Registers alarms with AlarmManager.setAlarmClock, which survives Doze and is shown in the system UI. */
object AlarmScheduler {
  private const val TAG = "NudgeScheduler"
  const val EXTRA_ID = "nudge.alarm_id"
  const val TEST_ID = -1L
  /** Id used to preview an alarm's sound, vibration and ring screen without saving or scheduling it. */
  const val PREVIEW_ID = -2L
  /** The countdown timer and the Pomodoro, whose state is in [Clocks]. */
  const val TIMER_ID = -3L
  const val POMODORO_ID = -4L

  private fun alarmManager(ctx: Context) = ctx.getSystemService(AlarmManager::class.java)

  private fun fireIntent(ctx: Context, id: Long): Intent =
    Intent(ctx, AlarmReceiver::class.java)
      .setData(Uri.parse("nudge://alarm/$id"))
      .putExtra(EXTRA_ID, id)

  private fun firePending(ctx: Context, id: Long, create: Boolean): PendingIntent? {
    val flags = PendingIntent.FLAG_IMMUTABLE or
      (if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE)
    return PendingIntent.getBroadcast(ctx, id.toInt(), fireIntent(ctx, id), flags)
  }

  private fun showIntent(ctx: Context): PendingIntent {
    val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: Intent()
    return PendingIntent.getActivity(ctx, 0, launch, PendingIntent.FLAG_IMMUTABLE)
  }

  private fun set(ctx: Context, id: Long, triggerAt: Long) {
    val pi = firePending(ctx, id, true) ?: return
    try {
      alarmManager(ctx).setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent(ctx)), pi)
    } catch (e: SecurityException) {
      // Exact alarm permission was revoked. The JS permission gate tells the user.
      Log.w(TAG, "Cannot schedule alarm $id: ${e.message}")
    }
  }

  fun scheduleAt(ctx: Context, id: Long, at: Long) = set(ctx, id, at)

  fun cancel(ctx: Context, id: Long) {
    firePending(ctx, id, false)?.let {
      alarmManager(ctx).cancel(it)
      it.cancel()
    }
  }

  /**
   * Sends [action] to [ClockReceiver] in about a minute, or stops that. It never wakes the phone: with
   * the screen off nobody sees the bar it moves.
   */
  fun tick(ctx: Context, action: String, on: Boolean) {
    val pi = PendingIntent.getBroadcast(ctx, 0, Intent(ctx, ClockReceiver::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE)
    if (on) alarmManager(ctx).set(AlarmManager.RTC, System.currentTimeMillis() + 60_000L, pi) else alarmManager(ctx).cancel(pi)
  }

  /** (Re)schedules one alarm, or cancels it when it has no future ring. */
  fun schedule(ctx: Context, alarm: Alarm) {
    val t = NextTrigger.compute(alarm, System.currentTimeMillis())
    if (t == null) cancel(ctx, alarm.id) else set(ctx, alarm.id, t)
  }

  fun scheduleAll(ctx: Context) {
    for (a in AlarmDb.get(ctx).alarms()) schedule(ctx, a)
    Clocks.rearm(ctx)
  }

  /** Fires a throwaway alarm so the whole ring path can be tried without creating real alarms. */
  fun scheduleTest(ctx: Context, delayMs: Long) = set(ctx, TEST_ID, System.currentTimeMillis() + delayMs)
}
