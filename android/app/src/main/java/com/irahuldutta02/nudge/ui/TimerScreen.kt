package com.irahuldutta02.nudge.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.irahuldutta02.nudge.*
import com.irahuldutta02.nudge.logic.*
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private val PRESETS = listOf(1, 3, 5, 10, 15, 20, 30, 45, 60)

@Composable
fun TimerScreen() {
  val ctx = LocalContext.current
  val state by Clocks.state(ctx).collectAsState()
  AnimatedContent(
    state.timer != null,
    transitionSpec = { (fadeIn(tween(260)) + scaleIn(tween(260), 0.94f)) togetherWith fadeOut(tween(120)) },
    label = "timer",
  ) { set ->
    // Kept for the moment the running timer fades out after it is cancelled.
    val last = remember { mutableStateOf(state.timer) }
    state.timer?.let { last.value = it }
    val timer = last.value
    if (set && timer != null) RunningTimer(timer) else TimerSetup(state.lastTimer)
  }
}

@Composable
private fun TimerSetup(initial: Long) {
  val ctx = LocalContext.current
  val scheme = MaterialTheme.colorScheme
  var seconds by remember { mutableIntStateOf((initial / 1000).toInt()) }
  val h = seconds / 3600
  val m = seconds / 60 % 60
  val s = seconds % 60
  ClockPage {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(heroBrush()), contentAlignment = Alignment.TopCenter) {
      // The band the chosen numbers sit in.
      Box(Modifier.padding(horizontal = 16.dp).padding(top = 76.dp).fillMaxWidth().height(60.dp).background(scheme.surfaceContainer.copy(alpha = 0.35f), RoundedCornerShape(18.dp)))
      Row(Modifier.padding(horizontal = 24.dp).padding(top = 16.dp, bottom = 18.dp)) {
        Wheel(h, 24, "hours", Modifier.weight(1f)) { seconds += (it - h) * 3600 }
        Wheel(m, 60, "minutes", Modifier.weight(1f)) { seconds += (it - m) * 60 }
        Wheel(s, 60, "seconds", Modifier.weight(1f)) { seconds += it - s }
      }
    }
    Gap(20)
    TileGrid(PRESETS.map { Tile(it * 60, if (it < 60) "$it min" else "1 hour") }, seconds, 3) { seconds = it }
    Gap(28)
    ClockControls(false, null, null, "Start timer", enabled = seconds > 0) { Clocks.startTimer(ctx, seconds * 1000L) }
  }
}

@Composable
private fun RunningTimer(timer: Countdown) {
  val ctx = LocalContext.current
  val scheme = MaterialTheme.colorScheme
  val now by rememberTick(timer.running, 50)
  val text by remember(timer) { derivedStateOf { formatLeft(timer.remaining(now)) } }
  val done by remember(timer) { derivedStateOf { timer.remaining(now) == 0L } }
  ClockPage {
    BigDial({ timer.remaining(now).toFloat() / timer.total }, if (done) scheme.error else scheme.primary) {
      Text(if (done) "Time\u2019s up" else formatLength(timer.total), style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant)
      DialTime(text)
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val end = timer.endAt
        if (end != null && !done) Icon(Icons.Rounded.NotificationsActive, "Ends at", Modifier.size(16.dp), tint = scheme.onSurfaceVariant)
        Text(
          if (done) " " else if (end != null) NotificationHelper.timeText(ctx, end) else "Paused",
          style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant,
        )
      }
    }
    Gap(36)
    if (done) {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FilledTonalButton(onClick = { Clocks.addMinute(ctx) }, Modifier.height(56.dp)) { Text("Add 1 min", style = MaterialTheme.typography.titleMedium) }
        Button(onClick = { Clocks.clearTimer(ctx) }, Modifier.height(56.dp)) { Text("Done", style = MaterialTheme.typography.titleMedium) }
      }
    } else {
      ClockControls(
        timer.running,
        left = SideButton(Icons.Rounded.Close, "Cancel") { Clocks.clearTimer(ctx) },
        right = SideButton(Icons.Rounded.Add, "1 min") { Clocks.addMinute(ctx) },
        startLabel = "Resume",
      ) { Clocks.toggleTimer(ctx) }
    }
  }
}

/** "1 h 5 min", "90 s" style length of a timer. */
private fun formatLength(ms: Long): String {
  val s = ms / 1000
  return listOfNotNull(
    (s / 3600).takeIf { it > 0 }?.let { "$it h" }, (s / 60 % 60).takeIf { it > 0 }?.let { "$it min" }, (s % 60).takeIf { it > 0 }?.let { "$it s" },
  ).joinToString(" ")
}
