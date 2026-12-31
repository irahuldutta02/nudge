package com.irahuldutta02.nudge.ui

import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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

/** The screens that can be pushed over the alarm list. */
sealed interface Route {
  data class AlarmEdit(val id: Long?, val groupId: Long? = null) : Route
  data object Settings : Route
  data object GroupNew : Route
  data object GroupPick : Route
  data class GroupDetail(val id: Long) : Route
}

private class Tab(val title: String, val on: ImageVector, val off: ImageVector)

private val TABS = listOf(
  Tab("Alarms", Icons.Filled.Alarm, Icons.Outlined.Alarm),
  Tab("Timer", Icons.Filled.HourglassBottom, Icons.Outlined.HourglassEmpty),
  Tab("Stopwatch", Icons.Filled.Timer, Icons.Outlined.Timer),
  Tab("Pomodoro", Icons.Filled.SelfImprovement, Icons.Outlined.SelfImprovement),
)
private const val POMODORO_TAB = 3

/** The tab a tapped notification asks for. Whatever is open is closed to show it. */
val wantedTab = MutableStateFlow<Int?>(null)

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
      PermissionGate(permissions) {
        Main(permissions, themeId, mode, onTheme = onTheme, onMode = onMode)
      }
    }
    message?.let { m ->
      AlertDialog(
        onDismissRequest = { AlarmRepository.dismissMessage() },
        title = { Text(m.title) },
        text = { Text(m.text) },
        icon = { Icon(Icons.Outlined.Info, null) },
        confirmButton = { TextButton(onClick = { AlarmRepository.dismissMessage() }) { Text("Got it") } },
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
  val stack = remember { mutableStateListOf<Route>() }
  val top = stack.lastOrNull()
  var tab by rememberSaveable { mutableStateOf(0) }
  var editingPlan by remember { mutableStateOf(false) }
  val wanted by wantedTab.collectAsState()
  LaunchedEffect(wanted) {
    wanted?.let {
      stack.clear()
      tab = it.coerceIn(TABS.indices)
      wantedTab.value = null
    }
  }
  val snooze = Prefs.getInt(ctx, "default_snooze", 10)
  val snackbar = remember { SnackbarHostState() }
  val snackbarScope = rememberCoroutineScope()
  val notice by AlarmRepository.notice.collectAsState()
  LaunchedEffect(notice) {
    notice?.let {
      AlarmRepository.noticeShown(it)
      snackbarScope.launch {
        snackbar.currentSnackbarData?.dismiss()
        val result = snackbar.showSnackbar(it.text, it.action, duration = SnackbarDuration.Short)
        if (result == SnackbarResult.ActionPerformed) it.onAction()
      }
    }
  }

  LaunchedEffect(Unit) { AlarmRepository.refresh(ctx) }
  BackHandler(enabled = stack.isNotEmpty()) { stack.removeAt(stack.lastIndex) }

  fun push(r: Route) { stack.add(r) }
  fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
  fun replaceTop(r: Route) { pop(); push(r) }

  Box(Modifier.fillMaxSize()) {
  // Screens slide in over the list and back out, the way Android moves between pages.
  AnimatedContent(
    targetState = stack.size to top,
    transitionSpec = {
      val dir = if (targetState.first >= initialState.first) 1 else -1
      (slideInHorizontally(tween(300)) { dir * it / 5 } + fadeIn(tween(220, delayMillis = 60))) togetherWith
        (slideOutHorizontally(tween(300)) { -dir * it / 5 } + fadeOut(tween(90)))
    },
    contentKey = { it },
    label = "screen",
  ) { (_, screen) ->
  when (screen) {
    null -> Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      topBar = {
        TopAppBar(
          title = { Text(TABS[tab].title, style = MaterialTheme.typography.headlineMedium) },
          actions = {
            if (tab == POMODORO_TAB) IconButton(onClick = { editingPlan = true }) { Icon(Icons.Rounded.Tune, "Pomodoro lengths") }
            IconButton(onClick = { push(Route.Settings) }) { Icon(Icons.Outlined.Settings, "Settings") }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
      },
      bottomBar = {
        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
          for ((i, t) in TABS.withIndex()) {
            NavigationBarItem(
              selected = tab == i, onClick = { tab = i },
              icon = { Icon(if (tab == i) t.on else t.off, null) },
              label = { Text(t.title, maxLines = 1) },
            )
          }
        }
      },
    ) { padding ->
      Box(Modifier.padding(padding)) {
        AnimatedContent(tab, transitionSpec = { fadeIn(tween(200, delayMillis = 60)) togetherWith fadeOut(tween(90)) }, label = "tab") {
          when (it) {
            0 -> AlarmsScreen(
              state = state,
              bottomInset = 0.dp,
              onRetry = { snackbarScope.launch { AlarmRepository.refresh(ctx) } },
              onOpenAlarm = { push(Route.AlarmEdit(it)) },
              onAddAlarm = { push(Route.AlarmEdit(null)) },
              onAddGroup = { push(Route.GroupNew) },
              onGroupExisting = { push(Route.GroupPick) },
              onManageGroup = { push(Route.GroupDetail(it)) },
            )
            1 -> TimerScreen()
            2 -> StopwatchScreen()
            else -> PomodoroScreen(editingPlan) { editingPlan = false }
          }
        }
      }
    }
    Route.Settings -> StackScreen(title = "Settings", onBack = ::pop) {
      SettingsScreen(permissions, themeId, mode, onTheme, onMode, PaddingValues())
    }
    is Route.AlarmEdit -> {
      val existing = screen.id?.let { id -> state.alarms.firstOrNull { it.alarm.id == id }?.alarm }
      if (screen.id != null && existing == null && !state.loading) {
        ErrorState("It may have been deleted.", "Alarm not found") { pop() }
      } else if (screen.id == null || existing != null) {
        val initial: Alarm = existing ?: newAlarm(snooze, screen.groupId)
        // Keyed so the form restarts for a different alarm.
        androidx.compose.runtime.key(screen.id ?: -1L) {
          AlarmEditorScreen(initial, screen.id == null, state.groups, onDone = ::pop)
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
    is Route.GroupDetail -> GroupDetailScreen(state, screen.id, onBack = ::pop)
  }
  }

  SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = if (top == null) (if (tab == 0) 156.dp else 88.dp) else 84.dp)) {
    Snackbar(it, shape = RowShape)
  }
  }

  // Here, so a shared file is offered on whatever screen is open. An open editor is closed by an import.
  ImportDialogs(onImported = { stack.clear() })
}
