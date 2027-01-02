package com.irahuldutta02.nudge

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.irahuldutta02.nudge.ui.BackupImport
import com.irahuldutta02.nudge.ui.NudgeApp
import com.irahuldutta02.nudge.ui.wantedTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// The app is drawn a little smaller than the phone's display size, so more fits on a screen.
private const val UI_SCALE = 0.88f

class MainActivity : ComponentActivity() {
  // Done on the context, not in Compose, so dialogs and pickers shrink with the screens.
  override fun attachBaseContext(newBase: Context) {
    val smaller = Configuration().apply {
      fontScale = 0f // 0 keeps the user's font size.
      densityDpi = (newBase.resources.configuration.densityDpi * UI_SCALE).roundToInt()
    }
    super.attachBaseContext(newBase.createConfigurationContext(smaller))
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { NudgeApp() }
    // A recreated activity still holds the old intent; its file was handled the first time.
    if (savedInstanceState == null) handle(intent)
    // Alarms are kept by the system alarm service; re-arm them whenever the app opens.
    lifecycleScope.launch(Dispatchers.IO) {
      runCatching { AlarmScheduler.scheduleAll(applicationContext) }
      // Older versions kept a group after its last alarm was used up.
      val removed = runCatching { AlarmDb.get(applicationContext).deleteEmptyGroups() }.getOrDefault(0)
      if (removed > 0) AlarmRepository.refresh(applicationContext)
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    handle(intent)
  }

  private fun handle(intent: Intent) {
    // Reopening from Recents replays the old intent.
    if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
    intent.getIntExtra(NotificationHelper.EXTRA_TAB, 0).takeIf { it > 0 }?.let { wantedTab.value = it }
    importShared(intent)
  }

  /** A JSON file shared to Nudge is treated as a backup to import. */
  private fun importShared(intent: Intent) {
    if (intent.action != Intent.ACTION_SEND) return
    val uri = intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    // Only content URIs: a file path from another app could point at Nudge's own private files.
    if (uri?.scheme != "content") {
      AlarmRepository.show("Cannot import this", "Share a Nudge backup file.")
      return
    }
    lifecycleScope.launch { BackupImport.open(applicationContext, uri) }
  }

  override fun onResume() {
    super.onResume()
    lifecycleScope.launch { AlarmRepository.refresh(applicationContext) }
  }
}
