package expo.modules.nudgenative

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
    handler.postDelayed(timeout, minutes.coerceAtLeast(1) * 60_000L)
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
      .setContentText(NotificationHelper.timeText(this))
      .setCategory(Notification.CATEGORY_ALARM)
      .setOngoing(true)
      .setContentIntent(open)
      .setVisibility(Notification.VISIBILITY_PUBLIC)
    if (alarm.ringStyle == Alarm.RING_FULL) b.setFullScreenIntent(open, true)
    if (alarm.snoozeMinutes > 0) {
      b.addAction(
        Notification.Action.Builder(null, "Snooze ${alarm.snoozeMinutes} min", action(ACTION_SNOOZE, 1)).build(),
      )
    }
    b.addAction(Notification.Action.Builder(null, "Dismiss", action(ACTION_DISMISS, 2)).build())
    return b.build()
  }

  private fun playSound(alarm: Alarm) {
    val attrs = AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_ALARM)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()
    val am = getSystemService(AudioManager::class.java)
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
    getSystemService(VibratorManager::class.java).defaultVibrator.cancel()
  }

  private fun onTimeout() {
    current?.let { if (it.id >= 0) NotificationHelper.postMissed(this, it) }
    finishRing(snooze = false)
  }

  private fun finishRing(snooze: Boolean) {
    val alarm = current
    handler.removeCallbacks(timeout)
    stopMedia()
    if (snooze && alarm != null && alarm.id >= 0) AlarmStore.snooze(this, alarm.id)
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
    const val ACTION_DISMISS = "expo.modules.nudgenative.DISMISS"
    const val ACTION_SNOOZE = "expo.modules.nudgenative.SNOOZE"
    const val ACTION_STOPPED = "expo.modules.nudgenative.RING_STOPPED"

    /** Id of the alarm that is ringing right now, if any. */
    @Volatile var ringingId: Long? = null

    /** The alarm being previewed (PREVIEW_ID); never stored in the database. */
    @Volatile var previewAlarm: Alarm? = null

    /** The alarm to ring for [id]: the test alarm, the previewed draft, or one from the database. */
    fun resolve(ctx: Context, id: Long): Alarm? = when (id) {
      AlarmScheduler.TEST_ID -> Alarm(id = id, label = "Test alarm", snoozeMinutes = 0)
      AlarmScheduler.PREVIEW_ID -> previewAlarm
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
