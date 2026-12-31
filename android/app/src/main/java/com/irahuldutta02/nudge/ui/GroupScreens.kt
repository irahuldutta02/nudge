package com.irahuldutta02.nudge.ui

import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LayersClear
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.irahuldutta02.nudge.AlarmGroup
import com.irahuldutta02.nudge.AlarmRepository
import com.irahuldutta02.nudge.AlarmStore
import com.irahuldutta02.nudge.AlarmsState
import com.irahuldutta02.nudge.Prefs
import com.irahuldutta02.nudge.logic.MAX_GROUP_ALARMS
import com.irahuldutta02.nudge.logic.RepeatMode
import com.irahuldutta02.nudge.logic.summarizeGroup
import com.irahuldutta02.nudge.logic.repeatModeOf
import com.irahuldutta02.nudge.logic.minuteOfDay
import com.irahuldutta02.nudge.logic.formatTime
import com.irahuldutta02.nudge.logic.generateGroupAlarms
import com.irahuldutta02.nudge.logic.is24Hour
import com.irahuldutta02.nudge.logic.repeatSummary
import com.irahuldutta02.nudge.logic.validateGeneration
import kotlinx.coroutines.launch

private val INTERVALS = listOf(1, 2, 5, 10, 15, 30, 60)

/** "Create group alarms": N alarms a few minutes apart, sharing one set of options. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupNewScreen(onBack: () -> Unit, onCreated: (Long) -> Unit, onPickExisting: () -> Unit) {
  val ctx = LocalContext.current
  val scope = rememberCoroutineScope()
  var name by remember { mutableStateOf("") }
  var count by remember { mutableStateOf(4) }
  var interval by remember { mutableStateOf(10) }
  var options by remember {
    mutableStateOf(newAlarm(Prefs.getInt(ctx, "default_snooze", 10), null).copy(hour = 6, minute = 0, days = 31))
  }
  var mode by remember { mutableStateOf(RepeatMode.WEEK) }
  var saving by remember { mutableStateOf(false) }
  var showTime by remember { mutableStateOf(false) }
  var nameError by remember { mutableStateOf(false) }
  val start = remember { options }
  val leave = discardGuard(name.isNotEmpty() || count != 4 || interval != 10 || options != start, onBack)

  val problem = validateGeneration(count, interval)
  val preview = if (problem != null) emptyList() else
    generateGroupAlarms(options.hour, options.minute, count, interval, "", options)

  fun create() {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) {
      nameError = true
      AlarmRepository.notify("Give the group a name first")
      return
    }
    if (mode == RepeatMode.DATES && options.dates.isEmpty()) {
      AlarmRepository.notify("Add at least one date")
      return
    }
    saving = true
    scope.launch {
      val alarms = generateGroupAlarms(options.hour, options.minute, count, interval, trimmed, options.copy(label = ""))
      val id = AlarmRepository.run(ctx, "Could not create the group") {
        AlarmStore.createGroupWithAlarms(it, AlarmGroup(name = trimmed, enabled = true), alarms)
      }
      if (id != null) {
        AlarmRepository.notify("$trimmed created with ${alarms.size} ${if (alarms.size == 1) "alarm" else "alarms"}")
        onCreated(id)
      } else saving = false
    }
  }

  StackScreen(
    title = "New alarm group",
    onBack = leave,
    close = true,
    actionLabel = "Create",
    actionEnabled = !saving && problem == null,
    onAction = ::create,
  ) {
    Column(
      Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      NameField(name, nameError) { name = it; nameError = false }

      Section("Schedule") {
        ValueRow("First alarm", formatTime(ctx, options.hour, options.minute)) { showTime = true }
        Stepper("Number of alarms", count, 1, MAX_GROUP_ALARMS) { count = it }
        Cell {
          Text("Minutes between alarms", style = MaterialTheme.typography.bodyLarge)
          Segmented(INTERVALS, interval, { it.toString() }) { interval = it }
        }
        Cell {
        if (problem != null) {
          Text(problem, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        } else {
          Text(
            "${preview.size} ${if (preview.size == 1) "alarm rings at" else "alarms ring at"}",
            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          TimeChips(preview.map { formatTime(ctx, it.hour, it.minute) })
        }
        }
      }

      AlarmOptions(options, mode, onMode = { mode = it }, onChange = { options = it })

      TextButton(onClick = onPickExisting, modifier = Modifier.fillMaxWidth()) { Text("Group existing alarms instead") }
    }
  }

  if (showTime) {
    TimeDialog(options.hour, options.minute, is24Hour(ctx), onDismiss = { showTime = false }) { h, m ->
      showTime = false
      options = options.copy(hour = h, minute = m)
    }
  }
}

/** The alarms that are not in any group. */
fun ungrouped(state: AlarmsState) = state.alarms.filter { a -> state.groups.none { it.id == a.alarm.groupId } }

/** "Group alarms": pick alarms you already have and put them in a new group. */
@Composable
fun GroupPickScreen(state: AlarmsState, onBack: () -> Unit, onCreated: (Long) -> Unit, onAddAlarm: () -> Unit) {
  val ctx = LocalContext.current
  val scope = rememberCoroutineScope()
  var name by remember { mutableStateOf("") }
  var selected by remember { mutableStateOf(listOf<Long>()) }
  val free = ungrouped(state)
  var saving by remember { mutableStateOf(false) }

  fun create() {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) {
      AlarmRepository.show("Name the group", "Give the group a name, like \u201CGym days\u201D.")
      return
    }
    saving = true
    scope.launch {
      val id = AlarmRepository.run(ctx, "Could not create the group") {
        val gid = AlarmStore.saveGroup(it, AlarmGroup(name = trimmed, enabled = true))
        AlarmStore.assign(it, selected, gid)
        gid
      }
      if (id != null) onCreated(id) else saving = false
    }
  }

  StackScreen(
    title = "Group alarms",
    onBack = onBack,
    close = true,
    actionLabel = "Create",
    actionEnabled = !saving && selected.isNotEmpty(),
    onAction = ::create,
  ) {
    when {
      state.loading -> LoadingState()
      state.error != null -> ErrorState(state.error)
      free.isEmpty() -> MessageState(
        Icons.Rounded.AlarmAdd, "No alarms to group", "Alarms that are not in a group yet show up here.", "Add alarm", onAddAlarm,
      )
      else -> LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              shape = RoundedCornerShape(16.dp),
              value = name, onValueChange = { name = it.take(40) }, label = { Text("Group name") },
              singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Hint("Choose the alarms to put in this group. Alarms already in a group are not listed.", Modifier.padding(horizontal = 16.dp))
          }
        }
        items(free, key = { it.alarm.id }) { item ->
          val a = item.alarm
          val on = a.id in selected
          Card(
            shape = CardShape,
            colors = CardDefaults.cardColors(
              containerColor = if (on) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            ),
          ) {
            Row(
              Modifier.fillMaxWidth()
                .toggleable(value = on, role = Role.Checkbox) { selected = if (on) selected - a.id else selected + a.id }
                .padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Checkbox(checked = on, onCheckedChange = null)
              Column(Modifier.weight(1f)) {
                TimeText(formatTime(ctx, a.hour, a.minute), 24.sp, MaterialTheme.colorScheme.onSurface)
                Text(
                  "${a.label.ifEmpty { "Alarm" }}  ·  ${repeatSummary(a)}",
                  style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}


/** A group's settings, laid out like "Create group alarms": name, schedule and the options every alarm shares. */
@Composable
fun GroupDetailScreen(state: AlarmsState, groupId: Long, onBack: () -> Unit) {
  val group = state.groups.firstOrNull { it.id == groupId }
  if (state.loading || state.error != null || group == null) {
    StackScreen(title = "Group settings", onBack = onBack, close = true) {
      when {
        state.loading -> LoadingState()
        state.error != null -> ErrorState(state.error)
        else -> ErrorState("It may have been deleted.", title = "Group not found")
      }
    }
    return
  }
  GroupSettingsScreen(state, group, onBack)
}

@Composable
private fun GroupSettingsScreen(state: AlarmsState, group: AlarmGroup, onBack: () -> Unit) {
  val ctx = LocalContext.current
  val scope = rememberCoroutineScope()
  val members = remember(state.alarms, group.id) { state.alarms.filter { it.alarm.groupId == group.id }.map { it.alarm }.sortedBy { it.minuteOfDay } }
  val summary = remember(group.id) { summarizeGroup(members) }
  val template = members.firstOrNull() ?: newAlarm(Prefs.getInt(ctx, "default_snooze", 10), group.id)
  val startCount = summary?.count ?: 1
  val startGap = summary?.gapMinutes ?: 10
  val startHour = template.hour
  val startMinute = template.minute

  var name by remember(group.id) { mutableStateOf(group.name) }
  var count by remember(group.id) { mutableStateOf(startCount) }
  var interval by remember(group.id) { mutableStateOf(startGap) }
  var options by remember(group.id) { mutableStateOf(template) }
  var mode by remember(group.id) { mutableStateOf(repeatModeOf(template)) }
  var saving by remember { mutableStateOf(false) }
  var showTime by remember { mutableStateOf(false) }
  var confirmDelete by remember { mutableStateOf(false) }
  var nameError by remember { mutableStateOf(false) }
  val on = if (members.isNotEmpty()) members.any { it.enabled } else group.enabled

  val problem = validateGeneration(count, interval)
  val scheduleChanged = count != startCount || interval != startGap || options.hour != startHour || options.minute != startMinute

  // Switching the group on or off applies at once, so it is left out of what counts as unsaved.
  val leave = discardGuard(name != group.name || scheduleChanged || options.copy(enabled = template.enabled) != template, onBack)

  fun save() {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) {
      nameError = true
      AlarmRepository.notify("Give the group a name first")
      return
    }
    if (mode == RepeatMode.DATES && options.dates.isEmpty()) {
      AlarmRepository.notify("Add at least one date")
      return
    }
    saving = true
    scope.launch {
      val regenerated = if (scheduleChanged) generateGroupAlarms(options.hour, options.minute, count, interval, trimmed, options.copy(label = "")) else null
      val ok = AlarmRepository.run(ctx, "Could not save the group") {
        AlarmStore.updateGroupSettings(it, group.copy(name = trimmed), options, regenerated)
      }
      if (ok != null) {
        AlarmRepository.notify("Group saved")
        onBack()
      } else saving = false
    }
  }

  StackScreen(
    title = "Group settings",
    onBack = leave,
    close = true,
    actions = { IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.Delete, "Delete group") } },
    actionLabel = "Save",
    actionEnabled = !saving && problem == null,
    onAction = ::save,
  ) {
    Column(
      Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      NameField(name, nameError) { name = it; nameError = false }

      Section(null) {
        SwitchRow("Group on", "Applies right away to every alarm in it", on) { v ->
          scope.launch { AlarmRepository.run(ctx) { AlarmStore.setGroupEnabled(it, group.id, v) } }
        }
      }

      Section(
        "Schedule",
        footer = if (scheduleChanged) "Saving replaces this group's alarms with the new schedule." else null,
      ) {
        ValueRow("First alarm", formatTime(ctx, options.hour, options.minute)) { showTime = true }
        Stepper("Number of alarms", count, 1, MAX_GROUP_ALARMS) { count = it }
        Cell {
          Text("Minutes between alarms", style = MaterialTheme.typography.bodyLarge)
          Segmented(INTERVALS, interval, { it.toString() }) { interval = it }
        }
        Cell {
        if (problem != null) {
          Text(problem, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        } else {
          val times = generateGroupAlarms(options.hour, options.minute, count, interval, "", options).map { formatTime(ctx, it.hour, it.minute) }
          Text(
            "${times.size} ${if (times.size == 1) "alarm rings at" else "alarms ring at"}",
            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          TimeChips(times)
        }
        }
      }

      AlarmOptions(options, mode, onMode = { mode = it }, onChange = { options = it })
    }
  }

  if (showTime) {
    TimeDialog(options.hour, options.minute, is24Hour(ctx), onDismiss = { showTime = false }) { h, m ->
      showTime = false
      options = options.copy(hour = h, minute = m)
    }
  }
  if (confirmDelete) {
    fun delete(alarmsToo: Boolean) {
      confirmDelete = false
      scope.launch {
        if (AlarmRepository.run(ctx) { AlarmStore.deleteGroup(it, group.id, alarmsToo) } != null) onBack()
      }
    }
    val n = "${members.size} ${if (members.size == 1) "alarm" else "alarms"}"
    ActionSheet("Delete ${group.name}?", "The group has $n.", onDismiss = { confirmDelete = false }) {
      SheetAction(Icons.Outlined.LayersClear, "Ungroup", "Remove the group and keep its alarms") { delete(false) }
      SheetAction(Icons.Outlined.Delete, "Delete group and alarms", "This cannot be undone", danger = true) { delete(true) }
    }
  }
}

@Composable
private fun NameField(name: String, error: Boolean, onChange: (String) -> Unit) {
  OutlinedTextField(
    shape = RoundedCornerShape(16.dp),
    value = name, onValueChange = { onChange(it.take(40)) },
    label = { Text("Group name") }, placeholder = { Text("Wake up") },
    isError = error,
    supportingText = if (error) { { Text("A name is needed") } } else null,
    singleLine = true, modifier = Modifier.fillMaxWidth(),
  )
}

/** The times a group rings at, as an even grid of equal-width chips: easy to scan and compare. */
@Composable
private fun TimeChips(times: List<String>) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    for (row in times.chunked(3)) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        for (t in row) {
          Surface(
            shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.weight(1f),
          ) {
            Row(
              Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(Icons.Rounded.Alarm, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
              Spacer(Modifier.width(6.dp))
              Text(t, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer, maxLines = 1)
            }
          }
        }
        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
      }
    }
  }
}
