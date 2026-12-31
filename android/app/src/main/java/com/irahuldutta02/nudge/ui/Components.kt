package com.irahuldutta02.nudge.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.irahuldutta02.nudge.SystemPalette
import com.irahuldutta02.nudge.logic.THEMES
import com.irahuldutta02.nudge.logic.hexToArgb
import com.irahuldutta02.nudge.logic.palettesFor
import com.irahuldutta02.nudge.logic.palettesFromSystem
import com.irahuldutta02.nudge.logic.splitTime
import kotlinx.coroutines.delay
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.ui.semantics.role
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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

val CardShape = RoundedCornerShape(24.dp)
val RowShape = RoundedCornerShape(12.dp)
val CellShape = RoundedCornerShape(6.dp)

/**
 * A titled group of cells: a small primary label above rows that sit a hair apart and share rounded
 * outer corners, as in Android's own settings. Put anything that is not a row in a [Cell].
 */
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
    Column(Modifier.fillMaxWidth().clip(CardShape), verticalArrangement = Arrangement.spacedBy(2.dp), content = content)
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

/** One block of a [Section] for content that is not a ready-made row. */
@Composable
fun Cell(content: @Composable ColumnScope.() -> Unit) {
  Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = CellShape, modifier = Modifier.fillMaxWidth()) {
    Column(Modifier.animateContentSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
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
  val scheme = MaterialTheme.colorScheme
  Surface(onClick = onClick, color = scheme.surfaceContainer, shape = CellShape, modifier = Modifier.fillMaxWidth()) {
    Row(
      Modifier.heightIn(min = 60.dp).padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
      if (value != null) {
        Text(
          value, style = MaterialTheme.typography.labelLarge, color = scheme.primary, textAlign = TextAlign.End,
          maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
      }
      Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = scheme.onSurfaceVariant)
    }
  }
}

@Composable
fun SwitchRow(label: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
  val haptics = LocalHapticFeedback.current
  val scheme = MaterialTheme.colorScheme
  Surface(
    checked = checked, onCheckedChange = { haptics.toggle(it); onChange(it) },
    color = scheme.surfaceContainer, contentColor = scheme.onSurface, shape = CellShape,
    modifier = Modifier.fillMaxWidth().semantics { role = Role.Switch },
  ) {
    Row(
      Modifier.heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(Modifier.weight(1f)) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
      }
      Switch(checked = checked, onCheckedChange = null, thumbContent = checkThumb(checked))
    }
  }
}

/** The check in a switch's thumb while it is on. */
private fun checkThumb(on: Boolean): (@Composable () -> Unit)? =
  if (on) { { Icon(Icons.Rounded.Check, null, Modifier.size(SwitchDefaults.IconSize)) } } else null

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

/** A number between tonal minus and plus buttons. [text] is how the value reads, such as "2 weeks". */
@Composable
fun Stepper(label: String, value: Int, min: Int, max: Int, text: String = value.toString(), onChange: (Int) -> Unit) {
  val haptics = LocalHapticFeedback.current
  fun step(to: Int) {
    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    onChange(to)
  }
  Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = CellShape, modifier = Modifier.fillMaxWidth()) {
    Row(Modifier.heightIn(min = 60.dp).padding(start = 16.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
      Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
      FilledTonalIconButton(onClick = { step(value - 1) }, enabled = value > min, modifier = Modifier.size(36.dp)) {
        Icon(Icons.Rounded.Remove, "Fewer", Modifier.size(20.dp))
      }
      Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 48.dp).padding(horizontal = 8.dp))
      FilledTonalIconButton(onClick = { step(value + 1) }, enabled = value < max, modifier = Modifier.size(36.dp)) {
        Icon(Icons.Rounded.Add, "More", Modifier.size(20.dp))
      }
    }
  }
}

/** A clock time with a small AM or PM on the same baseline. Digits keep one width, so times line up. */
@Composable
fun TimeText(time: String, size: TextUnit, color: Color, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.Normal) {
  val (clock, period) = splitTime(time)
  Row(modifier) {
    Text(
      clock, Modifier.alignByBaseline(), color = color, maxLines = 1,
      style = TextStyle(fontSize = size, fontWeight = weight, letterSpacing = (-0.02).em, fontFeatureSettings = "tnum"),
    )
    if (period.isNotEmpty()) {
      Text(
        period, Modifier.alignByBaseline().padding(start = size.value.dp * 0.1f), color = color.copy(alpha = 0.75f),
        style = TextStyle(fontSize = maxOf(size.value * 0.36f, 12f).sp, fontWeight = FontWeight.Medium),
      )
    }
  }
}

/** The current time, moving on each minute while the screen is visible. */
@Composable
fun rememberNow(): Long {
  var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
  val owner = LocalLifecycleOwner.current
  LaunchedEffect(owner) {
    owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
      while (true) {
        now = System.currentTimeMillis()
        delay(60_000 - now % 60_000 + 20)
      }
    }
  }
  return now
}

/** The soft diagonal wash behind the two hero cards. */
@Composable
fun heroBrush(): Brush {
  val s = MaterialTheme.colorScheme
  return Brush.linearGradient(listOf(s.primaryContainer, lerp(s.primaryContainer, s.primary, 0.28f)))
}

/** A small analog clock set to [hour]:[minute]. */
@Composable
fun ClockDial(hour: Int, minute: Int, modifier: Modifier = Modifier) {
  val scheme = MaterialTheme.colorScheme
  val hourAngle by animateFloatAsState((hour % 12 + minute / 60f) * 30f, spring(stiffness = Spring.StiffnessLow), label = "hour")
  val minuteAngle by animateFloatAsState(minute * 6f, spring(stiffness = Spring.StiffnessLow), label = "minute")
  Canvas(modifier) {
    val r = size.minDimension / 2
    drawCircle(scheme.surfaceContainer.copy(alpha = 0.55f), r)
    for (i in 0 until 12) {
      rotate(i * 30f) {
        val major = i % 3 == 0
        drawLine(
          scheme.onPrimaryContainer.copy(alpha = if (major) 0.7f else 0.25f),
          Offset(center.x, center.y - r * 0.86f), Offset(center.x, center.y - r * if (major) 0.72f else 0.78f), r * 0.05f, StrokeCap.Round,
        )
      }
    }
    rotate(hourAngle) { drawLine(scheme.onPrimaryContainer, center, Offset(center.x, center.y - r * 0.4f), r * 0.12f, StrokeCap.Round) }
    rotate(minuteAngle) { drawLine(scheme.primary, center, Offset(center.x, center.y - r * 0.6f), r * 0.08f, StrokeCap.Round) }
    drawCircle(scheme.primary, r * 0.09f)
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

/** The themes as round previews of their real colors, like Android's wallpaper colors page. */
@Composable
fun ThemePicker(themeId: String, onTheme: (String) -> Unit) {
  val ctx = LocalContext.current
  val scheme = MaterialTheme.colorScheme
  val dark = scheme.background.luminance() < 0.5f
  val system = remember { palettesFromSystem(SystemPalette.read(ctx)) }
  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    for (t in THEMES) {
      val picked = t.id == themeId
      val p = palettesFor(t.id, system).let { if (dark) it.dark else it.light }
      val (top, left, right) = remember(p) { listOf(p.primary, p.secondaryContainer, p.primaryContainer).map { Color(hexToArgb(it)) } }
      Surface(
        selected = picked,
        onClick = { onTheme(t.id) },
        shape = CircleShape,
        color = Color.Transparent,
        border = if (picked) BorderStroke(2.dp, scheme.primary) else null,
        modifier = Modifier.weight(1f, fill = false).widthIn(max = 46.dp).aspectRatio(1f).semantics { contentDescription = "${t.name} theme" },
      ) {
        Box(Modifier.padding(5.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
          Canvas(Modifier.fillMaxSize()) {
            drawRect(top, size = Size(size.width, size.height / 2))
            drawRect(left, Offset(0f, size.height / 2), Size(size.width / 2, size.height / 2))
            drawRect(right, Offset(size.width / 2, size.height / 2), Size(size.width / 2, size.height / 2))
          }
          if (picked) {
            Surface(shape = CircleShape, color = scheme.primary, contentColor = scheme.onPrimary, modifier = Modifier.size(20.dp)) {
              Icon(Icons.Rounded.Check, null, Modifier.padding(3.dp))
            }
          }
        }
      }
    }
  }
}

/** The tick the system gives a switch. */
fun HapticFeedback.toggle(on: Boolean) =
  performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)

/** A switch with a check in the thumb when on, and haptics. */
@Composable
fun NudgeSwitch(checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
  val haptics = LocalHapticFeedback.current
  Switch(
    checked = checked,
    onCheckedChange = { haptics.toggle(it); onChange(it) },
    modifier = modifier,
    thumbContent = checkThumb(checked),
  )
}

/** A few short, exclusive choices in one connected row. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
  SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
    options.forEachIndexed { i, o ->
      SegmentedButton(
        selected = o == selected,
        onClick = { onSelect(o) },
        shape = SegmentedButtonDefaults.itemShape(i, options.size),
        icon = {},
        label = { Text(label(o), maxLines = 1) },
      )
    }
  }
}

data class Tile<T>(val value: T, val label: String, val icon: ImageVector? = null)

/** Exclusive choices as equal tiles in a grid, so nothing wraps onto a ragged second line. */
@Composable
fun <T> TileGrid(tiles: List<Tile<T>>, selected: T, columns: Int, onSelect: (T) -> Unit) {
  val scheme = MaterialTheme.colorScheme
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    for (row in tiles.chunked(columns)) {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (t in row) {
          val on = t.value == selected
          val corner by animateDpAsState(if (on) 24.dp else 14.dp, label = "corner")
          val fill by animateColorAsState(if (on) scheme.primary else scheme.surfaceContainerHigh, label = "fill")
          Surface(
            selected = on,
            onClick = { onSelect(t.value) },
            shape = RoundedCornerShape(corner),
            color = fill,
            contentColor = if (on) scheme.onPrimary else scheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
          ) {
            Column(
              Modifier.heightIn(min = if (t.icon != null) 68.dp else 48.dp).padding(8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
              if (t.icon != null) Icon(t.icon, null, Modifier.size(22.dp))
              Text(t.label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
            }
          }
        }
        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
      }
    }
  }
}

/** A pop-up from the bottom edge, where the thumb already is. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionSheet(title: String, message: String? = null, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
    Column(
      Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 8.dp))
      if (message != null) {
        Text(
          message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 8.dp),
        )
      }
      Gap(4)
      Column(Modifier.clip(CardShape), verticalArrangement = Arrangement.spacedBy(2.dp), content = content)
    }
  }
}

/** One choice in an [ActionSheet]: an icon, what it does, and what happens. */
@Composable
fun SheetAction(icon: ImageVector, title: String, subtitle: String, danger: Boolean = false, onClick: () -> Unit) {
  val scheme = MaterialTheme.colorScheme
  Surface(onClick = onClick, shape = CellShape, color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
      Surface(shape = CircleShape, color = if (danger) scheme.error.copy(alpha = 0.14f) else scheme.secondaryContainer, modifier = Modifier.size(44.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(22.dp), tint = if (danger) scheme.error else scheme.onSecondaryContainer) }
      }
      Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = if (danger) scheme.error else scheme.onSurface)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
      }
    }
  }
}

/** A yes or no question. [danger] colors the confirm button for anything that loses data. */
@Composable
fun ConfirmDialog(
  icon: ImageVector, title: String, message: String, confirm: String,
  dismiss: String = "Cancel", danger: Boolean = true, onConfirm: () -> Unit, onDismiss: () -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(icon, null, tint = if (danger) scheme.error else scheme.primary) },
    title = { Text(title, textAlign = TextAlign.Center) },
    text = { Text(message) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = if (danger) ButtonDefaults.buttonColors(scheme.error, scheme.onError) else ButtonDefaults.buttonColors(),
      ) { Text(confirm) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(dismiss) } },
  )
}

/** Picks one value from a list, as Android's own settings do. Choosing closes it. */
@Composable
fun <T> ChoiceDialog(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, onDismiss: () -> Unit) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(Modifier.verticalScroll(rememberScrollState())) {
        for (o in options) OptionRow(label(o), null, o == selected) { onSelect(o); onDismiss() }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
