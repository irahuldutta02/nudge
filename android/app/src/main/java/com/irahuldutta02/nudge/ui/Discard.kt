package com.irahuldutta02.nudge.ui

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * The way out of a form: returns what close and Back should do. With unsaved [changed] values it
 * asks first; without, it leaves at once.
 */
@Composable
fun discardGuard(changed: Boolean, onLeave: () -> Unit): () -> Unit {
  var asking by remember { mutableStateOf(false) }
  BackHandler(enabled = changed) { asking = true }
  if (asking) {
    ConfirmDialog(
      Icons.Outlined.EditOff, "Discard changes?", "What you changed here has not been saved.",
      confirm = "Discard", dismiss = "Keep editing",
      onConfirm = { asking = false; onLeave() }, onDismiss = { asking = false },
    )
  }
  return { if (changed) asking = true else onLeave() }
}
