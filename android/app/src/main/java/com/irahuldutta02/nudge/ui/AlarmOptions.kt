package com.irahuldutta02.nudge.ui

import androidx.compose.foundation.layout.heightIn
import java.time.LocalDateTime
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.SwipeRight
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Keyboard
import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.irahuldutta02.nudge.Alarm
import com.irahuldutta02.nudge.logic.DAYS
import com.irahuldutta02.nudge.logic.EVERY_DAY
import com.irahuldutta02.nudge.logic.RepeatMode
import com.irahuldutta02.nudge.logic.SNOOZE_OPTIONS
import com.irahuldutta02.nudge.logic.WEEKDAYS
import com.irahuldutta02.nudge.logic.WEEKEND
import com.irahuldutta02.nudge.logic.dateKey
import com.irahuldutta02.nudge.logic.parseDateKey
import com.irahuldutta02.nudge.logic.today
import com.irahuldutta02.nudge.logic.withRepeatMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val RING_STYLES = listOf(
  Triple(Alarm.RING_FULL, "Full screen", "Takes over the screen, even when locked"),
  Triple(Alarm.RING_NOTIFICATION, "Notification", "Rings with a heads-up notification"),
  Triple(Alarm.RING_SILENT, "Silent", "Only shows a notification, no sound"),
)

private val DISMISS_ACTIONS = listOf(
  Triple(Alarm.DISMISS_BUTTON, "Button", "Tap Dismiss to stop the alarm"),
  Triple(Alarm.DISMISS_SWIPE, "Swipe", "Slide across the screen to stop it"),
  Triple(Alarm.DISMISS_MATH, "Math problem", "Solve a sum to stop it"),
  Triple(Alarm.DISMISS_TYPING, "Type a sentence", "Type a sentence word for word to stop it"),
)

private val RING_ICONS = mapOf(
  Alarm.RING_FULL to Icons.Rounded.Fullscreen,
  Alarm.RING_NOTIFICATION to Icons.Rounded.NotificationsActive,
  Alarm.RING_SILENT to Icons.Rounded.NotificationsOff,
)

private val DISMISS_ICONS = mapOf(
  Alarm.DISMISS_BUTTON to Icons.Rounded.TouchApp,
  Alarm.DISMISS_SWIPE to Icons.Rounded.SwipeRight,
  Alarm.DISMISS_MATH to Icons.Rounded.Calculate,
  Alarm.DISMISS_TYPING to Icons.Rounded.Keyboard,
)

private val UNIT = mapOf(RepeatMode.DAILY to "day", RepeatMode.WEEK to "week", RepeatMode.MONTHLY to "month", RepeatMode.YEARLY to "year")
private val START_LABEL = mapOf(
  RepeatMode.DAILY to "Starts on",
  RepeatMode.WEEK to "Starts the week of",
  RepeatMode.MONTHLY to "Day of month, starting",
  RepeatMode.YEARLY to "Date, starting",
)

private fun longDate(key: String): String {
  val d = parseDateKey(key)
  val wd = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
  val m = d.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
  return "$wd, $m ${d.dayOfMonth}, ${d.year}"
}

/**
 * The settings shared by the alarm editor and the group generator: repeat, ring style, sound,
 * volume, vibration, Do Not Disturb, how to dismiss, and snooze. [mode] is editor state (it can be
 * "weekly" with no day chosen yet), so the caller holds it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlarmOptions(alarm: Alarm, mode: RepeatMode, onMode: (RepeatMode) -> Unit, onChange: (Alarm) -> Unit) {
  val ctx = LocalContext.current
  var soundTitle by remember { mutableStateOf(Sounds.title(ctx, alarm.soundUri)) }
  var datePicker by remember { mutableStateOf<String?>(null) } // "start" or "end"
  var addingDates by remember { mutableStateOf(false) }
  val anchor = alarm.anchor.ifBlank { dateKey(today()) }

  val soundPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
    if (r.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
    val uri = r.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
      ?: return@rememberLauncherForActivityResult
    // The system default alarm is stored as null so it follows the user's setting.
    val isDefault = uri == RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    val stored = if (isDefault) null else uri.toString()
    onChange(alarm.copy(soundUri = stored))
    soundTitle = Sounds.title(ctx, stored)
  }

  Section("Repeat") {
    Cell {
      TileGrid(RepeatMode.entries.map { Tile(it, if (it == RepeatMode.DATES) "Dates" else it.label) }, mode, 3) { m ->
        onMode(m)
        onChange(withRepeatMode(alarm, m))
      }
      if (mode == RepeatMode.ONCE) Hint("Rings at the next occurrence of this time, then switches off.")
    }
    if (mode == RepeatMode.WEEK) {
      Cell {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          for (d in DAYS) {
            DayCircle(d.short, d.name, alarm.days and d.bit != 0) {
              onChange(alarm.copy(days = if (alarm.days and d.bit != 0) alarm.days and d.bit.inv() else alarm.days or d.bit))
            }
          }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          for ((label, mask) in listOf("Weekdays" to WEEKDAYS, "Weekends" to WEEKEND, "Every day" to EVERY_DAY)) {
            Chip(label, alarm.days == mask) { onChange(alarm.copy(days = if (alarm.days == mask) 0 else mask)) }
          }
        }
        if (alarm.days == 0) Hint("No days selected: rings once, then switches off.")
      }
    }
    if (mode == RepeatMode.DAILY || mode == RepeatMode.WEEK || mode == RepeatMode.MONTHLY || mode == RepeatMode.YEARLY) {
      val unit = UNIT.getValue(mode)
      Stepper(
        label = "Repeat every", value = alarm.interval, min = 1, max = 99,
        text = if (alarm.interval == 1) unit else "${alarm.interval} ${unit}s",
      ) { onChange(alarm.copy(interval = it, anchor = anchor)) }
      ValueRow(START_LABEL.getValue(mode), longDate(anchor)) { datePicker = "start" }
      ValueRow("Ends", if (alarm.endDate.isNotEmpty()) longDate(alarm.endDate) else "Never") { datePicker = "end" }
      if (alarm.endDate.isNotEmpty()) Cell { Chip("Never end", false) { onChange(alarm.copy(endDate = "")) } }
    }
    if (mode == RepeatMode.DATES) {
      for (key in alarm.dates.sorted()) DateRow(longDate(key), datePassed(key, alarm)) { onChange(alarm.copy(dates = alarm.dates - key)) }
      Surface(onClick = { addingDates = true }, color = MaterialTheme.colorScheme.surfaceContainer, shape = CellShape, modifier = Modifier.fillMaxWidth()) {
        Row(
          Modifier.heightIn(min = 60.dp).padding(horizontal = 16.dp),
          verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(Icons.Rounded.Add, null, tint = MaterialTheme.colorScheme.primary)
          Text(
            if (alarm.dates.isEmpty()) "Add a date to ring on" else "Add date",
            style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }
  }

  if (addingDates && mode == RepeatMode.DATES) {
    AlertDialog(
      onDismissRequest = { addingDates = false },
      title = { Text("Add dates") },
      text = {
        CalendarPicker(alarm.dates) { key ->
          val dates = alarm.dates
          onChange(alarm.copy(dates = if (key in dates) dates - key else (dates + key).sorted()))
        }
      },
      confirmButton = { TextButton(onClick = { addingDates = false }) { Text("Done") } },
    )
  }

  datePicker?.let { which ->
    val isStart = which == "start"
    DateDialog(
      initial = if (isStart) anchor else alarm.endDate.ifBlank { anchor },
      min = if (isStart) null else parseDateKey(anchor),
      onDismiss = { datePicker = null },
      onConfirm = { key ->
        datePicker = null
        onChange(if (isStart) alarm.copy(anchor = key) else alarm.copy(endDate = if (key < anchor) anchor else key))
      },
    )
  }

  Section("Ring style") {
    Cell {
      TileGrid(RING_STYLES.map { Tile(it.first, it.second, RING_ICONS.getValue(it.first)) }, alarm.ringStyle, 3) {
        onChange(alarm.copy(ringStyle = it))
      }
      Hint(RING_STYLES.first { it.first == alarm.ringStyle }.third)
    }
  }

  if (alarm.ringStyle != Alarm.RING_SILENT) {
    Section("Sound") {
      ValueRow("Alarm sound", soundTitle ?: "Default") {
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
          .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
          .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
          .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
          .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
          .putExtra(
            RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
            alarm.soundUri?.let { Uri.parse(it) } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
          )
        soundPicker.launch(intent)
      }
      SwitchRow("Vibrate", null, alarm.vibrate) { onChange(alarm.copy(vibrate = it)) }
      SwitchRow(
        "Ring in Do Not Disturb",
        if (alarm.ignoreDnd) "Rings even when Do Not Disturb is on" else "Only a quiet notification during Do Not Disturb",
        alarm.ignoreDnd,
      ) { onChange(alarm.copy(ignoreDnd = it)) }
      SwitchRow(
        "Always full volume",
        if (alarm.volume > 0) "Ignores your phone's alarm volume" else "Uses your phone's alarm volume",
        alarm.volume > 0,
      ) { onChange(alarm.copy(volume = if (it) 100 else 0)) }
    }

    Section("Dismiss with") {
      Cell {
        TileGrid(DISMISS_ACTIONS.map { Tile(it.first, it.second, DISMISS_ICONS.getValue(it.first)) }, alarm.dismissAction, 2) {
          onChange(alarm.copy(dismissAction = it))
        }
        Hint(DISMISS_ACTIONS.first { it.first == alarm.dismissAction }.third)
      }
    }

    Section("Snooze", footer = "Always one tap, on the ring screen and in the notification.") {
      Cell {
        Segmented(SNOOZE_OPTIONS, alarm.snoozeMinutes, { if (it == 0) "Off" else "$it min" }) {
          onChange(alarm.copy(snoozeMinutes = it))
        }
      }
    }
  }
}

private fun datePassed(key: String, alarm: Alarm) =
  !parseDateKey(key).atTime(alarm.hour, alarm.minute).isAfter(LocalDateTime.now())

/** One chosen date with a button that removes it. A date that is over is dimmed and says so. */
@Composable
private fun DateRow(date: String, passed: Boolean, onRemove: () -> Unit) {
  val scheme = MaterialTheme.colorScheme
  Surface(color = scheme.surfaceContainer, shape = CellShape, modifier = Modifier.fillMaxWidth()) {
    Row(Modifier.heightIn(min = 56.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
      Text(date, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (passed) scheme.onSurfaceVariant.copy(alpha = 0.7f) else scheme.onSurface)
      if (passed) Text("Passed", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
      IconButton(onClick = onRemove) { Icon(Icons.Rounded.Close, "Remove $date", Modifier.size(20.dp), tint = scheme.onSurfaceVariant) }
    }
  }
}

/** A month grid for picking several calendar dates. Past days and months cannot be picked. */
@Composable
fun CalendarPicker(selected: List<String>, onToggle: (String) -> Unit) {
  val scheme = MaterialTheme.colorScheme
  val todayDate = today()
  var month by remember { mutableStateOf(YearMonth.from(todayDate)) }
  val atCurrent = month <= YearMonth.from(todayDate)
  val lead = month.atDay(1).dayOfWeek.value - 1 // Monday-first
  val days = month.lengthOfMonth()
  val rows = (lead + days + 6) / 7

  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = { month = month.minusMonths(1) }, enabled = !atCurrent) {
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month")
      }
      Text(
        "${month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${month.year}",
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.weight(1f).semantics { contentDescription = "${month.month} ${month.year}" },
      )
      IconButton(onClick = { month = month.plusMonths(1) }) {
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month")
      }
    }
    Row(Modifier.fillMaxWidth()) {
      for (d in DAYS) {
        Text(
          d.short, Modifier.weight(1f), textAlign = TextAlign.Center,
          style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
        )
      }
    }
    for (r in 0 until rows) {
      Row(Modifier.fillMaxWidth()) {
        for (c in 0 until 7) {
          val day = r * 7 + c - lead + 1
          Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
            if (day in 1..days) {
              val date: LocalDate = month.atDay(day)
              val key = dateKey(date)
              val on = key in selected
              val past = date.isBefore(todayDate)
              Surface(
                selected = on,
                onClick = { onToggle(key) },
                enabled = !past,
                shape = CircleShape,
                color = if (on) scheme.primary else Color.Transparent,
                contentColor = if (on) scheme.onPrimary else if (past) scheme.onSurfaceVariant.copy(alpha = 0.4f) else scheme.onSurface,
                border = if (!on && date == todayDate) BorderStroke(1.dp, scheme.outline) else null,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).semantics { contentDescription = longDate(key) },
              ) {
                Box(contentAlignment = Alignment.Center) { Text(day.toString(), style = MaterialTheme.typography.bodyMedium) }
              }
            }
          }
        }
      }
    }
  }
}
