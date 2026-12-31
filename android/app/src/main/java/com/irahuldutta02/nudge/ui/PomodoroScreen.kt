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
fun PomodoroScreen(editing: Boolean, onEditingDone: () -> Unit) {
  val ctx = LocalContext.current
  val scheme = MaterialTheme.colorScheme
  val state by Clocks.state(ctx).collectAsState()
  val session = state.session
  val clock = session.clock
  val now by rememberTick(clock.running, 50)
  val text by remember(clock) { derivedStateOf { formatLeft(clock.remaining(now)) } }
  val focus = session.phase == Phase.FOCUS
  // Breaks look calmer than focus.
  val color by animateColorAsState(if (focus) scheme.primary else lerp(scheme.primary, scheme.surfaceContainer, 0.4f), tween(500), label = "phase")

  ClockPage {
    PhasePill(session.phase)
    Gap(16)
    BigDial({ clock.remaining(now).toFloat() / clock.total }, color) {
      Text(if (clock.running || clock.fresh) session.phase.title else "Paused", style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant)
      DialTime(text)
      RoundDots(session, state.plan.rounds)
    }
    Gap(28)
    ClockControls(
      clock.running,
      left = SideButton(Icons.Rounded.RestartAlt, "Reset", enabled = !(clock.fresh && focus && session.round == 1)) {
        val before = session.copy(clock = clock.pause(System.currentTimeMillis()))
        Clocks.resetPomodoro(ctx)
        AlarmRepository.notify("Pomodoro reset", "Undo") { Clocks.setSession(ctx, before) }
      },
      right = SideButton(Icons.Rounded.SkipNext, "Skip") { Clocks.skipPhase(ctx) },
      startLabel = if (clock.fresh) "Start ${session.phase.title.lowercase()}" else "Resume",
    ) { Clocks.togglePomodoro(ctx) }
    Gap(28)

    val today = state.day == dateKey(today())
    val count = if (today) state.focusCount else 0
    val minutes = if (today) state.focusMinutes else 0
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Stat(Icons.Rounded.CheckCircle, "$count", if (count == 1) "session today" else "sessions today", Modifier.weight(1f))
      Stat(Icons.Rounded.Timelapse, formatGap(minutes), "focused today", Modifier.weight(1f))
    }
  }

  if (editing) {
    val plan = state.plan
    fun set(p: Plan) = Clocks.setPlan(ctx, p)
    ActionSheet("Pomodoro", if (clock.fresh) null else "New lengths apply from the next phase.", onDismiss = onEditingDone) {
      Stepper("Focus", plan.focus / 5, 1, 24, "${plan.focus} min") { set(plan.copy(focus = it * 5)) }
      Stepper("Short break", plan.rest, 1, 30, "${plan.rest} min") { set(plan.copy(rest = it)) }
      Stepper("Long break", plan.longRest / 5, 1, 12, "${plan.longRest} min") { set(plan.copy(longRest = it * 5)) }
      Stepper("Sessions before a long break", plan.rounds, 2, 8) { set(plan.copy(rounds = it)) }
      SwitchRow(
        "Keep going by itself", if (plan.auto) "A short chime, then the next phase starts" else "Rings and waits for you to start the next phase", plan.auto,
      ) { set(plan.copy(auto = it)) }
    }
  }
}

/** The three phases, with the current one lit. */
@Composable
private fun PhasePill(phase: Phase) {
  val scheme = MaterialTheme.colorScheme
  Row(
    Modifier.background(scheme.surfaceContainer, CircleShape).padding(4.dp).clearAndSetSemantics { contentDescription = "Now: ${phase.title}" },
    horizontalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    for (p in Phase.entries) {
      val on = p == phase
      val fill by animateColorAsState(if (on) scheme.primary else scheme.surfaceContainer, label = "pill")
      Text(
        p.title, Modifier.background(fill, CircleShape).padding(horizontal = 14.dp, vertical = 8.dp),
        color = if (on) scheme.onPrimary else scheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge, maxLines = 1,
      )
    }
  }
}

/** A dot for each focus session before the long break: filled once done, stretched for the current one. */
@Composable
private fun RoundDots(session: Session, rounds: Int) {
  val scheme = MaterialTheme.colorScheme
  val done = if (session.phase == Phase.FOCUS) session.round - 1 else session.round
  Row(
    Modifier.padding(top = 8.dp).semantics { contentDescription = "Session ${session.round} of $rounds" },
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    for (i in 1..rounds) {
      val now = session.phase == Phase.FOCUS && i == session.round
      val width by animateDpAsState(if (now) 24.dp else 9.dp, label = "dot")
      Box(Modifier.size(width, 9.dp).background(if (i <= done || now) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.25f), CircleShape))
    }
  }
}

@Composable
private fun Stat(icon: ImageVector, value: String, label: String, modifier: Modifier) {
  val scheme = MaterialTheme.colorScheme
  Surface(shape = CardShape, color = scheme.surfaceContainer, modifier = modifier.fillMaxHeight().semantics(mergeDescendants = true) {}) {
    Column(Modifier.padding(16.dp)) {
      Icon(icon, null, Modifier.size(22.dp), tint = scheme.primary)
      Gap(8)
      Text(value, style = MaterialTheme.typography.titleLarge)
      Text(label, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
    }
  }
}
