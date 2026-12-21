package com.irahuldutta02.nudge.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.irahuldutta02.nudge.Alarm
import com.irahuldutta02.nudge.AlarmRepository
import com.irahuldutta02.nudge.Prefs
import com.irahuldutta02.nudge.SystemPalette
import com.irahuldutta02.nudge.logic.Mode
import com.irahuldutta02.nudge.logic.palettesFor
import com.irahuldutta02.nudge.logic.palettesFromSystem
import com.irahuldutta02.nudge.logic.pickScheme
import com.irahuldutta02.nudge.logic.ringColors

/** The screens that can be pushed over the tabs. */
sealed interface Route {
  data class AlarmEdit(val id: Long?, val groupId: Long? = null) : Route
  data object GroupNew : Route
  data object GroupPick : Route
  data class GroupDetail(val id: Long) : Route
}

private const val THEME_KEY = "theme_id"
private const val MODE_KEY = "theme_mode"

private fun themeIdOf(ctx: Context): String =
  ctx.getSharedPreferences("nudge_prefs", Context.MODE_PRIVATE).getString(THEME_KEY, "system") ?: "system"

@Composable
fun NudgeApp() {
  val ctx = LocalContext.current
  var themeId by remember { mutableStateOf(themeIdOf(ctx)) }
  var mode by remember { mutableStateOf(Mode.of(Prefs.getInt(ctx, MODE_KEY, 0))) }
  val systemPalettes = remember { palettesFromSystem(SystemPalette.read(ctx)) }
  val palette = pickScheme(palettesFor(themeId, systemPalettes), mode, isSystemInDarkTheme())

  // The ring screen is plain Android views, so it reads the chosen colors from settings.
  LaunchedEffect(palette) {
    val e = ctx.getSharedPreferences("nudge_prefs", Context.MODE_PRIVATE).edit()
    for ((k, v) in ringColors(palette)) e.putInt(k, v)
    e.apply()
  }

  NudgeTheme(palette) {
    val permissions = rememberPermissions()
    val message by AlarmRepository.message.collectAsState()
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
      val onTheme: (String) -> Unit = { themeId = it; ctx.getSharedPreferences("nudge_prefs", Context.MODE_PRIVATE).edit().putString(THEME_KEY, it).apply() }
      val onMode: (Mode) -> Unit = { mode = it; Prefs.setInt(ctx, MODE_KEY, it.id) }
      PermissionGate(permissions, themeId, mode, onTheme, onMode) {
        Main(permissions, themeId, mode, onTheme = onTheme, onMode = onMode)
      }
    }
    message?.let { m ->
      AlertDialog(
        onDismissRequest = { AlarmRepository.dismissMessage() },
        title = { Text(m.title) },
        text = { Text(m.text) },
        confirmButton = { TextButton(onClick = { AlarmRepository.dismissMessage() }) { Text("OK") } },
      )
    }
  }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun Main(
  permissions: PermissionsController,
  themeId: String,
  mode: Mode,
  onTheme: (String) -> Unit,
  onMode: (Mode) -> Unit,
) {
  val ctx = LocalContext.current
  val state by AlarmRepository.state.collectAsState()
  var tab by remember { mutableStateOf(0) }
  val stack = remember { mutableStateListOf<Route>() }
  val top = stack.lastOrNull()
  val snooze = Prefs.getInt(ctx, "default_snooze", 10)

  LaunchedEffect(Unit) { AlarmRepository.refresh(ctx) }
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {}
  BackHandler(enabled = stack.isNotEmpty()) { stack.removeAt(stack.lastIndex) }

  fun push(r: Route) { stack.add(r) }
  fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
  fun replaceTop(r: Route) { pop(); push(r) }

  when (top) {
    null -> Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      topBar = {
        androidx.compose.material3.TopAppBar(
          title = { Text(if (tab == 0) "Alarms" else "Settings") },
          colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
      },
      bottomBar = {
        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
          NavigationBarItem(
            selected = tab == 0, onClick = { tab = 0 },
            icon = { Icon(if (tab == 0) Icons.Filled.Alarm else Icons.Outlined.Alarm, null) },
            label = { Text("Alarms") },
          )
          NavigationBarItem(
            selected = tab == 1, onClick = { tab = 1 },
            icon = { Icon(if (tab == 1) Icons.Filled.Settings else Icons.Outlined.Settings, null) },
            label = { Text("Settings") },
          )
        }
      },
    ) { padding ->
      Box(Modifier.padding(padding)) {
        if (tab == 0) {
          AlarmsScreen(
            state = state,
            onRetry = { },
            onOpenAlarm = { push(Route.AlarmEdit(it)) },
            onAddAlarm = { push(Route.AlarmEdit(null)) },
            onAddGroup = { push(Route.GroupNew) },
            onManageGroup = { push(Route.GroupDetail(it)) },
          )
        } else {
          SettingsScreen(permissions, themeId, mode, onTheme, onMode, androidx.compose.foundation.layout.PaddingValues())
        }
      }
    }
    is Route.AlarmEdit -> {
      val existing = top.id?.let { id -> state.alarms.firstOrNull { it.alarm.id == id }?.alarm }
      if (top.id != null && existing == null && !state.loading) {
        ErrorState("It may have been deleted.", "Alarm not found") { pop() }
      } else if (top.id == null || existing != null) {
        val initial: Alarm = existing ?: newAlarm(snooze, top.groupId)
        // Keyed so the form restarts for a different alarm.
        androidx.compose.runtime.key(top.id ?: -1L) {
          AlarmEditorScreen(initial, top.id == null, state.groups, onDone = ::pop)
        }
      }
    }
    Route.GroupNew -> GroupNewScreen(
      onBack = ::pop,
      onCreated = { pop() },
      onPickExisting = { replaceTop(Route.GroupPick) },
    )
    Route.GroupPick -> GroupPickScreen(
      state, onBack = ::pop,
      onCreated = { pop() },
      onAddAlarm = { replaceTop(Route.AlarmEdit(null)) },
    )
    is Route.GroupDetail -> GroupDetailScreen(state, top.id, onBack = ::pop)
  }
}
