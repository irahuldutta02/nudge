package com.irahuldutta02.nudge

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.FrameLayout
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

    val density = resources.displayMetrics.density
    val pad = (28 * density).toInt()
    val gap = (14 * density).toInt()
    fun fullWidth() =
      LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    val column = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      gravity = Gravity.CENTER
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
          fullWidth().apply { bottomMargin = gap },
        )
      }
      val dismiss = { RingService.dismiss(context) }
      when (alarm.dismissAction) {
        Alarm.DISMISS_SWIPE -> addView(
          swipeToDismiss(accent, onAccent, secondary, dismiss),
          LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(72)),
        )
        Alarm.DISMISS_MATH -> addView(mathChallenge(fg, muted, accent, onAccent, secondary, dismiss), fullWidth())
        Alarm.DISMISS_TYPING -> addView(typingChallenge(fg, muted, accent, onAccent, secondary, dismiss), fullWidth())
        else -> addView(button("Dismiss", accent, onAccent) { dismiss() }, fullWidth())
      }
    }

    // Scrolls so the answer box stays visible above the keyboard.
    return ScrollView(this).apply {
      isFillViewport = true
      setBackgroundColor(bg)
      addView(column, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
      setOnApplyWindowInsetsListener { v, insets ->
        val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
        v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
        insets
      }
    }
  }

  private fun pill(color: Int) = GradientDrawable().apply {
    setColor(color)
    cornerRadius = 1000f
  }

  private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

  /** A pill button. Unless [closes] is false, the ring screen closes after [onClick]. */
  private fun button(text: String, fill: Int, textColor: Int, closes: Boolean = true, onClick: () -> Unit) = Button(this).apply {
    this.text = text
    isAllCaps = false
    textSize = 20f
    setTextColor(textColor)
    background = pill(fill)
    minimumHeight = dp(64)
    contentDescription = text
    setOnClickListener {
      onClick()
      if (closes) finish()
    }
  }

  /**
   * A slide button: drag the round handle across the pill to dismiss. Letting go before the end
   * slides it back. The label fades as the handle moves over it.
   */
  private fun swipeToDismiss(accent: Int, onAccent: Int, track: Int, onDismiss: () -> Unit): View {
    val height = dp(72)
    val inset = dp(4)
    val handleSize = height - inset * 2
    val label = TextView(this).apply {
      text = "Slide to dismiss"
      textSize = 18f
      setTextColor(accent)
      gravity = Gravity.CENTER
    }
    val handle = TextView(this).apply {
      text = "\u2192"
      textSize = 28f
      setTextColor(onAccent)
      gravity = Gravity.CENTER
      background = GradientDrawable().apply { setColor(accent); shape = GradientDrawable.OVAL }
      contentDescription = "Slide right to dismiss"
    }
    val root = FrameLayout(this).apply {
      background = pill(track)
      addView(label, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
      addView(handle, FrameLayout.LayoutParams(handleSize, handleSize, Gravity.CENTER_VERTICAL).apply { setMargins(inset, 0, inset, 0) })
    }
    var downX = 0f
    var done = false
    handle.setOnTouchListener { v, e ->
      val max = (root.width - handleSize - inset * 2).toFloat().coerceAtLeast(1f)
      when (e.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          downX = e.rawX - v.translationX
          v.parent.requestDisallowInterceptTouchEvent(true)
          true
        }
        MotionEvent.ACTION_MOVE -> {
          if (!done) {
            v.translationX = (e.rawX - downX).coerceIn(0f, max)
            label.alpha = 1f - v.translationX / max
          }
          true
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
          if (!done && v.translationX >= max * 0.85f) {
            done = true
            v.translationX = max
            onDismiss()
            finish()
          } else if (!done) {
            v.animate().translationX(0f).setDuration(180).start()
            label.animate().alpha(1f).setDuration(180).start()
          }
          true
        }
        else -> false
      }
    }
    return root
  }

  private fun mathChallenge(
    fg: Int, muted: Int, accent: Int, onAccent: Int, secondary: Int, onDismiss: () -> Unit,
  ): View {
    var problem = DismissChallenge.math()
    val prompt = TextView(this).apply {
      text = "${problem.prompt} = ?"
      textSize = 40f
      setTextColor(fg)
      gravity = Gravity.CENTER
    }
    val hint = TextView(this).apply {
      text = "Solve it to dismiss the alarm"
      textSize = 16f
      setTextColor(muted)
      gravity = Gravity.CENTER
      setPadding(0, dp(4), 0, dp(12))
    }
    val input = answerBox(fg, muted, secondary).apply {
      inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED
      imeOptions = EditorInfo.IME_ACTION_DONE
      contentDescription = "Answer"
    }
    fun submit() {
      if (input.text.toString().trim().toIntOrNull() == problem.answer) {
        onDismiss()
        finish()
      } else {
        problem = DismissChallenge.math()
        prompt.text = "${problem.prompt} = ?"
        hint.text = "Not quite. Here is a new one."
        input.text.clear()
      }
    }
    input.setOnEditorActionListener { _, _, _ ->
      submit()
      true
    }
    return challengeColumn(prompt, hint, input, button("Dismiss", accent, onAccent, closes = false) { submit() })
  }

  /**
   * Typing practice: the sentence is shown big, each letter you type turns bright when right and red
   * when wrong, and the next letter is marked. Finishing it correctly stops the alarm. The keyboard
   * writes into a hidden field, and tapping the sentence brings the keyboard back.
   */
  private fun typingChallenge(
    fg: Int, muted: Int, accent: Int, onAccent: Int, secondary: Int, onDismiss: () -> Unit,
  ): View {
    val sentence = DismissChallenge.sentence()
    val wrong = 0xFFFF6B6B.toInt()
    val dim = (muted and 0x00FFFFFF) or 0x99000000.toInt()
    val prompt = TextView(this).apply {
      textSize = 28f
      setLineSpacing(0f, 1.3f)
      gravity = Gravity.START
      background = GradientDrawable().apply {
        setColor(secondary)
        cornerRadius = dp(20).toFloat()
      }
      setPadding(dp(20), dp(20), dp(20), dp(20))
      contentDescription = "Sentence to type: $sentence"
    }
    val status = TextView(this).apply {
      textSize = 16f
      setTextColor(muted)
      gravity = Gravity.CENTER
      setPadding(0, dp(14), 0, 0)
    }
    val input = EditText(this).apply {
      background = null
      setTextColor(0)
      isCursorVisible = false
      inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or
        InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
      imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI
      importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    var finished = false

    fun render(typed: String) {
      val span = android.text.SpannableString(sentence)
      var mistakes = 0
      for (i in sentence.indices) {
        when {
          i < typed.length -> {
            val ok = typed[i].equals(sentence[i], ignoreCase = true)
            if (!ok) mistakes++
            val color = if (ok) fg else wrong
            span.setSpan(android.text.style.ForegroundColorSpan(color), i, i + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (!ok) span.setSpan(android.text.style.BackgroundColorSpan((wrong and 0x00FFFFFF) or 0x33000000), i, i + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
          }
          i == typed.length -> {
            span.setSpan(android.text.style.ForegroundColorSpan(fg), i, i + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            span.setSpan(android.text.style.BackgroundColorSpan((accent and 0x00FFFFFF) or 0x55000000), i, i + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            span.setSpan(android.text.style.UnderlineSpan(), i, i + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
          }
          else -> span.setSpan(android.text.style.ForegroundColorSpan(dim), i, i + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
      }
      prompt.text = span
      status.text = when {
        typed.isEmpty() -> "Start typing to stop the alarm"
        mistakes > 0 -> "${typed.length} / ${sentence.length}  \u00B7  $mistakes ${if (mistakes == 1) "mistake" else "mistakes"}, fix them to finish"
        else -> "${typed.length} / ${sentence.length}"
      }
      status.setTextColor(if (mistakes > 0) wrong else muted)
      if (!finished && typed.length >= sentence.length && mistakes == 0) {
        finished = true
        onDismiss()
        finish()
      }
    }

    input.addTextChangedListener(object : android.text.TextWatcher {
      override fun beforeTextChanged(t: CharSequence?, a: Int, b: Int, c: Int) = Unit
      override fun onTextChanged(t: CharSequence?, a: Int, b: Int, c: Int) = Unit
      override fun afterTextChanged(e: android.text.Editable) {
        if (e.length > sentence.length) e.delete(sentence.length, e.length)
        render(e.toString())
      }
    })
    prompt.setOnClickListener {
      input.requestFocus()
      (getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
        .showSoftInput(input, 0)
    }
    render("")

    window.setSoftInputMode(
      WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE,
    )
    input.requestFocus()
    return LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      addView(prompt, LinearLayout.LayoutParams(-1, -2))
      addView(status, LinearLayout.LayoutParams(-1, -2))
      addView(input, LinearLayout.LayoutParams(-1, dp(2)))
    }
  }

  private fun answerBox(fg: Int, hintColor: Int, fill: Int) = EditText(this).apply {
    textSize = 24f
    setTextColor(fg)
    setHintTextColor(hintColor)
    gravity = Gravity.CENTER
    background = GradientDrawable().apply {
      setColor(fill)
      cornerRadius = dp(16).toFloat()
    }
    setPadding(dp(16), dp(14), dp(16), dp(14))
    isSingleLine = true
  }

  private fun challengeColumn(prompt: View, hint: View, input: EditText, submit: View): View {
    // Opens the keyboard straight away, and lets the screen scroll above it.
    window.setSoftInputMode(
      WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE,
    )
    input.requestFocus()
    return LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      addView(prompt, LinearLayout.LayoutParams(-1, -2))
      addView(hint, LinearLayout.LayoutParams(-1, -2))
      addView(input, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })
      addView(submit, LinearLayout.LayoutParams(-1, -2))
    }
  }

  override fun onDestroy() {
    runCatching { unregisterReceiver(stopped) }
    super.onDestroy()
  }
}
