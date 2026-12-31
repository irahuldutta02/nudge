package com.irahuldutta02.nudge.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irahuldutta02.nudge.AlarmRepository
import com.irahuldutta02.nudge.AlarmsState
import com.irahuldutta02.nudge.logic.AlarmItem
import com.irahuldutta02.nudge.logic.Bucket
import com.irahuldutta02.nudge.logic.Entry
import com.irahuldutta02.nudge.logic.bucketOf
import com.irahuldutta02.nudge.logic.buildEntries
import com.irahuldutta02.nudge.logic.formatCountdown
import com.irahuldutta02.nudge.logic.formatDay
import com.irahuldutta02.nudge.logic.formatTime
import com.irahuldutta02.nudge.logic.nextRing
import java.time.Instant
import java.time.ZoneId

private val HeroShape = RoundedCornerShape(28.dp)

@Composable
fun AlarmsScreen(
  state: AlarmsState,
  bottomInset: Dp,
  onRetry: () -> Unit,
  onOpenAlarm: (Long) -> Unit,
  onAddAlarm: () -> Unit,
  onAddGroup: () -> Unit,
  onGroupExisting: () -> Unit,
  onManageGroup: (Long) -> Unit,
) {
  val ctx = LocalContext.current
  val scheme = MaterialTheme.colorScheme
  var open by rememberSaveable { mutableStateOf(setOf<Long>()) }
  var adding by remember { mutableStateOf(false) }
  val list = rememberLazyListState()
  // The button shrinks to its icon once you scroll, so it covers less of the list.
  val atTop by remember { derivedStateOf { list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset < 40 } }
  val now = rememberNow()
  val next = state.alarms.filter { it.alarm.enabled && it.next != null }.minByOrNull { it.next!! }

  // Once an alarm has rung with the page open, move on to the one after it.
  LaunchedEffect(now) { if (next?.next != null && next.next <= now) AlarmRepository.refresh(ctx) }

  Box(Modifier.fillMaxSize()) {
    when {
      state.loading -> LoadingState()
      state.error != null -> ErrorState(state.error, onRetry = onRetry)
      state.alarms.isEmpty() && state.groups.isEmpty() -> MessageState(
        Icons.Rounded.AlarmAdd, "No alarms yet",
        "Add your first alarm. It will ring even when the app is closed or the phone restarts.",
        "Add alarm", onAddAlarm,
      )
      else -> {
        val sections = buildEntries(state.alarms, state.groups).groupBy { bucketOf(it.nextRing, now) }
        // The next alarm stays in place while the list scrolls under it.
        Column(Modifier.fillMaxSize()) {
          NextCard(next, now, Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp), onOpenAlarm)
          LazyColumn(
            // Cards fade out as they slide under the pinned one, instead of being cut off.
            Modifier.weight(1f).graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
              drawContent()
              if (list.canScrollBackward) {
                val h = 20.dp.toPx()
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), endY = h), size = size.copy(height = h), blendMode = BlendMode.DstIn)
              }
            },
            state = list,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp + bottomInset),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            for (bucket in Bucket.entries) {
              val entries = sections[bucket] ?: continue
              item(key = bucket.name, contentType = "heading") {
                Text(
                  bucket.title, style = MaterialTheme.typography.titleSmall, color = scheme.onSurfaceVariant,
                  modifier = Modifier.animateItem().padding(start = 8.dp, top = 8.dp).semantics { heading() },
                )
              }
              items(entries, key = { it.key }) { entry ->
                Box(Modifier.animateItem()) {
                  when (entry) {
                    is Entry.Single -> AlarmCard(entry.item, bucket, now) { onOpenAlarm(entry.item.alarm.id) }
                    is Entry.Group -> GroupCard(
                      group = entry.group,
                      members = entry.members,
                      bucket = bucket,
                      now = now,
                      expanded = entry.group.id in open,
                      onToggleExpanded = { open = if (entry.group.id in open) open - entry.group.id else open + entry.group.id },
                      onManage = { onManageGroup(entry.group.id) },
                      onOpenAlarm = onOpenAlarm,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    ExtendedFloatingActionButton(
      onClick = { adding = true },
      expanded = atTop,
      icon = { Icon(Icons.Rounded.Add, "New") },
      text = { Text("New", style = MaterialTheme.typography.titleMedium) },
      shape = RoundedCornerShape(20.dp),
      containerColor = scheme.primary,
      contentColor = scheme.onPrimary,
      modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp + bottomInset),
    )
  }

  if (adding) {
    fun pick(action: () -> Unit) {
      adding = false
      action()
    }
    ActionSheet("Create", onDismiss = { adding = false }) {
      SheetAction(Icons.Rounded.Alarm, "Alarm", "One time, or on a repeat") { pick(onAddAlarm) }
      SheetAction(Icons.Rounded.LibraryAdd, "Alarm group", "Several alarms a few minutes apart") { pick(onAddGroup) }
      if (ungrouped(state).isNotEmpty()) {
        SheetAction(Icons.Rounded.Layers, "Group existing alarms", "Switch and skip them together") { pick(onGroupExisting) }
      }
    }
  }
}

/** The next alarm: when, how long until then, what for, and the same time on a small clock face. Opens it. */
@Composable
private fun NextCard(item: AlarmItem?, now: Long, modifier: Modifier, onOpen: (Long) -> Unit) {
  val ctx = LocalContext.current
  val scheme = MaterialTheme.colorScheme
  val on = scheme.onPrimaryContainer
  if (item?.next == null) {
    Surface(shape = HeroShape, color = scheme.surfaceContainer, modifier = modifier.fillMaxWidth()) {
      Column(Modifier.padding(horizontal = 24.dp, vertical = 20.dp)) {
        Text("Nothing scheduled", style = MaterialTheme.typography.titleLarge)
        Text("Turn an alarm on to see it here", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
      }
    }
    return
  }
  // The ring itself, not the alarm's own time: a snoozed alarm rings later than it is set for.
  val at = Instant.ofEpochMilli(item.next).atZone(ZoneId.systemDefault())
  val time = formatTime(ctx, at.hour, at.minute)
  val bucket = bucketOf(item.next, now)
  val day = if (bucket == Bucket.LATER) formatDay(item.next) else bucket.title
  val countdown = formatCountdown(item.next, now)
  Surface(
    onClick = { onOpen(item.alarm.id) },
    shape = HeroShape, color = Color.Transparent, contentColor = on,
    modifier = modifier.fillMaxWidth().semantics { contentDescription = "Next alarm: ${item.alarm.label} $day $time, $countdown" },
  ) {
    Row(
      Modifier.background(heroBrush()).padding(start = 24.dp, end = 20.dp, top = 14.dp, bottom = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(Modifier.weight(1f)) {
        Text(
          item.alarm.label.ifEmpty { "Next alarm" }, style = MaterialTheme.typography.titleSmall, color = on.copy(alpha = 0.8f),
          maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        TimeText(time, 46.sp, on, weight = FontWeight.Medium)
        Text("$day, $countdown", style = MaterialTheme.typography.bodyMedium, color = on.copy(alpha = 0.8f), maxLines = 1)
      }
      ClockDial(at.hour, at.minute, Modifier.size(80.dp))
    }
  }
}
