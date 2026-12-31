package com.irahuldutta02.nudge

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.view.HapticFeedbackConstants
import android.view.WindowInsetsController
import android.view.animation.LinearInterpolator
import android.widget.TextClock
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
 * Full-screen ring screen, shown over the lock screen. Plain Android views, so it appears instantly.
 * Colors are the theme the user picked in the app (saved by ui/App.kt), or the system palette.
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
    // Dark status icons over a light theme. The view tree has to exist first.
    val prefs = getSharedPreferences("nudge_prefs", Context.MODE_PRIVATE)
    val light = Color.luminance(prefs.getInt("ring_bg", Color.BLACK)) > 0.5f
    val bars = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
    window.insetsController?.setSystemBarsAppearance(if (light) bars else 0, bars)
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
      gravity = Gravity.CENTER_HORIZONTAL
      setPadding(pad, pad, pad, pad)

      // Takes the free height, so the time sits in the middle and the buttons at the bottom.
      val header = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(0, pad, 0, pad)
      }
      // A puzzle needs the room, so only the simple ways to dismiss show the pulsing icon.
      val simple = alarm.dismissAction == Alarm.DISMISS_BUTTON || alarm.dismissAction == Alarm.DISMISS_SWIPE
      if (simple) header.addView(PulseView(context, accent, onAccent), LinearLayout.LayoutParams(dp(208), dp(208)).apply { bottomMargin = dp(8) })
      header.addView(
        TextView(context).apply {
          text = NotificationHelper.title(alarm)
          textSize = 24f
          typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
          setTextColor(fg)
          gravity = Gravity.CENTER
          maxLines = 2
          ellipsize = TextUtils.TruncateAt.END
        },
      )
      header.addView(
        // Keeps moving while it rings, in the phone's 12 or 24 hour format.
        TextClock(context).apply {
          format12Hour = "h:mm"
          format24Hour = "HH:mm"
          textSize = if (simple) 96f else 64f
          typeface = Typeface.create("sans-serif", Typeface.NORMAL)
          letterSpacing = -0.03f
          fontFeatureSettings = "tnum"
          includeFontPadding = false
          setTextColor(fg)
          gravity = Gravity.CENTER
          setPadding(0, dp(8), 0, dp(8))
        },
      )
      header.addView(
        TextClock(context).apply {
          format12Hour = "a  ·  EEEE, d MMMM"
          format24Hour = "EEEE, d MMMM"
          textSize = 16f
          setTextColor(muted)
          gravity = Gravity.CENTER
        },
      )
      addView(header, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

      if (alarm.snoozeMinutes > 0) {
        addView(
          button(Clocks.snoozeText(context, alarm), secondary, onSecondary) {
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
        Alarm.DISMISS_MATH -> addView(mathChallenge(fg, muted, accent, onAccent, secondary, onSecondary, dismiss), fullWidth())
        Alarm.DISMISS_TYPING -> addView(typingChallenge(fg, muted, accent, onAccent, secondary, dismiss), fullWidth())
        else -> addView(button("Dismiss", accent, onAccent) { dismiss() }, fullWidth())
      }
    }

    // Scrolls so the answer box stays visible above the keyboard.
    return ScrollView(this).apply {
      isFillViewport = true
      background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(blend(bg, accent, 0.3f), blend(bg, accent, 0.06f), bg))
      addView(column, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
      setOnApplyWindowInsetsListener { v, insets ->
        val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
        v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
        insets
      }
    }
  }

  private fun blend(from: Int, to: Int, amount: Float): Int {
    fun mix(shift: Int): Int {
      val a = from shr shift and 0xFF
      val b = to shr shift and 0xFF
      return (a + (b - a) * amount).toInt() shl shift
    }
    return 0xFF000000.toInt() or mix(16) or mix(8) or mix(0)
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
    background = RippleDrawable(ColorStateList.valueOf(textColor and 0x00FFFFFF or 0x33000000), pill(fill), null)
    stateListAnimator = null
    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    minimumHeight = dp(72)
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

  /** A sum with its own large keypad: no system keyboard to wait for, and keys a sleepy thumb can hit. */
  private fun mathChallenge(
    fg: Int, muted: Int, accent: Int, onAccent: Int, secondary: Int, onSecondary: Int, onDismiss: () -> Unit,
  ): View {
    var problem = DismissChallenge.math()
    var typed = ""
    val prompt = TextView(this).apply {
      textSize = 40f
      typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
      gravity = Gravity.CENTER
      maxLines = 1
      accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }
    val hint = TextView(this).apply {
      text = "Solve it to dismiss the alarm"
      textSize = 16f
      setTextColor(muted)
      gravity = Gravity.CENTER
      setPadding(0, dp(2), 0, dp(14))
      accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }
    fun render() {
      val text = android.text.SpannableString("${problem.prompt} = ${typed.ifEmpty { "?" }}")
      val from = text.length - typed.length.coerceAtLeast(1)
      text.setSpan(android.text.style.ForegroundColorSpan(if (typed.isEmpty()) muted else accent), from, text.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
      prompt.setTextColor(fg)
      prompt.text = text
    }
    fun submit() {
      if (typed.isEmpty()) return
      if (typed.toInt() == problem.answer) {
        onDismiss()
        finish()
        return
      }
      prompt.performHapticFeedback(HapticFeedbackConstants.REJECT)
      ObjectAnimator.ofFloat(prompt, View.TRANSLATION_X, 0f, -dp(14).toFloat(), dp(12).toFloat(), -dp(8).toFloat(), dp(4).toFloat(), 0f).setDuration(360).start()
      problem = DismissChallenge.math()
      typed = ""
      hint.text = "Not quite. Here is a new one."
      render()
    }
    fun press(key: String) {
      when (key) {
        "del" -> typed = typed.dropLast(1)
        "ok" -> return submit()
        else -> if (typed.length < 4) typed += key
      }
      render()
    }
    val pad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    for (keys in listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("del", "0", "ok"))) {
      val row = LinearLayout(this)
      for (key in keys) {
        val ok = key == "ok"
        val face = when (key) { "del" -> "\u232B"; "ok" -> "\u2713"; else -> key }
        val view = button(face, if (ok) accent else secondary, if (ok) onAccent else onSecondary, closes = false) { press(key) }.apply {
          textSize = 24f
          minimumHeight = dp(60)
          minHeight = dp(60)
          contentDescription = when (key) { "del" -> "Delete"; "ok" -> "Check answer"; else -> key }
        }
        row.addView(view, LinearLayout.LayoutParams(0, dp(60), 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
      }
      pad.addView(row, LinearLayout.LayoutParams(-1, -2))
    }
    render()
    return LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      addView(prompt, LinearLayout.LayoutParams(-1, -2))
      addView(hint, LinearLayout.LayoutParams(-1, -2))
      addView(pad, LinearLayout.LayoutParams(-1, -2))
    }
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
    val wrong = if (Color.luminance(secondary) > 0.4f) 0xFFB3261E.toInt() else 0xFFFF8A80.toInt()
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
    input.setOnEditorActionListener { _, _, _ -> true } // Done would hide the keyboard.
    var finished = false

    // Typing stops at the first wrong character, so there is only ever one to delete.
    fun render(typed: String) {
      val good = DismissChallenge.correctPrefix(sentence, typed)
      val mistake = typed.length > good
      val span = android.text.SpannableStringBuilder()
      fun put(text: String, vararg styles: Any) {
        val from = span.length
        span.append(text)
        for (s in styles) span.setSpan(s, from, span.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
      }
      put(sentence.take(good), android.text.style.ForegroundColorSpan(fg))
      if (good < sentence.length) {
        val color = if (mistake) wrong else fg
        val mark = if (mistake) wrong else accent
        // A space at the end of a line is not drawn, so the one to type next is shown as an underscore.
        val next = if (sentence[good] == ' ') "_\u200B" else sentence[good].toString()
        put(
          next, android.text.style.ForegroundColorSpan(color),
          android.text.style.BackgroundColorSpan((mark and 0x00FFFFFF) or 0x55000000), android.text.style.UnderlineSpan(),
        )
        put(sentence.drop(good + 1), android.text.style.ForegroundColorSpan(dim))
      }
      prompt.text = span
      val expected = sentence.getOrNull(good)?.let { if (it == ' ') "a space" else "\u201C$it\u201D" }
      status.text = when {
        mistake -> "Delete that and type $expected"
        typed.isEmpty() -> "Type the sentence to stop the alarm"
        else -> "$good / ${sentence.length}"
      }
      status.setTextColor(if (mistake) wrong else muted)
      if (!finished && good == sentence.length) {
        finished = true
        onDismiss()
        finish()
      }
    }

    input.addTextChangedListener(object : android.text.TextWatcher {
      override fun beforeTextChanged(t: CharSequence?, a: Int, b: Int, c: Int) = Unit
      override fun onTextChanged(t: CharSequence?, a: Int, b: Int, c: Int) = Unit
      override fun afterTextChanged(e: android.text.Editable) {
        val keep = DismissChallenge.correctPrefix(sentence, e.toString()) + 1
        if (e.length > keep) {
          input.performHapticFeedback(HapticFeedbackConstants.REJECT)
          e.delete(keep, e.length) // Comes back here with the shorter text.
          return
        }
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

  override fun onDestroy() {
    runCatching { unregisterReceiver(stopped) }
    super.onDestroy()
  }
}

/** The app's icon in a disc, with rings spreading out from it like sound. Still when animations are turned off. */
private class PulseView(context: Context, private val accent: Int, onAccent: Int) : View(context) {
  private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
  private val icon = context.getDrawable(R.drawable.ic_stat_nudge)!!.mutate().apply { setTint(onAccent) }
  private var phase = 0.35f
  private val pulse = ValueAnimator.ofFloat(0f, 1f).apply {
    duration = 2600
    repeatCount = ValueAnimator.INFINITE
    interpolator = LinearInterpolator()
    addUpdateListener {
      phase = it.animatedValue as Float
      invalidate()
    }
  }

  init {
    importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
  }

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    if (ValueAnimator.areAnimatorsEnabled()) pulse.start()
  }

  override fun onDetachedFromWindow() {
    pulse.cancel()
    super.onDetachedFromWindow()
  }

  override fun onDraw(canvas: Canvas) {
    val cx = width / 2f
    val cy = height / 2f
    val outer = minOf(cx, cy)
    val inner = outer * 0.46f
    for (i in 0 until 3) {
      val t = (phase + i / 3f) % 1f
      paint.alpha = (70 * (1f - t)).toInt()
      canvas.drawCircle(cx, cy, inner + (outer - inner) * t, paint)
    }
    paint.alpha = 255
    canvas.drawCircle(cx, cy, inner, paint)
    val half = (inner * 0.62f).toInt()
    icon.setBounds((cx - half).toInt(), (cy - half).toInt(), (cx + half).toInt(), (cy + half).toInt())
    icon.draw(canvas)
  }
}
