package expo.modules.nudgenative

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Full-screen ring screen, shown over the lock screen. Plain Android views, so it appears instantly
 * and does not depend on the JS runtime. Colors come from the system (Material You) palette.
 */
class RingActivity : Activity() {
  private val stopped = object : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = finish()
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setShowWhenLocked(true)
    setTurnScreenOn(true)
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

    val id = intent.getLongExtra(AlarmScheduler.EXTRA_ID, AlarmScheduler.TEST_ID)
    // Opened from a stale notification after the ring ended: nothing to show.
    if (RingService.ringingId != id) {
      finish()
      return
    }
    val alarm = RingService.resolve(this, id)
    if (alarm == null) {
      finish()
      return
    }
    registerReceiver(stopped, IntentFilter(RingService.ACTION_STOPPED), RECEIVER_NOT_EXPORTED)
    setContentView(buildContent(alarm))
  }

  private fun buildContent(alarm: Alarm): View {
    val bg = getColor(android.R.color.system_neutral1_900)
    val fg = getColor(android.R.color.system_neutral1_50)
    val muted = getColor(android.R.color.system_neutral2_200)
    val accent = getColor(android.R.color.system_accent1_200)
    val onAccent = getColor(android.R.color.system_accent1_800)

    fun pill(color: Int) = GradientDrawable().apply {
      setColor(color)
      cornerRadius = 1000f
    }

    fun button(text: String, fill: Int, textColor: Int, onClick: () -> Unit) = Button(this).apply {
      this.text = text
      isAllCaps = false
      textSize = 20f
      setTextColor(textColor)
      background = pill(fill)
      minimumHeight = (64 * resources.displayMetrics.density).toInt()
      contentDescription = text
      setOnClickListener {
        onClick()
        finish()
      }
    }

    val pad = (28 * resources.displayMetrics.density).toInt()
    val gap = (14 * resources.displayMetrics.density).toInt()
    return LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      gravity = Gravity.CENTER
      setBackgroundColor(bg)
      setPadding(pad, pad, pad, pad)

      addView(
        TextView(context).apply {
          text = NotificationHelper.timeText(context)
          textSize = 72f
          setTextColor(fg)
          gravity = Gravity.CENTER
        },
      )
      addView(
        TextView(context).apply {
          text = NotificationHelper.title(alarm)
          textSize = 26f
          setTextColor(muted)
          gravity = Gravity.CENTER
          setPadding(0, 0, 0, pad * 2)
        },
      )
      if (alarm.snoozeMinutes > 0) {
        addView(
          button("Snooze ${alarm.snoozeMinutes} min", getColor(android.R.color.system_neutral1_700), fg) {
            RingService.snooze(context)
          },
          LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = gap },
        )
      }
      addView(
        button("Dismiss", accent, onAccent) { RingService.dismiss(context) },
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT),
      )
    }
  }

  override fun onDestroy() {
    runCatching { unregisterReceiver(stopped) }
    super.onDestroy()
  }
}
