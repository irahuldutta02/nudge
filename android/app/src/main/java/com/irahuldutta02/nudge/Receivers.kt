package com.irahuldutta02.nudge

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlin.concurrent.thread

/** AlarmManager fires this at the scheduled time, even if the app process was dead. */
class AlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val id = intent.getLongExtra(AlarmScheduler.EXTRA_ID, 0L)
    val pending = goAsync()
    thread {
      try {
        handle(context.applicationContext, id)
      } catch (e: Exception) {
        Log.e("NudgeAlarm", "Failed to handle alarm $id", e)
      } finally {
        pending.finish()
      }
    }
  }

  private fun handle(ctx: Context, id: Long) {
    if (id == AlarmScheduler.TEST_ID) {
      RingService.start(ctx, id)
      return
    }
    if (id == AlarmScheduler.TIMER_ID || id == AlarmScheduler.POMODORO_ID) {
      Clocks.fired(ctx, id)
      return
    }
    val db = AlarmDb.get(ctx)
    val alarm = db.alarm(id) ?: return
    if (!alarm.enabled) return
    // Ring first, then book-keeping: the user hears it even if the database write is slow.
    // An alarm that does not ignore Do Not Disturb only leaves a quiet notification while it is on.
    val quiet = alarm.ringStyle == Alarm.RING_SILENT || (!alarm.ignoreDnd && NotificationHelper.isDndOn(ctx))
    if (quiet) {
      NotificationHelper.postSilent(ctx, alarm)
    } else {
      RingService.start(ctx, id)
    }
    AlarmStore.afterFire(ctx, alarm)
    // A silent alarm has no ring to finish, so a finished one is removed right away.
    if (quiet) AlarmStore.retireIfFinished(ctx, id)
  }
}

/** Re-registers every alarm after reboot, app update, clock/timezone change or exact-alarm permission change. */
class BootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val pending = goAsync()
    thread {
      try {
        AlarmScheduler.scheduleAll(context.applicationContext)
      } catch (e: Exception) {
        Log.e("NudgeBoot", "Failed to reschedule alarms after ${intent.action}", e)
      } finally {
        pending.finish()
      }
    }
  }
}
