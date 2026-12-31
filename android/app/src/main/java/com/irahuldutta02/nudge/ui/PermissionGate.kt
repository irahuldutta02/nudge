package com.irahuldutta02.nudge.ui

import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.res.painterResource
import com.irahuldutta02.nudge.R
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.outlined.Lock
import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import android.os.Build
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Check
import com.irahuldutta02.nudge.logic.tipsFor
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.irahuldutta02.nudge.NudgePermissions
import com.irahuldutta02.nudge.Prefs
import com.irahuldutta02.nudge.logic.PERMISSIONS
import com.irahuldutta02.nudge.logic.PermissionInfo
import com.irahuldutta02.nudge.logic.firstMissing
import com.irahuldutta02.nudge.logic.grantedCount

/** Live permission status. Re-checked every time the app returns to the foreground. */
@Stable
class PermissionsController(private val ctx: Context, private val askNotifications: () -> Unit) {
  /** What Android reports. Battery is shown separately because Android's answer cannot be trusted on every phone. */
  var rawStatus by mutableStateOf<Map<String, Boolean>?>(null)
    private set
  private var batteryDone by mutableStateOf(Prefs.getFlag(ctx, BATTERY_ACK))

  /** What counts as done: Android's answer for each permission, and for battery only what the user confirmed. */
  val status: Map<String, Boolean>?
    get() = rawStatus?.plus("batteryOptimization" to batteryDone)

  fun confirmBattery() { Prefs.setFlag(ctx, BATTERY_ACK, true); batteryDone = true }
  fun resetBattery() { Prefs.setFlag(ctx, BATTERY_ACK, false); batteryDone = false }
  var error by mutableStateOf<String?>(null)
    private set

  fun refresh() {
    try {
      rawStatus = NudgePermissions.status(ctx)
      error = null
    } catch (e: Exception) {
      error = e.message ?: e.toString()
    }
  }

  /** Asks for, or sends the user to the page that grants, one permission. */
  fun grant(key: String) {
    if (key == "notifications") askNotifications() else openSettings(key)
  }

  fun openSettings(key: String) {
    val specific = NudgePermissions.settingsIntent(ctx, key) ?: return
    try {
      ctx.startActivity(specific)
    } catch (e: Exception) {
      ctx.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
      )
    }
  }
}

@Composable
fun rememberPermissions(): PermissionsController {
  val ctx = LocalContext.current
  var controller: PermissionsController? = null
  val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
    // Once denied twice Android stops showing the dialog, so go to the settings page.
    if (!granted) controller?.openSettings("notifications")
    controller?.refresh()
  }
  val c = remember { PermissionsController(ctx) { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) } }
  controller = c
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { c.refresh() }
  return c
}

private const val WELCOMED = "welcomed"
private const val SETUP_DONE = "permissionsSetupDone"
// Xiaomi and most other phone makers keep their own battery setting that Android's check cannot see,
// so on those phones the user confirms it by hand. Google's own phones have no extra setting.
private const val BATTERY_ACK = "batteryDone"

private fun needsBatteryConfirm(): Boolean = !Build.MANUFACTURER.equals("google", ignoreCase = true)

/** Shows the app only when everything is set up; otherwise the welcome screen, then a setup checklist. */
@Composable
fun PermissionGate(
  permissions: PermissionsController,
  content: @Composable () -> Unit,
) {
  val ctx = LocalContext.current
  var welcomed by remember { mutableStateOf(Prefs.getFlag(ctx, WELCOMED)) }

  val raw = permissions.rawStatus
  // "Done" for each permission. Battery also needs the manual confirmation where the phone has its own setting.
  val done: Map<String, Boolean>? = permissions.status
  val allDone = done != null && PERMISSIONS.all { done[it.key] == true }
  if (allDone && !Prefs.getFlag(ctx, SETUP_DONE)) Prefs.setFlag(ctx, SETUP_DONE, true)

  Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
  when {
    permissions.error != null -> ErrorState(permissions.error!!, "Nudge can't check permissions") { permissions.refresh() }
    done == null -> LoadingState()
    !welcomed -> WelcomeScreen { Prefs.setFlag(ctx, WELCOMED, true); welcomed = true }
    !allDone -> SetupScreen(
      done = done,
      systemBatteryOk = raw?.get("batteryOptimization") == true,
      batteryConfirmed = done["batteryOptimization"] == true,
      blocked = Prefs.getFlag(ctx, SETUP_DONE) && PERMISSIONS.any { it.key != "batteryOptimization" && raw?.get(it.key) != true },
      onGrant = { permissions.grant(it) },
      onBatterySettings = { permissions.openSettings("batteryOptimization") },
      onBatteryConfirm = { permissions.confirmBattery() },
      onBatteryReset = { permissions.resetBattery() },
    )
    else -> content()
  }
  }
}

@Composable
fun WelcomeScreen(onStart: () -> Unit) {
  val scheme = MaterialTheme.colorScheme
  Column(
    Modifier.fillMaxSize().background(Brush.verticalGradient(0f to scheme.primaryContainer, 0.6f to scheme.background)).statusBarsPadding().navigationBarsPadding().padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      Modifier.weight(1f),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
      Box(Modifier.size(128.dp).clip(RoundedCornerShape(36.dp)).background(Color.White)) {
        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize())
      }
      Text("Welcome to Nudge", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
      Text(
        "Alarms that fit your days.",
        style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center,
      )
      Column(Modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Feature(Icons.Outlined.AlarmOn, "Rings on time", "Even with the app closed or after a restart")
        Feature(Icons.Rounded.Layers, "Groups", "A whole wake-up sequence in one switch")
        Feature(Icons.Outlined.Lock, "Private", "No account, no tracking, works offline")
      }
    }
    Hint("Next: ${PERMISSIONS.size} permissions, so alarms can ring.", Modifier.padding(bottom = 12.dp))
    Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(56.dp)) {
      Text("Get started", style = MaterialTheme.typography.titleMedium)
    }
  }
}

@Composable
private fun Feature(icon: ImageVector, title: String, text: String) {
  val scheme = MaterialTheme.colorScheme
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    Surface(shape = CircleShape, color = scheme.secondaryContainer, modifier = Modifier.size(48.dp)) {
      Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = scheme.onSecondaryContainer) }
    }
    Column {
      Text(title, style = MaterialTheme.typography.titleMedium)
      Text(text, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
    }
  }
}

private fun permissionIcon(key: String): ImageVector = when (key) {
  "notifications" -> Icons.Outlined.Notifications
  "exactAlarms" -> Icons.Outlined.AlarmOn
  "fullScreenIntent" -> Icons.Outlined.ScreenLockPortrait
  else -> Icons.Outlined.BatteryChargingFull
}

/**
 * Every permission on one screen, so nothing is hidden: a done mark, or a button to fix it. The first
 * missing one is highlighted. [blocked] means setup was finished before and something was switched off.
 */
@Composable
fun SetupScreen(
  done: Map<String, Boolean>,
  systemBatteryOk: Boolean,
  batteryConfirmed: Boolean,
  blocked: Boolean,
  onGrant: (String) -> Unit,
  onBatterySettings: () -> Unit,
  onBatteryConfirm: () -> Unit,
  onBatteryReset: () -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val count = grantedCount(done)
  val tips = remember { tipsFor(Build.MANUFACTURER.lowercase()) }
  val current = firstMissing(done)?.key
  Column(
    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
  ) {
    Column(
      Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(if (blocked) "A permission is off" else "Set up Nudge", style = MaterialTheme.typography.headlineLarge)
      Text(
        if (blocked) "Turn on the permissions below so your alarms keep ringing. $count of ${PERMISSIONS.size} done."
        else "Allow each of these so alarms ring on time. $count of ${PERMISSIONS.size} done.",
        style = MaterialTheme.typography.bodyLarge,
        color = scheme.onSurfaceVariant,
      )
      LinearProgressIndicator(
        progress = { count / PERMISSIONS.size.toFloat() },
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
        trackColor = scheme.surfaceContainerHigh,
      )
      for (p in PERMISSIONS) {
        val ok = done[p.key] == true
        val isCurrent = p.key == current
        val battery = p.key == "batteryOptimization"
        Card(
          shape = CardShape,
          colors = CardDefaults.cardColors(containerColor = if (isCurrent) scheme.primaryContainer else scheme.surfaceContainer),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
              Surface(
                shape = CircleShape,
                color = when {
                  ok -> LocalExtraColors.current.success
                  isCurrent -> scheme.primary
                  else -> scheme.surfaceContainerHigh
                },
                modifier = Modifier.size(44.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    if (ok) Icons.Rounded.Check else permissionIcon(p.key), null, Modifier.size(24.dp),
                    tint = if (ok || isCurrent) Color.White.takeIf { ok } ?: scheme.onPrimary else scheme.onSurfaceVariant,
                  )
                }
              }
              Column(Modifier.weight(1f)) {
                Text(p.title, style = MaterialTheme.typography.titleMedium)
                if (ok) Text(if (battery) "Marked as done" else "Allowed", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
              }
            }
            if (ok && battery) {
              TextButton(onClick = onBatteryReset) { Text("Undo") }
            }
            if (!ok) {
              Text(p.reason, style = MaterialTheme.typography.bodyMedium, color = if (isCurrent) scheme.onPrimaryContainer else scheme.onSurfaceVariant)
              if (battery) {
                // Android's own check is not trusted here, so the user always confirms by hand.
                if (needsBatteryConfirm()) {
                  Text(tips.title, style = MaterialTheme.typography.titleSmall)
                  tips.steps.forEachIndexed { i, step ->
                    Text("${i + 1}.  $step", style = MaterialTheme.typography.bodyMedium)
                  }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  FilledTonalButton(onClick = { if (systemBatteryOk) onBatterySettings() else onGrant(p.key) }) { Text("Open settings") }
                  Button(onClick = onBatteryConfirm) { Text("Done") }
                }
              } else {
                if (isCurrent) Button(onClick = { onGrant(p.key) }) { Text(p.action) }
                else FilledTonalButton(onClick = { onGrant(p.key) }) { Text(p.action) }
              }
            }
          }
        }
      }
    }
  }
}
