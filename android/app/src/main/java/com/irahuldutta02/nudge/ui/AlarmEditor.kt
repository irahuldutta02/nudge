package com.irahuldutta02.nudge.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.irahuldutta02.nudge.logic.formatCountdown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irahuldutta02.nudge.Alarm
import com.irahuldutta02.nudge.AlarmRepository
import com.irahuldutta02.nudge.AlarmStore
import com.irahuldutta02.nudge.NextTrigger
import com.irahuldutta02.nudge.Preview
import com.irahuldutta02.nudge.logic.RepeatMode
import com.irahuldutta02.nudge.logic.dateKey
import com.irahuldutta02.nudge.logic.formatTime
import com.irahuldutta02.nudge.logic.is24Hour
import com.irahuldutta02.nudge.logic.repeatModeOf
import com.irahuldutta02.nudge.logic.today
import kotlinx.coroutines.launch

/** New alarm defaults: now, one-time, full screen. */
fun newAlarm(snoozeMinutes: Int, groupId: Long?): Alarm {
  val now = java.time.LocalTime.now()
  return Alarm(
    hour = now.hour, minute = now.minute, anchor = dateKey(today()),
    snoozeMinutes = snoozeMinutes, groupId = groupId,
  )
}

@Composable
fun AlarmEditorScreen(source: Alarm, isNew: Boolean, groups: List<com.irahuldutta02.nudge.AlarmGroup>, onDone: () -> Unit) {
  val ctx = LocalContext.current
  val scope = rememberCoroutineScope()
  // Kept from when the form opened: a new alarm's defaults follow the clock and would look like unsaved changes.
  val initial = remember { source }
  var draft by remember { mutableStateOf(initial) }
  var mode by remember { mutableStateOf(repeatModeOf(initial)) }
  var saving by remember { mutableStateOf(false) }
  var showTime by remember { mutableStateOf(false) }
  var confirmDelete by remember { mutableStateOf(false) }
  val now = rememberNow()

  val datesMissing = mode == RepeatMode.DATES && draft.dates.isEmpty()
  val next = if (datesMissing) null else NextTrigger.compute(draft.copy(enabled = true), now)

  val leave = discardGuard(draft != initial, onDone)

  fun save() {
    if (datesMissing) {
      AlarmRepository.show("Pick a date", "Select at least one date, or pick another repeat option.")
      return
    }
    if (next == null) {
      AlarmRepository.show("This alarm would never ring", "Its dates or end date are all in the past.")
      return
    }
    saving = true
    scope.launch {
      val ok = AlarmRepository.run(ctx, "Could not save the alarm") { AlarmStore.save(it, draft.copy(enabled = true)) }
      if (ok != null) {
        AlarmRepository.notify("Alarm set ${formatCountdown(next)}")
        onDone()
      } else saving = false
    }
  }

  StackScreen(
    title = if (isNew) "New alarm" else "Edit alarm",
    onBack = leave,
    close = true,
    actions = {
      IconButton(onClick = { Preview.ring(ctx, draft) }) { Icon(Icons.Rounded.PlayArrow, "Preview alarm") }
      if (!isNew) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.Delete, "Delete alarm") }
    },
    actionLabel = "Save",
    actionEnabled = !saving,
    onAction = ::save,
  ) {
    Column(
      Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      val time = formatTime(ctx, draft.hour, draft.minute)
      Surface(
        onClick = { showTime = true },
        shape = RoundedCornerShape(28.dp), color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Alarm time $time. Opens the time picker" },
      ) {
        Row(
          Modifier.background(heroBrush()).padding(start = 24.dp, end = 20.dp, top = 20.dp, bottom = 22.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(Modifier.weight(1f)) {
            TimeText(time, 60.sp, MaterialTheme.colorScheme.onPrimaryContainer, weight = FontWeight.Medium)
            Text(
              when {
                datesMissing -> "Add a date below"
                next == null -> "Would never ring"
                else -> "Rings ${formatCountdown(next, now)}"
              },
              style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
            )
          }
          ClockDial(draft.hour, draft.minute, Modifier.size(92.dp))
        }
      }

      OutlinedTextField(
        shape = RoundedCornerShape(16.dp),
        value = draft.label,
        onValueChange = { draft = draft.copy(label = it.take(60)) },
        label = { Text("Label") },
        placeholder = { Text("Alarm") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      AlarmOptions(draft, mode, onMode = { mode = it }, onChange = { draft = it })

      if (groups.isNotEmpty()) {
        Section("Group") {
          Cell {
            val options = listOf<Long?>(null) + groups.map { it.id }
            ChoiceChips(options, draft.groupId, { id -> groups.firstOrNull { it.id == id }?.name ?: "None" }) {
              draft = draft.copy(groupId = it)
            }
          }
        }
      }

    }
  }

  if (showTime) {
    TimeDialog(draft.hour, draft.minute, is24Hour(ctx), onDismiss = { showTime = false }) { h, m ->
      showTime = false
      draft = draft.copy(hour = h, minute = m)
    }
  }
  if (confirmDelete) {
    ConfirmDialog(
      Icons.Outlined.Delete, "Delete ${initial.label.ifBlank { "this alarm" }}?", "This cannot be undone.", "Delete",
      onDismiss = { confirmDelete = false },
      onConfirm = {
        confirmDelete = false
        scope.launch {
          if (AlarmRepository.run(ctx) { AlarmStore.delete(it, initial.id) } != null) {
            AlarmRepository.notify("Alarm deleted")
            onDone()
          }
        }
      },
    )
  }
}
