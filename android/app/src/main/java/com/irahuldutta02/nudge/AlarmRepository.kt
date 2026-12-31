package com.irahuldutta02.nudge

import android.content.Context
import com.irahuldutta02.nudge.logic.AlarmItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class AlarmsState(
  val loading: Boolean = true,
  val error: String? = null,
  val alarms: List<AlarmItem> = emptyList(),
  val groups: List<AlarmGroup> = emptyList(),
)

/** A message for the user, shown once as a dialog. */
data class Message(val title: String, val text: String)

/** Not a data class: the same words twice are two notices. */
class Notice(val text: String, val action: String? = null, val onAction: suspend () -> Unit = {})

/**
 * Mirrors the database (owned by [AlarmStore], so receivers can use it with the app closed) for the
 * UI. Reloads after every change and whenever the app returns to the foreground.
 */
object AlarmRepository {
  private val _state = MutableStateFlow(AlarmsState())
  val state: StateFlow<AlarmsState> = _state.asStateFlow()

  private val _message = MutableStateFlow<Message?>(null)
  val message: StateFlow<Message?> = _message.asStateFlow()

  /** A short confirmation shown at the bottom of the screen; it needs no answer. */
  private val _notice = MutableStateFlow<Notice?>(null)
  val notice: StateFlow<Notice?> = _notice.asStateFlow()

  fun notify(text: String, action: String? = null, onAction: suspend () -> Unit = {}) {
    _notice.value = Notice(text, action, onAction)
  }

  fun noticeShown(n: Notice) {
    _notice.compareAndSet(n, null)
  }

  fun show(title: String, text: String) {
    _message.value = Message(title, text)
  }

  fun dismissMessage() {
    _message.value = null
  }

  suspend fun refresh(ctx: Context) {
    val app = ctx.applicationContext
    try {
      val next = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val db = AlarmDb.get(app)
        AlarmsState(
          loading = false,
          alarms = db.alarms().map { AlarmItem(it, NextTrigger.compute(it, now)) },
          groups = db.groups(),
        )
      }
      _state.value = next
    } catch (e: Exception) {
      _state.value = _state.value.copy(loading = false, error = e.message ?: e.toString())
    }
  }

  /**
   * Runs a database change off the main thread, then reloads. Failures are shown to the user and
   * return null.
   */
  suspend fun <T> run(ctx: Context, errorTitle: String = "Something went wrong", block: (Context) -> T): T? {
    val app = ctx.applicationContext
    return try {
      withContext(Dispatchers.IO) { block(app) }
    } catch (e: Exception) {
      show(errorTitle, e.message ?: e.toString())
      null
    } finally {
      refresh(app)
    }
  }

  /** Earliest upcoming ring among [items], or null. */
  fun earliestNext(items: List<AlarmItem>): Long? =
    items.filter { it.alarm.enabled && it.next != null }.minOfOrNull { it.next!! }
}
