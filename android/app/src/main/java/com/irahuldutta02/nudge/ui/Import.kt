package com.irahuldutta02.nudge.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.SwapHoriz
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.irahuldutta02.nudge.AlarmRepository
import com.irahuldutta02.nudge.Backup
import com.irahuldutta02.nudge.logic.ParsedBackup
import com.irahuldutta02.nudge.logic.parseBackup
import com.irahuldutta02.nudge.logic.readAtMost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_BACKUP_BYTES = 5 * 1024 * 1024

// Outlives the dialog, so closing it cannot cancel an import half way.
private val importScope: CoroutineScope = MainScope()

/** A backup that passed validation and waits for the user to choose merge or replace. */
class PendingImport(val text: String, val info: ParsedBackup.Ok)

/** The one way into an import, for both the file picker and files shared to Nudge. */
object BackupImport {
  private val _pending = MutableStateFlow<PendingImport?>(null)
  val pending: StateFlow<PendingImport?> = _pending.asStateFlow()

  fun cancel() {
    _pending.value = null
  }

  /** Reads and validates the file. Nothing is changed until the user confirms. */
  suspend fun open(ctx: Context, uri: Uri) {
    cancel()
    try {
      val bytes = withContext(Dispatchers.IO) {
        val input = ctx.contentResolver.openInputStream(uri) ?: error("The file could not be read.")
        input.use { readAtMost(it, MAX_BACKUP_BYTES) }
      }
      if (bytes == null) {
        AlarmRepository.show("Could not open the file", "That file is too large to be a Nudge backup.")
        return
      }
      val text = bytes.toString(Charsets.UTF_8)
      when (val parsed = parseBackup(text)) {
        is ParsedBackup.Invalid -> {
          val shown = parsed.problems.take(5).joinToString("\n")
          val more = if (parsed.problems.size > 5) "\n\u2026and ${parsed.problems.size - 5} more." else ""
          AlarmRepository.show("Cannot import this file", "$shown$more\n\nNothing was changed.")
        }
        is ParsedBackup.Ok -> _pending.value = PendingImport(text, parsed)
      }
    } catch (e: Exception) {
      AlarmRepository.show("Could not open the file", e.message ?: e.toString())
    }
  }
}

/** The merge or replace questions for the pending backup, if there is one. */
@Composable
fun ImportDialogs(onImported: () -> Unit) {
  val pending = BackupImport.pending.collectAsState().value ?: return
  val ctx = LocalContext.current
  var confirmReplace by remember(pending) { mutableStateOf(false) }

  fun runImport(importMode: String) {
    onImported()
    BackupImport.cancel()
    importScope.launch {
      val r = AlarmRepository.run(ctx.applicationContext, "Import failed") { Backup.import(it, pending.text, importMode) }
      if (r != null) {
        val added = r.optInt("alarms")
        val skipped = r.optInt("skipped")
        AlarmRepository.show(
          "Import finished",
          "Added $added ${if (added == 1) "alarm" else "alarms"}." + if (skipped > 0) " $skipped already existed and were skipped." else "",
        )
      }
    }
  }

  if (!confirmReplace) {
    val info = pending.info
    val summary = "${info.alarms} ${if (info.alarms == 1) "alarm" else "alarms"} and ${info.groups} ${if (info.groups == 1) "group" else "groups"}"
    ActionSheet("Import backup", "This file has $summary.", onDismiss = BackupImport::cancel) {
      SheetAction(Icons.Outlined.LibraryAdd, "Merge", "Keep your alarms and add the new ones") { runImport("merge") }
      SheetAction(Icons.Outlined.SwapHoriz, "Replace", "Delete everything, then load this file", danger = true) { confirmReplace = true }
    }
  } else {
    ConfirmDialog(
      Icons.Outlined.DeleteSweep, "Replace everything?", "All current alarms and groups will be deleted. This cannot be undone.", "Replace",
      onConfirm = { runImport("replace") }, onDismiss = BackupImport::cancel,
    )
  }
}
