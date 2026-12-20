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
 * and does not depend on the JS runtime. Colors are the theme the user picked in the app (saved by the JS ThemeProvider), or the system palette.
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
    // The app saves its chosen theme here; before it has ever run, fall back to the system palette.
    val prefs = getSharedPreferences("nudge_prefs", Context.MODE_PRIVATE)
    fun themed(key: String, fallback: Int) = prefs.getInt(key, 0).takeIf { it != 0 } ?: getColor(fallback)
    val bg = themed("ring_bg", android.R.color.system_neutral1_900)
    val fg = themed("ring_fg", android.R.color.system_neutral1_50)
    val muted = themed("ring_muted", android.R.color.system_neutral2_200)
    val accent = themed("ring_accent", android.R.color.system_accent1_200)
    val onAccent = themed("ring_on_accent", android.R.color.system_accent1_800)
    val secondary = themed("ring_secondary", android.R.color.system_neutral1_700)
    val onSecondary = themed("ring_on_secondary", android.R.color.system_neutral1_50)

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
          button("Snooze ${alarm.snoozeMinutes} min", secondary, onSecondary) {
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
