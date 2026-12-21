package com.irahuldutta02.nudge

import android.content.Context
import android.content.Intent

/** Rings an alarm (saved or an unsaved draft) right now so its sound, vibration and ring style can be tried. */
object Preview {
  fun ring(ctx: Context, draft: Alarm) {
    val alarm = draft.copy(id = AlarmScheduler.PREVIEW_ID, snoozeMinutes = 0)
    RingService.previewAlarm = alarm
    if (alarm.ringStyle == Alarm.RING_SILENT) {
      NotificationHelper.postSilent(ctx, alarm)
      return
    }
    RingService.ringingId = AlarmScheduler.PREVIEW_ID
    RingService.start(ctx, AlarmScheduler.PREVIEW_ID)
    if (alarm.ringStyle == Alarm.RING_FULL) {
      ctx.startActivity(
        Intent(ctx, RingActivity::class.java)
          .putExtra(AlarmScheduler.EXTRA_ID, AlarmScheduler.PREVIEW_ID)
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
      )
    }
  }
}
