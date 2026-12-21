package com.irahuldutta02.nudge.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.irahuldutta02.nudge.logic.dateKey
import com.irahuldutta02.nudge.logic.parseDateKey
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

val CardShape = RoundedCornerShape(28.dp)
val RowShape = RoundedCornerShape(12.dp)

/** A titled group: a small primary label above one tonal card, as in Android's own settings. */
@Composable
fun Section(
  title: String?,
  modifier: Modifier = Modifier,
  footer: String? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    if (title != null) {
      Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp).semantics { contentDescription = title },
      )
    }
    Card(
      shape = CardShape,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
      Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
    if (footer != null) {
      Text(
        footer,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp),
      )
    }
  }
}

@Composable
fun Hint(text: String, modifier: Modifier = Modifier) {
  Text(text, modifier = modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** A row with a radio button, for one-of-many choices. */
@Composable
fun OptionRow(label: String, subtitle: String?, selected: Boolean, onClick: () -> Unit) {
  Row(
    Modifier.fillMaxWidth().clip(RowShape)
      .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
      .heightIn(min = 56.dp).padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Column(Modifier.weight(1f)) {
      Text(label, style = MaterialTheme.typography.bodyLarge)
      if (subtitle != null) {
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
    RadioButton(selected = selected, onClick = null)
  }
}

/** A row that opens something, with its current value and a chevron. */
@Composable
fun ValueRow(label: String, value: String?, onClick: () -> Unit) {
  Row(
    Modifier.fillMaxWidth().clip(RowShape).selectable(selected = false, role = Role.Button, onClick = onClick)
      .heightIn(min = 56.dp).padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    if (value != null) {
      Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
fun SwitchRow(label: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
  Row(
    Modifier.fillMaxWidth().clip(RowShape)
      .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
      .heightIn(min = 56.dp).padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Column(Modifier.weight(1f)) {
      Text(label, style = MaterialTheme.typography.bodyLarge)
      if (subtitle != null) {
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
    Switch(checked = checked, onCheckedChange = null)
  }
}

/** One-of-many chips that wrap onto several lines. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceChips(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    for (o in options) Chip(label(o), o == selected) { onSelect(o) }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
  // Chips are 32dp tall; without this Material adds a 48dp touch box that leaves big gaps between wrapped rows.
  CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
    FilterChip(
      selected = selected,
      onClick = onClick,
      label = { Text(label) },
      leadingIcon = if (selected) {
        { Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)) }
      } else null,
    )
  }
}

/** A round day toggle, as in the Google Clock weekday picker. */
@Composable
fun DayCircle(label: String, description: String, selected: Boolean, onClick: () -> Unit) {
  val scheme = MaterialTheme.colorScheme
  Surface(
    selected = selected,
    onClick = onClick,
    shape = CircleShape,
    color = if (selected) scheme.primary else scheme.surfaceContainer,
    contentColor = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
    border = if (selected) null else BorderStroke(1.dp, scheme.outline),
    modifier = Modifier.size(40.dp).semantics { contentDescription = description },
  ) {
    Box(contentAlignment = Alignment.Center) { Text(label, style = MaterialTheme.typography.labelLarge) }
  }
}

@Composable
fun Stepper(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
  Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    IconButton(onClick = { onChange((value - 1).coerceAtLeast(min)) }, enabled = value > min) {
      Icon(Icons.Rounded.Remove, "Fewer")
    }
    Text(
      value.toString(),
      style = MaterialTheme.typography.titleMedium,
      textAlign = TextAlign.Center,
      modifier = Modifier.width(36.dp),
    )
    IconButton(onClick = { onChange((value + 1).coerceAtMost(max)) }, enabled = value < max) {
      Icon(Icons.Rounded.Add, "More")
    }
  }
}

@Composable
fun LoadingState() {
  Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun MessageState(icon: ImageVector, title: String, message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null, isError: Boolean = false) {
  val scheme = MaterialTheme.colorScheme
  Column(
    Modifier.fillMaxSize().padding(top = 96.dp, start = 32.dp, end = 32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Surface(
      shape = CircleShape,
      color = if (isError) scheme.surfaceContainerHigh else scheme.secondaryContainer,
      modifier = Modifier.size(80.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(40.dp), tint = if (isError) scheme.error else scheme.onSecondaryContainer)
      }
    }
    Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
    Text(message, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
    if (actionLabel != null && onAction != null) FilledTonalButton(onClick = onAction) { Text(actionLabel) }
  }
}

@Composable
fun ErrorState(message: String, title: String = "Something went wrong", onRetry: (() -> Unit)? = null) =
  MessageState(Icons.Rounded.ErrorOutline, title, message, if (onRetry != null) "Try again" else null, onRetry, isError = true)

// ---- Dialogs --------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(hour: Int, minute: Int, is24Hour: Boolean, onDismiss: () -> Unit, onConfirm: (Int, Int) -> Unit) {
  val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = is24Hour)
  AlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = { TextButton(onClick = { onConfirm(state.hour, state.minute) }) { Text("OK") } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state) } },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(initial: String, min: LocalDate? = null, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
  fun millis(d: LocalDate) = d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
  val selectable = object : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
      min == null || utcTimeMillis >= millis(min)
  }
  val state = rememberDatePickerState(
    initialSelectedDateMillis = millis(parseDateKey(initial)),
    selectableDates = selectable,
  )
  DatePickerDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      TextButton(
        onClick = {
          state.selectedDateMillis?.let { onConfirm(dateKey(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())) }
        },
      ) { Text("OK") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  ) { DatePicker(state) }
}

/** Spacer of a given height, so call sites read as layout. */
@Composable
fun Gap(h: Int) = Spacer(Modifier.height(h.dp))

/** The round theme swatches, shared by Settings and the first-run screens. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ThemePicker(themeId: String, onTheme: (String) -> Unit) {
  val scheme = MaterialTheme.colorScheme
  val themes = com.irahuldutta02.nudge.logic.THEMES
  // Fits however much width the row gets: Settings indents this row, the setup screens do not.
  androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
    val gap = 6.dp
    val size = minOf(40.dp, (maxWidth - gap * (themes.size - 1)) / themes.size)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
      for (t in themes) {
        val picked = t.id == themeId
        Surface(
          onClick = { onTheme(t.id) },
          shape = CircleShape,
          color = Color.Transparent,
          border = androidx.compose.foundation.BorderStroke(2.dp, if (picked) scheme.primary else scheme.outlineVariant),
          modifier = Modifier.size(size).semantics { contentDescription = "${t.name} theme" + if (picked) ", selected" else "" },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Box(
              Modifier.size(size - 12.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(t.swatch))),
              contentAlignment = Alignment.Center,
            ) { if (picked) Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = Color.Black) }
          }
        }
      }
    }
  }
}
