package com.irahuldutta02.nudge.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.heightIn
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.ScreenLockPortrait
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.TimerOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.irahuldutta02.nudge.AlarmRepository
import com.irahuldutta02.nudge.AlarmScheduler
import com.irahuldutta02.nudge.Backup
import com.irahuldutta02.nudge.BuildConfig
import com.irahuldutta02.nudge.Prefs
import com.irahuldutta02.nudge.R
import com.irahuldutta02.nudge.logic.Mode
import com.irahuldutta02.nudge.logic.PERMISSIONS
import com.irahuldutta02.nudge.logic.SNOOZE_OPTIONS
import com.irahuldutta02.nudge.logic.THEMES
import com.irahuldutta02.nudge.logic.backupFileName
import com.irahuldutta02.nudge.logic.grantedCount
import com.irahuldutta02.nudge.logic.tipsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val REPO_URL = "https://github.com/irahuldutta02/nudge"
private const val AUTHOR_URL = "https://rahuldutta.in"
private val SILENCE_OPTIONS = listOf(1, 5, 10, 15, 30)

private fun permissionIcon(key: String): ImageVector = when (key) {
  "notifications" -> Icons.Outlined.Notifications
  "exactAlarms" -> Icons.Outlined.AlarmOn
  "fullScreenIntent" -> Icons.Outlined.ScreenLockPortrait
  else -> Icons.Outlined.BatteryChargingFull
}

private fun openLink(ctx: Context, url: String) {
  runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    .onFailure { AlarmRepository.show("Could not open the link", it.message ?: url) }
}

/** A titled settings group: one tonal card whose items are separated by inset dividers. */
@Composable
private fun SettingsGroup(title: String, footer: String? = null, content: @Composable () -> Unit) {
  val scheme = MaterialTheme.colorScheme
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(title, style = MaterialTheme.typography.labelLarge, color = scheme.primary, modifier = Modifier.padding(horizontal = 16.dp))
    Column(Modifier.clip(CardShape), verticalArrangement = Arrangement.spacedBy(2.dp)) { content() }
    if (footer != null) {
      Text(footer, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
    }
  }
}

/** One settings item: a round icon, a title with supporting text, an optional trailing element, and optional content below. */
@Composable
private fun SettingsItem(
  icon: ImageVector?,
  title: String,
  subtitle: String? = null,
  danger: Boolean = false,
  onClick: (() -> Unit)? = null,
  trailing: @Composable (() -> Unit)? = null,
  content: (@Composable () -> Unit)? = null,
) {
  val scheme = MaterialTheme.colorScheme
  val body: @Composable () -> Unit = {
    Column(Modifier.animateContentSize()) {
      Row(
        Modifier.heightIn(min = 68.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        if (icon != null) {
          Surface(shape = CircleShape, color = if (danger) scheme.surfaceContainerHigh else scheme.secondaryContainer, modifier = Modifier.size(40.dp)) {
            Box(contentAlignment = Alignment.Center) {
              Icon(icon, null, Modifier.size(22.dp), tint = if (danger) scheme.error else scheme.onSecondaryContainer)
            }
          }
        }
        Column(Modifier.weight(1f)) {
          Text(title, style = MaterialTheme.typography.bodyLarge)
          if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
        trailing?.invoke()
      }
      if (content != null) Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
  }
  if (onClick != null) Surface(onClick = onClick, shape = CellShape, color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth(), content = body)
  else Surface(shape = CellShape, color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth(), content = body)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  permissions: PermissionsController,
  themeId: String,
  mode: Mode,
  onTheme: (String) -> Unit,
  onMode: (Mode) -> Unit,
  contentPadding: PaddingValues,
) {
  val ctx = LocalContext.current
  val scope = rememberCoroutineScope()
  val scheme = MaterialTheme.colorScheme
  var snooze by remember { mutableStateOf(Prefs.getInt(ctx, "default_snooze", 10)) }
  var silence by remember { mutableStateOf(Prefs.getInt(ctx, "auto_silence", 5)) }
  var tipsOpen by remember { mutableStateOf(false) }
  var choosing by remember { mutableStateOf<String?>(null) } // "mode", "snooze" or "silence"
  val snoozeLabel = { m: Int -> if (m == 0) "Off" else "$m min" }
  val tips = remember { tipsFor(Build.MANUFACTURER.lowercase()) }
  val updater = remember { UpdateController(ctx, scope) }
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { updater.lookForInstallError() }

  // Backup: the system file picker, no account.
  var pendingExport by remember { mutableStateOf<String?>(null) }
  val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
    val text = pendingExport
    pendingExport = null
    if (uri == null || text == null) return@rememberLauncherForActivityResult
    scope.launch {
      try {
        withContext(Dispatchers.IO) { ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) } }
        AlarmRepository.show("Backup saved", "Keep the file somewhere safe. You can import it on any phone running Nudge.")
      } catch (e: Exception) {
        AlarmRepository.show("Could not save the backup", e.message ?: e.toString())
      }
    }
  }
  val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri != null) scope.launch { BackupImport.open(ctx, uri) }
  }

  Column(
    Modifier.verticalScroll(rememberScrollState()).padding(contentPadding).padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(24.dp),
  ) {
    SettingsGroup("Appearance") {
      SettingsItem(Icons.Outlined.Palette, "Theme", THEMES.firstOrNull { it.id == themeId }?.name) {
        ThemePicker(themeId, onTheme)
      }
      SettingsItem(Icons.Outlined.BrightnessMedium, "Mode", if (mode == Mode.SYSTEM) "Follows the system" else mode.label, onClick = { choosing = "mode" })
    }

    SettingsGroup("Alarm defaults", footer = "An alarm nobody answers stops by itself and leaves a \u201CMissed alarm\u201D notification.") {
      SettingsItem(Icons.Outlined.Snooze, "Snooze for new alarms", snoozeLabel(snooze), onClick = { choosing = "snooze" })
      SettingsItem(Icons.Outlined.TimerOff, "Stop ringing after", "$silence min with no answer", onClick = { choosing = "silence" })
    }

    SettingsGroup(
      "Backup",
      footer = "Backups are plain JSON files you save and open with the system file picker. Nothing leaves your phone unless you move the file.",
    ) {
      SettingsItem(Icons.Outlined.IosShare, "Export backup", "Save all alarms and groups to a file", onClick = {
        scope.launch {
          pendingExport = withContext(Dispatchers.IO) { Backup.export(ctx) }
          exportLauncher.launch(backupFileName())
        }
      })
      SettingsItem(Icons.Outlined.FileOpen, "Import backup", "Replace or merge from a file", onClick = {
        importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
      })
    }

    SettingsGroup("Help") {
      SettingsItem(Icons.Outlined.PlayCircle, "Ring a test alarm", "Rings in 10 seconds", onClick = {
        AlarmScheduler.scheduleTest(ctx, 10_000)
        AlarmRepository.show("Test alarm set", "It rings in 10 seconds. Lock the phone or close the app to see how a real alarm behaves.")
      })
      SettingsItem(
        Icons.Outlined.HelpOutline, tips.title,
        if (tipsOpen) "Steps to keep alarms on time" else "Tap to see steps",
        onClick = { tipsOpen = !tipsOpen },
        trailing = { Icon(if (tipsOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = scheme.onSurfaceVariant) },
        content = if (tipsOpen) ({
          tips.steps.forEachIndexed { i, s -> Text("${i + 1}.  $s", style = MaterialTheme.typography.bodyMedium) }
        }) else null,
      )
      if (tipsOpen) {
        SettingsItem(Icons.Outlined.BatteryChargingFull, "Open battery settings", "Opens the system battery page for Nudge", onClick = {
          permissions.openSettings("batteryOptimization")
        })
      }
    }

    UpdateSection(updater)

    SettingsGroup("About") {
      Column(
        Modifier.fillMaxWidth().background(heroBrush()).padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Box(Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).background(Color.White)) {
          Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(72.dp))
        }
        Gap(8)
        Text("Nudge", style = MaterialTheme.typography.titleLarge, color = scheme.onPrimaryContainer)
        Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.8f))
      }
      SettingsItem(
        Icons.Outlined.Person, "Made by", "Rahul Dutta · rahuldutta.in",
        onClick = { openLink(ctx, AUTHOR_URL) },
        trailing = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, tint = scheme.onSurfaceVariant) },
      )
      SettingsItem(
        Icons.Outlined.Code, "View on GitHub", "irahuldutta02/nudge",
        onClick = { openLink(ctx, REPO_URL) },
        trailing = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, tint = scheme.onSurfaceVariant) },
      )
    }
    Gap(24)
  }

  when (choosing) {
    "mode" -> ChoiceDialog("Mode", Mode.entries, mode, { it.label }, onMode) { choosing = null }
    "snooze" -> ChoiceDialog("Snooze for new alarms", SNOOZE_OPTIONS, snooze, snoozeLabel, {
      snooze = it
      Prefs.setInt(ctx, "default_snooze", it)
    }) { choosing = null }
    "silence" -> ChoiceDialog("Stop ringing after", SILENCE_OPTIONS, silence, { "$it min" }, {
      silence = it
      Prefs.setInt(ctx, "auto_silence", it)
    }) { choosing = null }
  }
}

private fun mb(bytes: Long) = "%.1f MB".format(bytes / 1048576.0)

/** Settings section: check GitHub for a newer release and install it. Runs only when tapped. */
@Composable
private fun UpdateSection(u: UpdateController) {
  val scheme = MaterialTheme.colorScheme
  val release = u.release
  SettingsGroup("Updates") {
    if (release != null && (u.status == UpdateStatus.AVAILABLE || u.status == UpdateStatus.DOWNLOADING || u.status == UpdateStatus.READY)) {
      Cell {
        Text("Version ${release.version} is available", style = MaterialTheme.typography.titleMedium)
        Text(
          "You have ${u.currentVersion}. " + if (release.sizeBytes > 0) "Download size ${mb(release.sizeBytes)}." else "",
          style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
        )
        val ctx = LocalContext.current
        TextButton(onClick = { openLink(ctx, release.pageUrl) }) {
          Text("View release notes on GitHub")
          Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.padding(start = 6.dp).size(16.dp))
        }
        if (u.status == UpdateStatus.DOWNLOADING) {
          Text(
            "Downloading… " + if (u.total > 0) "${mb(u.downloaded)} of ${mb(u.total)}" else mb(u.downloaded),
            style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
          )
        }
        Button(
          onClick = { if (u.status == UpdateStatus.READY) u.install() else u.download() },
          enabled = u.status != UpdateStatus.DOWNLOADING,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(when (u.status) { UpdateStatus.AVAILABLE -> "Download and install"; UpdateStatus.READY -> "Install"; else -> "Downloading…" })
        }
      }
    } else {
      val subtitle = when (u.status) {
        UpdateStatus.IDLE -> "Version ${u.currentVersion} is installed. Checks GitHub only when you tap."
        UpdateStatus.CHECKING -> "Checking…"
        UpdateStatus.UPTODATE -> "You are on the latest version (${u.currentVersion})."
        UpdateStatus.NONE -> "No release has been published yet."
        else -> u.error
      }
      SettingsItem(
        Icons.Outlined.SystemUpdate, "Check for updates", subtitle,
        onClick = if (u.status == UpdateStatus.CHECKING) null else ({ u.check() }),
      )
    }
    if (u.status == UpdateStatus.ERROR && release != null) {
      Cell { FilledTonalButton(onClick = { u.download() }) { Text("Try again") } }
    }
  }
  if (u.needsInstallPermission) {
    AlertDialog(
      onDismissRequest = { u.needsInstallPermission = false },
      title = { Text("Allow installing updates") },
      text = { Text("Android needs your permission before Nudge can install an update. Turn on \"Allow from this source\", then come back and tap Install again.") },
      confirmButton = { TextButton(onClick = { u.openInstallSettings() }) { Text("Open settings") } },
      dismissButton = { TextButton(onClick = { u.needsInstallPermission = false }) { Text("Cancel") } },
    )
  }
}
