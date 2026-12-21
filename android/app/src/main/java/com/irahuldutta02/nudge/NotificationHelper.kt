package com.irahuldutta02.nudge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import java.util.Date

object NotificationHelper {
  const val CHANNEL_RING = "nudge_ring"
  const val CHANNEL_SILENT = "nudge_silent"
  const val CHANNEL_MISSED = "nudge_missed"
  const val RING_NOTIFICATION_ID = 1001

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

  private fun openApp(ctx: Context): PendingIntent {
    val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: Intent()
    return PendingIntent.getActivity(ctx, 0, launch, PendingIntent.FLAG_IMMUTABLE)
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
