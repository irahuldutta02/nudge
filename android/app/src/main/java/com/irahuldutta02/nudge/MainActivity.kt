package com.irahuldutta02.nudge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.irahuldutta02.nudge.ui.NudgeApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { NudgeApp() }
    // Alarms are kept by the system alarm service; re-arm them whenever the app opens.
    lifecycleScope.launch(Dispatchers.IO) {
      runCatching { AlarmScheduler.scheduleAll(applicationContext) }
    }
  }

  override fun onResume() {
    super.onResume()
    lifecycleScope.launch { AlarmRepository.refresh(applicationContext) }
  }
}
