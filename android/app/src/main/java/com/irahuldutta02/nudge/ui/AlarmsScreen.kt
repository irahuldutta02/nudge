package com.irahuldutta02.nudge.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.irahuldutta02.nudge.AlarmRepository
import com.irahuldutta02.nudge.AlarmsState
import com.irahuldutta02.nudge.logic.Entry
import com.irahuldutta02.nudge.logic.buildEntries
import com.irahuldutta02.nudge.logic.formatCountdown
import com.irahuldutta02.nudge.logic.formatNext

@Composable
fun AlarmsScreen(
  state: AlarmsState,
  onRetry: () -> Unit,
  onOpenAlarm: (Long) -> Unit,
  onAddAlarm: () -> Unit,
  onAddGroup: () -> Unit,
  onManageGroup: (Long) -> Unit,
) {
  val ctx = LocalContext.current
  val scheme = MaterialTheme.colorScheme
  var open by rememberSaveable { mutableStateOf(setOf<Long>()) }

  Box(Modifier.fillMaxSize()) {
    when {
      state.loading -> LoadingState()
      state.error != null -> ErrorState(state.error, onRetry = onRetry)
      state.alarms.isEmpty() && state.groups.isEmpty() -> MessageState(
        Icons.Rounded.AlarmAdd, "No alarms yet",
        "Add your first alarm. It will ring even when the app is closed or the phone restarts.",
      )
      else -> {
        val entries = buildEntries(state.alarms, state.groups)
        val next = AlarmRepository.earliestNext(state.alarms)
        val groupNames = state.groups.associate { it.id to it.name }
        LazyColumn(
          Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 168.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item(key = "banner") {
            Card(
              shape = androidx.compose.foundation.shape.RoundedCornerShape(32.dp),
              colors = CardDefaults.cardColors(containerColor = scheme.primaryContainer),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                Modifier.height(112.dp).padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
              ) {
                Surface(shape = CircleShape, color = scheme.onPrimaryContainer.copy(alpha = 0.12f), modifier = Modifier.size(52.dp)) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Alarm, null, Modifier.size(28.dp), tint = scheme.onPrimaryContainer)
                  }
                }
                Column(Modifier.weight(1f)) {
                  Text("NEXT ALARM", style = MaterialTheme.typography.labelMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.8f))
                  Text(
                    if (next == null) "No upcoming alarms" else formatNext(ctx, next),
                    style = MaterialTheme.typography.titleLarge, color = scheme.onPrimaryContainer,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    if (next == null) "Turn an alarm on to see it here" else formatCountdown(next),
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.8f), maxLines = 1,
                  )
                }
              }
            }
          }
          items(entries, key = { it.key }) { entry ->
            when (entry) {
              is Entry.Single -> AlarmCard(entry.item, null) { onOpenAlarm(entry.item.alarm.id) }
              is Entry.Group -> GroupCard(
                group = entry.group,
                members = entry.members,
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

    Column(
      Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp),
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      FloatingActionButton(
        onClick = onAddGroup,
        containerColor = scheme.secondaryContainer,
        contentColor = scheme.onSecondaryContainer,
      ) { Icon(Icons.Rounded.LibraryAdd, "Add group alarms") }
      FloatingActionButton(
        onClick = onAddAlarm,
        containerColor = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
      ) { Icon(Icons.Rounded.Add, "Add alarm") }
    }
  }
}
