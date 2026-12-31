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

@Composable
fun StopwatchScreen() {
  val ctx = LocalContext.current
  val scheme = MaterialTheme.colorScheme
  val state by Clocks.state(ctx).collectAsState()
  val watch = state.stopwatch
  val now by rememberTick(watch.running, 31)
  val list = rememberLazyListState()
  LaunchedEffect(watch.splits.size) { list.animateScrollToItem(0) }

  Column(
    Modifier.fillMaxSize().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = if (watch.splits.isEmpty()) Arrangement.Center else Arrangement.Top,
  ) {
    // The dial gives way to the laps once there are some.
    val width by animateDpAsState(if (watch.splits.isEmpty()) 344.dp else 264.dp, spring(stiffness = Spring.StiffnessMediumLow), label = "dial")
    BigDial({ watch.elapsed(now) % 60_000 / 60_000f }, scheme.primary, Modifier.widthIn(max = width)) {
      StopwatchTime(watch) { now }
      if (watch.splits.isNotEmpty()) Text("Lap ${watch.splits.size + 1}", style = MaterialTheme.typography.titleSmall, color = scheme.onSurfaceVariant)
    }
    Gap(if (watch.splits.isEmpty()) 36 else 16)
    ClockControls(
      watch.running,
      left = SideButton(Icons.Rounded.RestartAlt, "Reset", enabled = !watch.fresh) {
        val before = watch.pause(System.currentTimeMillis())
        Clocks.setStopwatch(ctx, Stopwatch())
        AlarmRepository.notify("Stopwatch reset", "Undo") { Clocks.setStopwatch(ctx, before) }
      },
      right = SideButton(Icons.Rounded.Flag, "Lap", enabled = watch.running) { Clocks.lap(ctx) },
      startLabel = if (watch.fresh) "Start" else "Resume",
    ) { Clocks.toggleStopwatch(ctx) }

    if (watch.splits.isNotEmpty()) {
      val laps = watch.laps
      // Only worth pointing out once there is something to compare.
      val best = if (laps.size > 1) laps.min() else -1
      val worst = if (laps.size > 1) laps.max() else -1
      LazyColumn(
        Modifier.weight(1f).padding(top = 16.dp), state = list,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        item(key = "now") {
          LapRow(laps.size + 1, { watch.elapsed(now) - watch.splits.last() }, { watch.elapsed(now) }, null, true, false)
        }
        itemsIndexed(laps.asReversed(), key = { i, _ -> laps.size - i }) { i, lap ->
          val n = laps.size - i
          Box(Modifier.animateItem()) {
            LapRow(n, { lap }, { watch.splits[n - 1] }, if (best == worst) null else if (lap == best) true else if (lap == worst) false else null, false, n == 1)
          }
        }
      }
    }
  }
}

/** On its own so that only these digits are redrawn while it runs. */
@Composable
private fun StopwatchTime(watch: Stopwatch, now: () -> Long) {
  val t = watch.elapsed(now())
  val compact = watch.splits.isNotEmpty()
  Box(Modifier.graphicsLayer(scaleX = if (compact) 0.76f else 1f, scaleY = if (compact) 0.76f else 1f)) {
    DialTime(formatClock(t), formatHundredths(t))
  }
}

/** One lap: its number, its own time and the total. [fast] is true for the quickest lap and false for the slowest. */
@Composable
private fun LapRow(number: Int, lap: () -> Long, total: () -> Long, fast: Boolean?, first: Boolean, last: Boolean) {
  val scheme = MaterialTheme.colorScheme
  val top = if (first) 24.dp else 6.dp
  val bottom = if (last) 24.dp else 6.dp
  Surface(shape = RoundedCornerShape(top, top, bottom, bottom), color = if (first) scheme.secondaryContainer else scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
    Row(Modifier.heightIn(min = 52.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
      Text("Lap $number", style = MaterialTheme.typography.bodyLarge)
      if (fast != null) {
        val color = if (fast) scheme.primary else scheme.error
        Text(
          if (fast) "Fastest" else "Slowest", style = MaterialTheme.typography.labelSmall, color = color,
          modifier = Modifier.padding(start = 10.dp).background(color.copy(alpha = 0.14f), CircleShape).padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
      Spacer(Modifier.weight(1f))
      val style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum")
      Text(lap().let { formatClock(it) + formatHundredths(it) }, style = style.copy(fontWeight = FontWeight.Medium))
      Text(total().let { formatClock(it) + formatHundredths(it) }, Modifier.padding(start = 12.dp).widthIn(min = 80.dp), color = scheme.onSurfaceVariant, style = style, textAlign = TextAlign.End, maxLines = 1)
    }
  }
}
