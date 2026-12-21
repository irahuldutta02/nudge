package com.irahuldutta02.nudge.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.irahuldutta02.nudge.logic.formatNext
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
fun AlarmEditorScreen(initial: Alarm, isNew: Boolean, groups: List<com.irahuldutta02.nudge.AlarmGroup>, onDone: () -> Unit) {
  val ctx = LocalContext.current
  val scope = rememberCoroutineScope()
  var draft by remember { mutableStateOf(initial) }
  var mode by remember { mutableStateOf(repeatModeOf(initial)) }
  var saving by remember { mutableStateOf(false) }
  var showTime by remember { mutableStateOf(false) }
  var confirmDelete by remember { mutableStateOf(false) }
  val now = remember { System.currentTimeMillis() }

  val datesMissing = mode == RepeatMode.DATES && draft.dates.isEmpty()
  val next = if (datesMissing) null else NextTrigger.compute(draft.copy(enabled = true), now)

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
      if (ok != null) onDone() else saving = false
    }
  }

  StackScreen(
    title = if (isNew) "New alarm" else "Edit alarm",
    onBack = onDone,
    close = true,
    actionLabel = "Save",
    actionEnabled = !saving,
    onAction = ::save,
  ) {
    Column(
      Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      val time = formatTime(ctx, draft.hour, draft.minute)
      Card(
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        onClick = { showTime = true },
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Alarm time $time. Opens the time picker" },
      ) {
        Column(
          Modifier.fillMaxWidth().padding(vertical = 24.dp).heightIn(min = 72.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(time, fontSize = 60.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
          Text(
            if (next != null) "Next ring: ${formatNext(ctx, next)}" else "Tap to set the time",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }

      OutlinedTextField(
 shape = RowShape,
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
          val options = listOf<Long?>(null) + groups.map { it.id }
          ChoiceChips(options, draft.groupId, { id -> groups.firstOrNull { it.id == id }?.name ?: "None" }) {
            draft = draft.copy(groupId = it)
          }
        }
      }

      FilledTonalButton(
        onClick = { Preview.ring(ctx, draft) },
        modifier = Modifier.fillMaxWidth(),
      ) { Text("Preview alarm") }
      Hint("Rings now with this alarm's sound, vibration and ring style. Nothing is saved.", Modifier.padding(horizontal = 16.dp))

      if (!isNew) {
        OutlinedButton(
          onClick = { confirmDelete = true },
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.fillMaxWidth(),
        ) { Text("Delete alarm") }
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
    AlertDialog(
      onDismissRequest = { confirmDelete = false },
      title = { Text("Delete ${initial.label.ifBlank { "this alarm" }}?") },
      text = { Text("This cannot be undone.") },
      confirmButton = {
        TextButton(
          onClick = {
            confirmDelete = false
            scope.launch {
              if (AlarmRepository.run(ctx) { AlarmStore.delete(it, initial.id) } != null) onDone()
            }
          },
        ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
      },
      dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )
  }
}
