package com.irahuldutta02.nudge

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import android.util.Log

/**
 * Foreground service that rings an alarm: loops the sound on the alarm audio stream, vibrates, and
 * shows a notification (full-screen for the "full screen" ring style) with Snooze and Dismiss.
 */
class RingService : Service() {
  private var player: MediaPlayer? = null
  private var focus: AudioFocusRequest? = null
  /** Device alarm volume before this ring overrode it, or -1 when it was left alone. */
  private var savedVolume = -1
  private val handler = Handler(Looper.getMainLooper())
  private var current: Alarm? = null
  private val timeout = Runnable { onTimeout() }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_DISMISS -> finishRing(snooze = false)
      ACTION_SNOOZE -> finishRing(snooze = true)
      else -> startRinging(intent?.getLongExtra(AlarmScheduler.EXTRA_ID, AlarmScheduler.TEST_ID) ?: AlarmScheduler.TEST_ID)
    }
    return START_NOT_STICKY
  }

  private fun startRinging(id: Long) {
    val alarm = resolve(this, id)
    if (alarm == null) {
      stopSelf()
      return
    }
    // A new alarm replaces whatever was ringing before it.
    stopMedia()
    handler.removeCallbacks(timeout)
    current = alarm
    ringingId = alarm.id

    NotificationHelper.ensureChannels(this)
    startForeground(
      NotificationHelper.RING_NOTIFICATION_ID,
      buildNotification(alarm),
      ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
    )
    playSound(alarm)
    if (alarm.vibrate) vibrate()
    val minutes = getSharedPreferences("nudge_prefs", Context.MODE_PRIVATE).getInt("auto_silence", 5)
    // A Pomodoro that moves on by itself only chimes for a moment.
    val chime = id == AlarmScheduler.POMODORO_ID && alarm.snoozeMinutes == 0
    handler.postDelayed(timeout, if (chime) 6_000L else minutes.coerceAtLeast(1) * 60_000L)
  }

  private fun buildNotification(alarm: Alarm): Notification {
    val open = PendingIntent.getActivity(
      this,
      alarm.id.toInt(),
      Intent(this, RingActivity::class.java).putExtra(AlarmScheduler.EXTRA_ID, alarm.id),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    fun action(name: String, code: Int) = PendingIntent.getService(
      this,
      code,
      Intent(this, RingService::class.java).setAction(name),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    val b = Notification.Builder(this, NotificationHelper.CHANNEL_RING)
      .setSmallIcon(R.drawable.ic_stat_nudge)
      .setContentTitle(NotificationHelper.title(alarm))
      .setContentText(if (alarm.id == AlarmScheduler.POMODORO_ID) Clocks.pomodoroText(this) else NotificationHelper.timeText(this))
      .setCategory(Notification.CATEGORY_ALARM)
      .setOngoing(true)
      .setContentIntent(open)
      .setVisibility(Notification.VISIBILITY_PUBLIC)
    if (alarm.ringStyle == Alarm.RING_FULL) b.setFullScreenIntent(open, true)
    if (alarm.snoozeMinutes > 0) {
      b.addAction(
        Notification.Action.Builder(null, Clocks.snoozeText(this, alarm), action(ACTION_SNOOZE, 1)).build(),
      )
    }
    // A swipe, math or typing challenge can only be solved on the ring screen.
    val dismiss = if (alarm.dismissAction == Alarm.DISMISS_BUTTON) {
      Notification.Action.Builder(null, "Dismiss", action(ACTION_DISMISS, 2)).build()
    } else {
      Notification.Action.Builder(null, if (alarm.dismissAction == Alarm.DISMISS_SWIPE) "Open to dismiss" else "Solve to dismiss", open).build()
    }
    b.addAction(dismiss)
    return b.build()
  }

  private fun playSound(alarm: Alarm) {
    val attrs = AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_ALARM)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()
    val am = getSystemService(AudioManager::class.java)
    if (alarm.volume > 0) overrideVolume(am, alarm.volume)
    focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
      .setAudioAttributes(attrs)
      .build()
      .also { am.requestAudioFocus(it) }

    val candidates = listOfNotNull(
      alarm.soundUri?.let { Uri.parse(it) },
      RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
      RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
      RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
    )
    for (uri in candidates) {
      try {
        player = MediaPlayer().apply {
          setAudioAttributes(attrs)
          setDataSource(this@RingService, uri)
          isLooping = true
          prepare()
          start()
        }
        return
      } catch (e: Exception) {
        // The chosen sound may have been deleted; fall through to the next one.
        Log.w(TAG, "Cannot play $uri: ${e.message}")
        player?.release()
        player = null
      }
    }
  }

  /** Rings at [percent] of the maximum alarm volume whatever the device is set to; undone in [stopMedia]. */
  private fun overrideVolume(am: AudioManager, percent: Int) {
    val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
    val target = (max * percent / 100).coerceIn(1, max)
    if (savedVolume < 0) savedVolume = am.getStreamVolume(AudioManager.STREAM_ALARM)
    // Some devices refuse volume changes while Do Not Disturb is on; then the device volume is used.
    runCatching { am.setStreamVolume(AudioManager.STREAM_ALARM, target, 0) }
      .onFailure { Log.w(TAG, "Cannot set alarm volume: ${it.message}") }
  }

  private fun vibrate() {
    val vibrator = getSystemService(VibratorManager::class.java).defaultVibrator
    vibrator.vibrate(
      VibrationEffect.createWaveform(longArrayOf(0, 800, 600), 0),
      VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM),
    )
  }

  private fun stopMedia() {
    player?.let {
      runCatching { it.stop() }
      it.release()
    }
    player = null
    focus?.let { getSystemService(AudioManager::class.java).abandonAudioFocusRequest(it) }
    focus = null
    if (savedVolume >= 0) {
      runCatching { getSystemService(AudioManager::class.java).setStreamVolume(AudioManager.STREAM_ALARM, savedVolume, 0) }
      savedVolume = -1
    }
    getSystemService(VibratorManager::class.java).defaultVibrator.cancel()
  }

  private fun onTimeout() {
    current?.let {
      if (it.id >= 0) NotificationHelper.postMissed(this, it)
      if (it.id == AlarmScheduler.TIMER_ID || (it.id == AlarmScheduler.POMODORO_ID && it.snoozeMinutes > 0)) NotificationHelper.postFinished(this, it.id)
    }
    finishRing(snooze = false)
  }

  private fun finishRing(snooze: Boolean) {
    val alarm = current
    handler.removeCallbacks(timeout)
    stopMedia()
    if (alarm?.id == AlarmScheduler.TIMER_ID || alarm?.id == AlarmScheduler.POMODORO_ID) Clocks.ringEnded(this, alarm.id, snooze)
    else if (snooze && alarm != null && alarm.id >= 0) AlarmStore.snooze(this, alarm.id)
    else if (alarm != null && alarm.id >= 0) AlarmStore.retireIfFinished(this, alarm.id)
    current = null
    ringingId = null
    sendBroadcast(Intent(ACTION_STOPPED).setPackage(packageName))
    stopForeground(STOP_FOREGROUND_REMOVE)
    getSystemService(NotificationManager::class.java).cancel(NotificationHelper.RING_NOTIFICATION_ID)
    stopSelf()
  }

  override fun onDestroy() {
    handler.removeCallbacks(timeout)
    stopMedia()
    ringingId = null
    super.onDestroy()
  }

  companion object {
    private const val TAG = "NudgeRing"
    const val ACTION_DISMISS = "com.irahuldutta02.nudge.DISMISS"
    const val ACTION_SNOOZE = "com.irahuldutta02.nudge.SNOOZE"
    const val ACTION_STOPPED = "com.irahuldutta02.nudge.RING_STOPPED"

    /** Id of the alarm that is ringing right now, if any. */
    @Volatile var ringingId: Long? = null

    /** The alarm being previewed (PREVIEW_ID); never stored in the database. */
    @Volatile var previewAlarm: Alarm? = null

    /** The alarm to ring for [id]: the test alarm, the previewed draft, or one from the database. */
    fun resolve(ctx: Context, id: Long): Alarm? = when (id) {
      AlarmScheduler.TEST_ID -> Alarm(id = id, label = "Test alarm", snoozeMinutes = 0)
      AlarmScheduler.PREVIEW_ID -> previewAlarm
      AlarmScheduler.TIMER_ID, AlarmScheduler.POMODORO_ID -> Clocks.ringAlarm(ctx, id)
      else -> AlarmDb.get(ctx).alarm(id)
    }

    fun start(ctx: Context, id: Long) {
      ctx.startForegroundService(
        Intent(ctx, RingService::class.java).putExtra(AlarmScheduler.EXTRA_ID, id),
      )
    }

    fun dismiss(ctx: Context) {
      ctx.startService(Intent(ctx, RingService::class.java).setAction(ACTION_DISMISS))
    }

    fun snooze(ctx: Context) {
      ctx.startService(Intent(ctx, RingService::class.java).setAction(ACTION_SNOOZE))
    }
  }
}
