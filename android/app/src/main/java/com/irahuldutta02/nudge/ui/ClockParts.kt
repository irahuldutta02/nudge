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

/** The current time, read every [every] ms while [running] and on screen. Read it inside a draw block where possible. */
@Composable
fun rememberTick(running: Boolean, every: Long): State<Long> {
  val now = remember { mutableLongStateOf(System.currentTimeMillis()) }
  val owner = LocalLifecycleOwner.current
  LaunchedEffect(owner, running) {
    owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
      now.longValue = System.currentTimeMillis()
      while (running) {
        delay(every)
        now.longValue = System.currentTimeMillis()
      }
    }
  }
  return now
}

/** The big round face the timer, stopwatch and Pomodoro share: a ring that fills or drains around [content]. */
@Composable
fun BigDial(progress: () -> Float, color: Color, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
  val scheme = MaterialTheme.colorScheme
  val track = lerp(scheme.surfaceContainer, color, 0.16f)
  Box(modifier.widthIn(max = 344.dp).fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
    Canvas(Modifier.fillMaxSize()) {
      val w = 14.dp.toPx()
      val r = (size.minDimension - w) / 2
      drawCircle(scheme.surfaceContainer, r)
      drawCircle(Brush.radialGradient(listOf(Color.Transparent, color.copy(alpha = 0.10f)), radius = r), r)
      drawCircle(track, r, style = Stroke(w))
      val p = progress().coerceIn(0f, 1f)
      if (p > 0f) {
        drawArc(color, -90f, 360f * p, false, Offset(center.x - r, center.y - r), Size(2 * r, 2 * r), style = Stroke(w, cap = StrokeCap.Round))
        val a = Math.toRadians(360.0 * p - 90)
        drawCircle(scheme.surfaceContainer, w * 0.24f, Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat()))
      }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, content = content)
  }
}

/** The time inside a [BigDial]. Sized to the dial rather than the font setting, so it always fits; digits keep one width. */
@Composable
fun DialTime(text: String, small: String = "", modifier: Modifier = Modifier) {
  val big = if (text.length > 5) 60.dp else 84.dp
  val color = MaterialTheme.colorScheme.onSurface
  with(LocalDensity.current) {
    Row(modifier) {
      Text(text, Modifier.alignByBaseline(), color, style = TextStyle(fontSize = big.toSp(), letterSpacing = (-0.03).em, fontFeatureSettings = "tnum"), maxLines = 1)
      if (small.isNotEmpty()) {
        Text(small, Modifier.alignByBaseline(), color.copy(alpha = 0.6f), style = TextStyle(fontSize = (big * 0.42f).toSp(), fontFeatureSettings = "tnum"), maxLines = 1)
      }
    }
  }
}

/** A button beside the main one, with its name underneath. */
class SideButton(val icon: ImageVector, val label: String, val enabled: Boolean = true, val onClick: () -> Unit)

/** One large start/pause button, which squares off while running, between two smaller ones. */
@Composable
fun ClockControls(running: Boolean, left: SideButton?, right: SideButton?, startLabel: String = "Start", enabled: Boolean = true, onToggle: () -> Unit) {
  val scheme = MaterialTheme.colorScheme
  val haptics = LocalHapticFeedback.current
  val corner by animateDpAsState(if (running) 28.dp else 46.dp, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), label = "corner")
  val fill by animateColorAsState(if (!enabled) scheme.surfaceContainerHigh else if (running) scheme.primaryContainer else scheme.primary, label = "fill")
  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Top) {
    Side(left)
    Surface(
      onClick = { haptics.toggle(!running); onToggle() }, enabled = enabled,
      shape = RoundedCornerShape(corner), color = fill,
      contentColor = if (!enabled) scheme.onSurfaceVariant else if (running) scheme.onPrimaryContainer else scheme.onPrimary,
      modifier = Modifier.padding(horizontal = 12.dp).size(92.dp).semantics { contentDescription = if (running) "Pause" else startLabel },
    ) {
      Box(contentAlignment = Alignment.Center) {
        AnimatedContent(running, transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.6f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.6f)) }, label = "icon") {
          Icon(if (it) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, Modifier.size(44.dp))
        }
      }
    }
    Side(right)
  }
}

@Composable
private fun Side(b: SideButton?) {
  val scheme = MaterialTheme.colorScheme
  val haptics = LocalHapticFeedback.current
  Column(Modifier.width(96.dp).padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
    if (b == null) return@Column
    FilledTonalIconButton(
      onClick = { haptics.performHapticFeedback(HapticFeedbackType.ContextClick); b.onClick() },
      enabled = b.enabled, modifier = Modifier.size(64.dp).semantics { contentDescription = b.label },
    ) { Icon(b.icon, null, Modifier.size(28.dp)) }
    Text(
      b.label, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
      color = scheme.onSurfaceVariant.copy(alpha = if (b.enabled) 1f else 0.4f), maxLines = 1,
    )
  }
}

/** A number picked by spinning a wheel, as on a kitchen timer. */
@Composable
fun Wheel(value: Int, count: Int, unit: String, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
  val scheme = MaterialTheme.colorScheme
  val haptics = LocalHapticFeedback.current
  val row = 60.dp
  val list = rememberLazyListState(value)
  val rowPx = with(LocalDensity.current) { row.toPx() }
  val centered by remember { derivedStateOf { (list.firstVisibleItemIndex + if (list.firstVisibleItemScrollOffset > rowPx / 2) 1 else 0).coerceIn(0, count - 1) } }
  val current by rememberUpdatedState(value)
  // The wheel reports only what a finger did; a preset moves the wheel instead.
  LaunchedEffect(centered) {
    if (list.isScrollInProgress && centered != current) {
      haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
      onChange(centered)
    }
  }
  // Not while it spins: the value trails the wheel by a frame, and following it would stop the spin.
  LaunchedEffect(value) { if (value != centered && !list.isScrollInProgress) list.scrollToItem(value) }
  Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    LazyColumn(
      state = list,
      flingBehavior = rememberSnapFlingBehavior(list),
      contentPadding = PaddingValues(vertical = row),
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.height(row * 3).fillMaxWidth()
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
          drawContent()
          drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.34f to Color.Black, 0.66f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
        }
        .clearAndSetSemantics {
          contentDescription = unit
          stateDescription = "$value $unit"
          progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), 0f..(count - 1).toFloat(), count - 2)
          setProgress { onChange(it.toInt().coerceIn(0, count - 1)); true }
        },
    ) {
      items(count) { i ->
        val on = i == centered
        Box(Modifier.height(row), contentAlignment = Alignment.Center) {
          with(LocalDensity.current) {
            Text(
              "%02d".format(i), color = if (on) scheme.onPrimaryContainer else scheme.onPrimaryContainer.copy(alpha = 0.45f),
              style = TextStyle(fontSize = (if (on) 48.dp else 34.dp).toSp(), fontWeight = if (on) FontWeight.Medium else FontWeight.Normal, fontFeatureSettings = "tnum"),
            )
          }
        }
      }
    }
    Text(unit, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.labelMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.75f), maxLines = 1)
  }
}

/** The page the timer and Pomodoro sit on: centered, and scrolling when it does not fit. */
@Composable
fun ClockPage(content: @Composable ColumnScope.() -> Unit) = Column(
  Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 24.dp),
  verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally, content = content,
)
