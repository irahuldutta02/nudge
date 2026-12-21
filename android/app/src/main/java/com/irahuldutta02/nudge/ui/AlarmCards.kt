package com.irahuldutta02.nudge.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LooksOne
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import com.irahuldutta02.nudge.logic.DAYS
import com.irahuldutta02.nudge.logic.RepeatMode
import com.irahuldutta02.nudge.logic.dateKey
import com.irahuldutta02.nudge.logic.formatGap
import com.irahuldutta02.nudge.logic.formatNext
import com.irahuldutta02.nudge.logic.formatTime
import com.irahuldutta02.nudge.logic.repeatModeOf
import com.irahuldutta02.nudge.logic.repeatSummary
import com.irahuldutta02.nudge.logic.splitTime
import com.irahuldutta02.nudge.logic.summarizeGroup
import com.irahuldutta02.nudge.logic.today
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

/** The filled card for an enabled alarm or group, or an outline on the page color when it is off. */
@Composable
private fun StateCard(enabled: Boolean, onClick: () -> Unit, description: String, content: @Composable () -> Unit) {
  val scheme = MaterialTheme.colorScheme
  Card(
    onClick = onClick,
    shape = CardShape,
    colors = CardDefaults.cardColors(containerColor = if (enabled) scheme.surfaceContainer else scheme.background),
    border = BorderStroke(1.dp, if (enabled) scheme.surfaceContainer else scheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().semantics { contentDescription = description },
  ) { content() }
}

@Composable
private fun IconText(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
  Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
}

/** A text button that reads "Skip next" and turns into a filled "Skipping next" once tapped. */
@Composable
private fun SkipButton(skipping: Boolean, description: String, onClick: () -> Unit) {
  val scheme = MaterialTheme.colorScheme
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    color = if (skipping) scheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent,
    modifier = Modifier.height(36.dp).semantics { contentDescription = description },
  ) {
    Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
      Text(
        if (skipping) "Skipping next" else "Skip next",
        style = MaterialTheme.typography.labelLarge,
        color = if (skipping) scheme.onSecondaryContainer else scheme.primary,
      )
    }
  }
}

/**
 * One alarm in a list: a large time with a small AM/PM, the label, a weekday strip (or a repeat
 * pill), a switch, and the next ring with an inline Skip action. Tapping the card opens the editor.
 */
@Composable
fun AlarmCard(item: AlarmItem, groupName: String?, onClick: () -> Unit) {
  val ctx = LocalContext.current
  val scope = rememberCoroutineScope()
  val scheme = MaterialTheme.colorScheme
  val a = item.alarm
  val time = formatTime(ctx, a.hour, a.minute)
  val (clock, period) = splitTime(time)
  val mode = repeatModeOf(a)
  val weekly = mode == RepeatMode.WEEK && a.interval == 1 && a.endDate.isEmpty() && a.days != 0
  val repeats = a.days != 0 || a.freq.isNotEmpty() || a.dates.isNotEmpty()
  val skipping = a.skipDate != null && a.enabled
  val title = a.label.ifEmpty { "Alarm" }
  val summary = repeatSummary(a)
  val nextLine = when {
    !a.enabled -> "Off"
    item.next == null -> "Will not ring again"
    else -> formatNext(ctx, item.next)
  }
  val canSkip = repeats && a.enabled && (item.next != null || skipping)
  val strong = if (a.enabled) scheme.onSurface else scheme.onSurfaceVariant
  val description = "$time, $title, $summary, " + if (nextLine == "Off") nextLine else "Next: $nextLine"

  StateCard(a.enabled, onClick, description) {
    Column(Modifier.padding(start = 24.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)) {
      Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(clock, fontSize = 48.sp, fontWeight = FontWeight.Light, color = strong, letterSpacing = (-1).sp)
            if (period.isNotEmpty()) {
              Text(period, style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
            }
          }
          if (a.label.isNotEmpty() || groupName != null) {
            Text(
              buildString {
                append(a.label)
                if (groupName != null) append(if (a.label.isNotEmpty()) "  ·  $groupName" else groupName)
              },
              style = MaterialTheme.typography.titleMedium, color = strong, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
          }
          Gap(4)
          if (weekly) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              for (d in DAYS) {
                val on = a.days and d.bit != 0
                Surface(
                  shape = CircleShape,
                  color = if (on) (if (a.enabled) scheme.primary else scheme.outline) else scheme.surfaceContainerHigh,
                  modifier = Modifier.size(26.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(d.short, style = MaterialTheme.typography.labelMedium, color = if (on) scheme.onPrimary else scheme.onSurfaceVariant)
                  }
                }
              }
            }
          } else {
            Surface(shape = RoundedCornerShape(13.dp), color = scheme.secondaryContainer) {
              Row(
                Modifier.height(26.dp).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(if (repeats) Icons.Rounded.Repeat else Icons.Rounded.LooksOne, null, Modifier.size(14.dp), tint = scheme.onSecondaryContainer)
                Text(summary, style = MaterialTheme.typography.labelMedium, color = scheme.onSecondaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
        Switch(
          checked = a.enabled,
          onCheckedChange = { v -> scope.launch { AlarmRepository.run(ctx) { AlarmStore.setEnabled(it, a.id, v) } } },
          modifier = Modifier.semantics { contentDescription = "$title at $time" },
        )
      }
      IconText(
        if (a.enabled) Icons.Outlined.Schedule else Icons.Outlined.NotificationsOff, nextLine,
        Modifier.padding(top = 4.dp).height(28.dp),
      )
      if (canSkip) {
        SkipButton(skipping, if (skipping) "Skipping next ring. Tap to undo" else "Skip next ring") {
          scope.launch { AlarmRepository.run(ctx) { AlarmStore.skipNext(it, a.id, !skipping) } }
        }
      }
    }
  }
}

/**
 * A group on the Alarms page: its name, how many alarms and the gap between them, the time range,
 * and the next ring. Folded, a small stack peeks out under the card; unfolded, the member alarms
 * appear below as individual cards. "Skip next" skips every alarm still due today.
 */
@Composable
fun GroupCard(
  group: AlarmGroup,
  members: List<AlarmItem>,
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
  val skippedCount = members.count { it.alarm.skipDate == todayKey }
  val stillDue = members.filter { m ->
    m.alarm.enabled && m.next != null && dateKey(Instant.ofEpochMilli(m.next).atZone(ZoneId.systemDefault()).toLocalDate()) == todayKey
  }
  // The group counts as skipped only once nothing is left to ring today, however that came about.
  val skipping = on && skippedCount > 0 && stillDue.isEmpty()
  val dueToday = on && stillDue.isNotEmpty()
  val nextText = when { !on -> "Off"; next == null -> "No upcoming rings"; else -> formatNext(ctx, next) }
  val meta = when {
    summary == null -> "No alarms yet"
    summary.gapMinutes != null -> "$countText  ·  every ${formatGap(summary.gapMinutes)}"
    else -> countText
  }
  val strong = if (on) scheme.onSurface else scheme.onSurfaceVariant
  val range = summary?.let {
    val first = formatTime(ctx, it.first.hour, it.first.minute)
    if (it.first.hour * 60 + it.first.minute == it.last.hour * 60 + it.last.minute) first
    else "$first – ${formatTime(ctx, it.last.hour, it.last.minute)}"
  }
  val peeks = when { expanded || count == 0 -> 0; count == 1 -> 1; else -> 2 }

  Column(Modifier.animateContentSize()) {
    StateCard(on, onToggleExpanded, "${group.name}, $meta, " + if (!on) "off" else "next $nextText") {
      Column {
        Column(Modifier.padding(start = 24.dp, end = 16.dp, top = 12.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = CircleShape, color = if (on) scheme.primary else scheme.surfaceContainerHigh, modifier = Modifier.size(44.dp)) {
              Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Layers, null, Modifier.size(22.dp), tint = if (on) scheme.onPrimary else scheme.onSurfaceVariant)
              }
            }
            Column(Modifier.weight(1f)) {
              Text(group.name, style = MaterialTheme.typography.titleLarge, color = strong, maxLines = 1, overflow = TextOverflow.Ellipsis)
              if (range != null) Text(range, style = MaterialTheme.typography.titleMedium, color = strong, maxLines = 1)
            }
            Switch(
              checked = on,
              onCheckedChange = { v -> scope.launch { AlarmRepository.run(ctx) { AlarmStore.setGroupEnabled(it, group.id, v) } } },
              modifier = Modifier.semantics { contentDescription = "${group.name} on or off" },
            )
          }
          Text(meta, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, maxLines = 1)
          IconText(
            if (on) Icons.Outlined.Schedule else Icons.Outlined.NotificationsOff,
            if (next == null || !on) nextText else "Next: $nextText",
          )
        }
        Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(scheme.outlineVariant))
        Row(
          Modifier.padding(horizontal = 16.dp, vertical = 4.dp).height(52.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(Modifier.weight(1f)) {
            if (skipping || dueToday) {
              SkipButton(
                skipping,
                if (skipping) "Skipping next for ${group.name}. Tap to undo" else "Skip next for ${group.name}",
              ) {
                scope.launch {
                  AlarmRepository.run(ctx) { if (skipping) AlarmStore.undoGroupToday(it, group.id) else AlarmStore.dismissGroupToday(it, group.id) }
                }
              }
            }
          }
          IconButton(onClick = onManage) { Icon(Icons.Outlined.Settings, "Manage ${group.name}", tint = scheme.primary) }
          FilledTonalIconButton(onClick = onToggleExpanded) {
            Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, if (expanded) "Fold group" else "Show $countText")
          }
        }
      }
    }

    // A small stack peeks out under a folded group.
    for (i in 0 until peeks) {
      Box(
        Modifier
          .padding(horizontal = (28 + 16 * i).dp)
          .fillMaxWidth()
          .height(14.dp)
          .background(
            if (on) (if (i == 0) scheme.surfaceContainerHigh else scheme.outlineVariant) else scheme.outlineVariant.copy(alpha = 0.4f),
            RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
          ),
      )
    }

    AnimatedVisibility(expanded) {
      Row(Modifier.padding(top = 12.dp, start = 12.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(scheme.outlineVariant, RoundedCornerShape(2.dp)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          for (m in members) AlarmCard(m, null) { onOpenAlarm(m.alarm.id) }
          if (count == 0) {
            Text("No alarms in this group yet. Tap the cog to add some.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
          }
        }
      }
    }
  }
}

