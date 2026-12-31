package com.irahuldutta02.nudge.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LooksOne
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irahuldutta02.nudge.AlarmGroup
import com.irahuldutta02.nudge.AlarmRepository
import com.irahuldutta02.nudge.AlarmStore
import com.irahuldutta02.nudge.logic.AlarmItem
import com.irahuldutta02.nudge.logic.Bucket
import com.irahuldutta02.nudge.logic.DAYS
import com.irahuldutta02.nudge.logic.RepeatMode
import com.irahuldutta02.nudge.logic.bucketOf
import com.irahuldutta02.nudge.logic.dateKey
import com.irahuldutta02.nudge.logic.formatCountdown
import com.irahuldutta02.nudge.logic.formatDay
import com.irahuldutta02.nudge.logic.formatGap
import com.irahuldutta02.nudge.logic.formatNext
import com.irahuldutta02.nudge.logic.formatTime
import com.irahuldutta02.nudge.logic.repeatModeOf
import com.irahuldutta02.nudge.logic.repeatSummary
import com.irahuldutta02.nudge.logic.summarizeGroup
import com.irahuldutta02.nudge.logic.today
import kotlinx.coroutines.launch

/** A list card: solid when on, faded back into the page when off. */
@Composable
private fun StateCard(enabled: Boolean, onClick: () -> Unit, description: String, content: @Composable () -> Unit) {
  val scheme = MaterialTheme.colorScheme
  val fill by animateColorAsState(scheme.surfaceContainer.copy(alpha = if (enabled) 1f else 0.5f), label = "card")
  Card(
    onClick = onClick,
    shape = CardShape,
    colors = CardDefaults.cardColors(containerColor = fill),
    modifier = Modifier.fillMaxWidth().semantics { contentDescription = description },
  ) { content() }
}

/** When it rings, given that the heading above already says Today or Tomorrow. */
private fun whenText(next: Long, bucket: Bucket, now: Long) =
  if (bucket == Bucket.LATER) formatDay(next) else formatCountdown(next, now)

/** Skips the next ring. Once skipped it turns into a labelled pill that undoes it. */
@Composable
private fun SkipButton(skipping: Boolean, description: String, onClick: () -> Unit) {
  val scheme = MaterialTheme.colorScheme
  if (skipping) {
    Surface(onClick = onClick, shape = CircleShape, color = scheme.secondaryContainer, modifier = Modifier.semantics { contentDescription = description }) {
      Text("Skipped · Undo", Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, color = scheme.onSecondaryContainer)
    }
  } else {
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
      Icon(Icons.Rounded.SkipNext, description, Modifier.size(22.dp), tint = scheme.onSurfaceVariant)
    }
  }
}

/** The week at a glance: ringing days in the accent color, the rest faint. */
@Composable
private fun WeekStrip(days: Int, enabled: Boolean) {
  val scheme = MaterialTheme.colorScheme
  val accent = if (enabled) scheme.primary else scheme.onSurfaceVariant
  Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.clearAndSetSemantics {}) {
    for (d in DAYS) {
      val on = days and d.bit != 0
      Box(
        Modifier.size(22.dp).background(if (on) accent.copy(alpha = 0.14f) else Color.Transparent, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          d.short, fontSize = 11.sp, lineHeight = 11.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
          color = if (on) accent else scheme.onSurfaceVariant.copy(alpha = 0.6f),
        )
      }
    }
  }
}

/** One alarm: its time and name, how it repeats, how long until it rings, a skip button and a switch. Opens the editor. */
@Composable
fun AlarmCard(item: AlarmItem, bucket: Bucket, now: Long, onClick: () -> Unit) {
  val ctx = LocalContext.current
  val scope = rememberCoroutineScope()
  val scheme = MaterialTheme.colorScheme
  val a = item.alarm
  val time = formatTime(ctx, a.hour, a.minute)
  val mode = repeatModeOf(a)
  val weekly = mode == RepeatMode.WEEK && a.interval == 1 && a.endDate.isEmpty() && a.days != 0
  val repeats = a.days != 0 || a.freq.isNotEmpty() || a.dates.isNotEmpty()
  val skipping = a.skipDate != null && a.enabled
  val title = a.label.ifEmpty { "Alarm" }
  val summary = repeatSummary(a)
  val canSkip = repeats && a.enabled && (item.next != null || skipping)
  val strong = if (a.enabled) scheme.onSurface else scheme.onSurfaceVariant
  val status = when {
    !a.enabled -> "Off"
    item.next == null -> "Will not ring again"
    else -> "Next: ${formatNext(ctx, item.next, now)}"
  }

  suspend fun skip(on: Boolean) {
    if (AlarmRepository.run(ctx) { AlarmStore.skipNext(it, a.id, on) } == null) return
    if (on) AlarmRepository.notify("Next ring of $title skipped", "Undo") { AlarmRepository.run(ctx) { AlarmStore.skipNext(it, a.id, false) } }
  }

  StateCard(a.enabled, onClick, "$time, $title, $summary, $status") {
    Column(Modifier.padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
          TimeText(time, 36.sp, strong)
          if (a.label.isNotEmpty()) {
            Text(a.label, style = MaterialTheme.typography.titleSmall, color = strong, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
        NudgeSwitch(
          checked = a.enabled,
          onChange = { v -> scope.launch { AlarmRepository.run(ctx) { AlarmStore.setEnabled(it, a.id, v) } } },
          modifier = Modifier.semantics { contentDescription = "$title at $time" },
        )
      }
      Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        if (weekly) {
          WeekStrip(a.days, a.enabled)
          Spacer(Modifier.weight(1f))
        } else {
          val icon = if (mode == RepeatMode.DATES) Icons.Rounded.CalendarMonth else if (repeats) Icons.Rounded.Repeat else Icons.Rounded.LooksOne
          Icon(icon, null, Modifier.size(16.dp), tint = if (a.enabled) scheme.primary else scheme.onSurfaceVariant)
          Text(
            summary, Modifier.padding(start = 6.dp, end = 8.dp).weight(1f), style = MaterialTheme.typography.labelLarge,
            color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
          )
        }
        if (a.enabled && !skipping) {
          Text(
            if (item.next == null) "Will not ring again" else whenText(item.next, bucket, now),
            style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, maxLines = 1,
          )
        }
        if (canSkip) {
          SkipButton(skipping, if (skipping) "Skipping next ring. Tap to undo" else "Skip next ring") { scope.launch { skip(!skipping) } }
        }
      }
    }
  }
}

/**
 * A group: its name, time range, how many alarms and the gap between them. Folded, a small stack
 * peeks out below; unfolded, its alarms are listed inside the card. Skipping skips every alarm
 * still due today.
 */
@Composable
fun GroupCard(
  group: AlarmGroup,
  members: List<AlarmItem>,
  bucket: Bucket,
  now: Long,
  expanded: Boolean,
  onToggleExpanded: () -> Unit,
  onManage: () -> Unit,
  onOpenAlarm: (Long) -> Unit,
) {
  val ctx = LocalContext.current
  val scope = rememberCoroutineScope()
  val scheme = MaterialTheme.colorScheme
  val count = members.size
  val summary = summarizeGroup(members.map { it.alarm })
  val todayKey = dateKey(today())
  // A one-time alarm skipped for today is switched off, but the group is still on.
  val on = if (count > 0) members.any { it.alarm.enabled || it.alarm.skipDate == todayKey } else group.enabled
  val next = AlarmRepository.earliestNext(members)
  val countText = "$count ${if (count == 1) "alarm" else "alarms"}"
  val stillDue = members.any { it.alarm.enabled && it.next != null && bucketOf(it.next, now) == Bucket.TODAY }
  // The group counts as skipped only once nothing is left to ring today, however that came about.
  val skipping = on && !stillDue && members.any { it.alarm.skipDate == todayKey }
  val meta = when {
    summary == null -> "No alarms yet"
    summary.gapMinutes != null -> "$count × every ${formatGap(summary.gapMinutes)}"
    else -> countText
  }
  val strong = if (on) scheme.onSurface else scheme.onSurfaceVariant
  val range = summary?.let {
    val first = formatTime(ctx, it.first.hour, it.first.minute)
    if (it.first.hour * 60 + it.first.minute == it.last.hour * 60 + it.last.minute) first
    else "$first – ${formatTime(ctx, it.last.hour, it.last.minute)}"
  }
  val status = when { !on -> "off"; next == null -> "nothing to ring"; else -> "next ${formatNext(ctx, next, now)}" }
  val turn by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")

  suspend fun skip(skip: Boolean) {
    val done = AlarmRepository.run(ctx) { if (skip) AlarmStore.dismissGroupToday(it, group.id) else AlarmStore.undoGroupToday(it, group.id) }
    if (done != null && skip) {
      AlarmRepository.notify("${group.name} skipped for today", "Undo") { AlarmRepository.run(ctx) { AlarmStore.undoGroupToday(it, group.id) } }
    }
  }

  Column {
    StateCard(on, onToggleExpanded, "${group.name}, $range, $countText, $status") {
      Column(Modifier.padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          Surface(shape = RoundedCornerShape(14.dp), color = if (on) scheme.primary else scheme.surfaceContainerHigh, modifier = Modifier.size(44.dp)) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.Rounded.Layers, null, Modifier.size(24.dp), tint = if (on) scheme.onPrimary else scheme.onSurfaceVariant)
            }
          }
          Column(Modifier.weight(1f)) {
            Text(group.name, style = MaterialTheme.typography.titleLarge, color = strong, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (range != null) Text(range, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, maxLines = 1)
          }
          NudgeSwitch(
            checked = on,
            onChange = { v -> scope.launch { AlarmRepository.run(ctx) { AlarmStore.setGroupEnabled(it, group.id, v) } } },
            modifier = Modifier.semantics { contentDescription = "${group.name} on or off" },
          )
        }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp).heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
          Text(
            if (on && next != null && !skipping) "$meta  ·  ${whenText(next, bucket, now)}" else meta,
            Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
          )
          if (skipping || (on && stillDue)) {
            SkipButton(skipping, if (skipping) "Skipping ${group.name} today. Tap to undo" else "Skip ${group.name} today") { scope.launch { skip(!skipping) } }
          }
          IconButton(onClick = onManage, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Rounded.Tune, "Manage ${group.name}", Modifier.size(20.dp), tint = scheme.onSurfaceVariant)
          }
          IconButton(onClick = onToggleExpanded, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Rounded.ExpandMore, if (expanded) "Fold group" else "Show $countText", Modifier.rotate(turn), tint = scheme.onSurfaceVariant)
          }
        }
        AnimatedVisibility(expanded) {
          Column(
            Modifier.padding(top = 4.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            for ((i, m) in members.sortedBy { it.alarm.hour * 60 + it.alarm.minute }.withIndex()) MemberRow(m, i == 0, i == count - 1) { onOpenAlarm(m.alarm.id) }
            if (count == 0) {
              Text("Open the group's settings to add alarms.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
          }
        }
      }
    }
    // A small stack peeks out under a folded group.
    AnimatedVisibility(!expanded && count > 1) {
      Column {
        for (i in 0..1) {
          Box(
            Modifier.padding(horizontal = (20 + 14 * i).dp).fillMaxWidth().height(6.dp).background(
              lerp(scheme.background, scheme.onSurfaceVariant, (if (on) 0.2f else 0.12f) - 0.07f * i),
              RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp),
            ),
          )
        }
      }
    }
  }
}

/** An alarm inside its unfolded group: just the time and a switch, since the group says the rest. */
@Composable
private fun MemberRow(item: AlarmItem, first: Boolean, last: Boolean, onClick: () -> Unit) {
  val ctx = LocalContext.current
  val scope = rememberCoroutineScope()
  val scheme = MaterialTheme.colorScheme
  val a = item.alarm
  val time = formatTime(ctx, a.hour, a.minute)
  val top = if (first) 16.dp else 4.dp
  val bottom = if (last) 16.dp else 4.dp
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(top, top, bottom, bottom),
    color = scheme.surfaceContainerHigh.copy(alpha = 0.6f),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(Modifier.padding(start = 16.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      TimeText(time, 22.sp, if (a.enabled) scheme.onSurface else scheme.onSurfaceVariant)
      Text(
        if (a.skipDate != null) "Skipped" else a.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
        color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
      )
      NudgeSwitch(
        checked = a.enabled,
        onChange = { v -> scope.launch { AlarmRepository.run(ctx) { AlarmStore.setEnabled(it, a.id, v) } } },
        modifier = Modifier.semantics { contentDescription = "${a.label.ifEmpty { "Alarm" }} at $time" },
      )
    }
  }
}
