package com.irahuldutta02.nudge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import com.irahuldutta02.nudge.logic.Countdown
import com.irahuldutta02.nudge.logic.Session
import com.irahuldutta02.nudge.logic.Stopwatch
import com.irahuldutta02.nudge.logic.formatClock
import com.irahuldutta02.nudge.logic.formatLeft
import java.util.Date

object NotificationHelper {
  const val CHANNEL_RING = "nudge_ring"
  const val CHANNEL_SILENT = "nudge_silent"
  const val CHANNEL_MISSED = "nudge_missed"
  const val CHANNEL_CLOCKS = "nudge_clocks"
  const val RING_NOTIFICATION_ID = 1001
  private const val TIMER_NOTIFICATION_ID = 1101
  private const val STOPWATCH_NOTIFICATION_ID = 1102
  private const val POMODORO_NOTIFICATION_ID = 1103

  /** Opens the app on this tab. */
  const val EXTRA_TAB = "nudge.tab"

  fun ensureChannels(ctx: Context) {
    val nm = ctx.getSystemService(NotificationManager::class.java)
    // Sound and vibration are played by RingService itself (alarm audio stream), so the channels are quiet.
    nm.createNotificationChannel(
      NotificationChannel(CHANNEL_RING, "Ringing alarms", NotificationManager.IMPORTANCE_HIGH).apply {
        setSound(null, null)
        enableVibration(false)
        setBypassDnd(true)
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
      },
    )
    nm.createNotificationChannel(
      NotificationChannel(CHANNEL_SILENT, "Silent alarms", NotificationManager.IMPORTANCE_DEFAULT).apply {
        setSound(null, null)
        enableVibration(false)
      },
    )
    nm.createNotificationChannel(
      NotificationChannel(CHANNEL_MISSED, "Missed alarms", NotificationManager.IMPORTANCE_DEFAULT),
    )
    nm.createNotificationChannel(
      NotificationChannel(CHANNEL_CLOCKS, "Running timers", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) },
    )
  }

  /** True while Do Not Disturb is filtering anything (priority only, alarms only or total silence). */
  fun isDndOn(ctx: Context): Boolean {
    val filter = ctx.getSystemService(NotificationManager::class.java).currentInterruptionFilter
    return filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
      filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
  }

  fun title(alarm: Alarm) = alarm.label.ifBlank { "Alarm" }

  fun timeText(ctx: Context, millis: Long = System.currentTimeMillis()): String =
    DateFormat.getTimeFormat(ctx).format(Date(millis))

  private fun openApp(ctx: Context, tab: Int = 0): PendingIntent {
    val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: Intent()
    if (tab > 0) launch.putExtra(EXTRA_TAB, tab)
    return PendingIntent.getActivity(ctx, tab, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  }

  /**
   * A quiet notification with a time that the system keeps counting, so nothing of ours has to run.
   * [base] is the moment it counts down to or up from; null shows [text] only.
   */
  private fun showClock(ctx: Context, id: Int, tab: Int, title: String, text: String, base: Long?, down: Boolean, actions: List<Pair<String, String>>) {
    ensureChannels(ctx)
    val b = Notification.Builder(ctx, CHANNEL_CLOCKS)
      .setSmallIcon(R.drawable.ic_stat_nudge)
      .setContentTitle(title)
      .setContentText(text)
      .setCategory(if (down) Notification.CATEGORY_ALARM else Notification.CATEGORY_STOPWATCH)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setVisibility(Notification.VISIBILITY_PUBLIC)
      .setContentIntent(openApp(ctx, tab))
      .setShowWhen(base != null)
    if (base != null) b.setWhen(base).setUsesChronometer(true).setChronometerCountDown(down)
    for ((label, action) in actions) {
      val pi = PendingIntent.getBroadcast(ctx, 0, Intent(ctx, ClockReceiver::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE)
      b.addAction(Notification.Action.Builder(null, label, pi).build())
    }
    ctx.getSystemService(NotificationManager::class.java).notify(id, b.build())
  }

  private fun hide(ctx: Context, id: Int) = ctx.getSystemService(NotificationManager::class.java).cancel(id)

  fun showTimer(ctx: Context, c: Countdown?, now: Long) {
    // A finished timer has the ring notification.
    if (c == null || c.remaining(now) == 0L) return hide(ctx, TIMER_NOTIFICATION_ID)
    showClock(
      ctx, TIMER_NOTIFICATION_ID, 1, if (c.running) "Timer" else "Timer paused",
      if (c.endAt != null) "Ends at ${timeText(ctx, c.endAt)}" else "${formatLeft(c.left)} left", c.endAt, true,
      listOf((if (c.running) "Pause" else "Resume") to ClockReceiver.TIMER_TOGGLE, "Add 1 min" to ClockReceiver.TIMER_ADD, "Cancel" to ClockReceiver.TIMER_CLEAR),
    )
  }

  fun showStopwatch(ctx: Context, s: Stopwatch, now: Long) {
    if (s.fresh) return hide(ctx, STOPWATCH_NOTIFICATION_ID)
    val lap = "Lap ${s.splits.size + 1}"
    showClock(
      ctx, STOPWATCH_NOTIFICATION_ID, 2, if (s.running) "Stopwatch" else "Stopwatch paused",
      if (s.running) lap else formatClock(s.banked), if (s.running) now - s.elapsed(now) else null, false,
      if (s.running) listOf("Pause" to ClockReceiver.STOPWATCH_TOGGLE, "Lap" to ClockReceiver.STOPWATCH_LAP)
      else listOf("Resume" to ClockReceiver.STOPWATCH_TOGGLE),
    )
  }

  fun showPomodoro(ctx: Context, s: Session, now: Long) {
    if (s.clock.fresh || s.clock.remaining(now) == 0L) return hide(ctx, POMODORO_NOTIFICATION_ID)
    showClock(
      ctx, POMODORO_NOTIFICATION_ID, 3, if (s.clock.running) s.phase.title else "${s.phase.title} paused",
      s.clock.endAt?.let { "Ends at ${timeText(ctx, it)}" } ?: "${formatLeft(s.clock.left)} left", s.clock.endAt, true,
      listOf((if (s.clock.running) "Pause" else "Resume") to ClockReceiver.POMODORO_TOGGLE, "Skip" to ClockReceiver.POMODORO_SKIP),
    )
  }

  /** A countdown ended without anyone hearing it: during another alarm, with the phone off, or unanswered. */
  fun postFinished(ctx: Context, id: Long) {
    ensureChannels(ctx)
    val timer = id == AlarmScheduler.TIMER_ID
    val n = Notification.Builder(ctx, CHANNEL_MISSED)
      .setSmallIcon(R.drawable.ic_stat_nudge)
      .setContentTitle(if (timer) "Timer finished" else Clocks.ringAlarm(ctx, id).label)
      .setContentText(if (timer) "It ended while you were away" else "The last Pomodoro phase has ended")
      .setCategory(Notification.CATEGORY_REMINDER)
      .setAutoCancel(true)
      .setContentIntent(openApp(ctx, if (timer) 1 else 3))
      .build()
    ctx.getSystemService(NotificationManager::class.java).notify(3000 + id.toInt(), n)
  }

  /** Alarm with ring style "silent": a plain notification, no sound, no vibration, no full screen. */
  fun postSilent(ctx: Context, alarm: Alarm) {
    ensureChannels(ctx)
    val n = Notification.Builder(ctx, CHANNEL_SILENT)
      .setSmallIcon(R.drawable.ic_stat_nudge)
      .setContentTitle(title(alarm))
      .setContentText(timeText(ctx))
      .setCategory(Notification.CATEGORY_REMINDER)
      .setAutoCancel(true)
      .setContentIntent(openApp(ctx))
      .build()
    ctx.getSystemService(NotificationManager::class.java).notify(2000 + alarm.id.toInt(), n)
  }

  fun postMissed(ctx: Context, alarm: Alarm) {
    ensureChannels(ctx)
    val n = Notification.Builder(ctx, CHANNEL_MISSED)
      .setSmallIcon(R.drawable.ic_stat_nudge)
      .setContentTitle("Missed alarm")
      .setContentText("${title(alarm)} at ${timeText(ctx)}")
      .setCategory(Notification.CATEGORY_REMINDER)
      .setAutoCancel(true)
      .setContentIntent(openApp(ctx))
      .build()
    ctx.getSystemService(NotificationManager::class.java).notify(3000 + alarm.id.toInt(), n)
  }
}
