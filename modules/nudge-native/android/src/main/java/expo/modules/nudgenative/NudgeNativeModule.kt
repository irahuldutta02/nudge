package expo.modules.nudgenative

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import expo.modules.kotlin.Promise
import expo.modules.kotlin.exception.Exceptions
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import org.json.JSONArray
import org.json.JSONObject

class NudgeNativeModule : Module() {
  private val context: Context
    get() = appContext.reactContext ?: throw Exceptions.ReactContextLost()

  private val prefs
    get() = context.getSharedPreferences("nudge_prefs", Context.MODE_PRIVATE)

  // Only one system picker (backup file, sound) is open at a time.
  private var pendingPromise: Promise? = null
  private var pendingText: String? = null

  private fun launchPicker(intent: Intent, code: Int, promise: Promise) {
    val activity = appContext.currentActivity ?: throw Exceptions.MissingActivity()
    pendingPromise?.resolve(null)
    pendingPromise = promise
    activity.runOnUiThread { activity.startActivityForResult(intent, code) }
  }

  private fun idList(json: String): List<Long> =
    JSONArray(json).let { a -> (0 until a.length()).map { a.getLong(it) } }

  override fun definition() = ModuleDefinition {
    Name("NudgeNative")

    // ---- Permissions -------------------------------------------------------------------------

    Function("getPermissionStatus") { NudgePermissions.status(context) }

    // Opens the system page for one permission key. Falls back to the app details page
    // when the device has no handler for the specific page.
    Function("openPermissionSettings") { key: String ->
      val specific = NudgePermissions.settingsIntent(context, key)
      try {
        context.startActivity(specific ?: throw IllegalArgumentException("Unknown permission: $key"))
      } catch (e: Exception) {
        context.startActivity(
          Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
      }
    }

    // ---- Theme / device ----------------------------------------------------------------------

    // Material You colors of the current wallpaper, as hex strings.
    Function("getSystemPalette") { SystemPalette.read(context) }

    Function("getDeviceInfo") { mapOf("manufacturer" to Build.MANUFACTURER.lowercase(), "model" to Build.MODEL) }

    // ---- Small key/value stores --------------------------------------------------------------

    Function("getFlag") { key: String -> prefs.getBoolean(key, false) }
    Function("setFlag") { key: String, value: Boolean -> prefs.edit().putBoolean(key, value).apply() }
    Function("getIntSetting") { key: String, default: Int -> prefs.getInt(key, default) }
    Function("setIntSetting") { key: String, value: Int -> prefs.edit().putInt(key, value).apply() }

    // ---- Updates -----------------------------------------------------------------------------

    AsyncFunction("downloadUpdate") { url: String, sha256: String -> Updater.download(context, url, sha256) }
    Function("getDownloadProgress") { listOf(Updater.downloaded.toDouble(), Updater.total.toDouble()) }
    Function("canInstallUpdates") { Updater.canInstall(context) }
    Function("openInstallSettings") { Updater.openInstallSettings(context) }
    AsyncFunction("installUpdate") { -> Updater.install(context) }
    Function("takeUpdateError") {
      val msg = prefs.getString("update_error", null)
      prefs.edit().remove("update_error").apply()
      msg
    }

    // ---- Alarms and groups (SQLite, owned by Kotlin) -----------------------------------------

    AsyncFunction("listAll") { -> AlarmStore.listJson(context) }

    AsyncFunction("saveAlarm") { json: String ->
      AlarmStore.save(context, Alarm.fromJson(JSONObject(json))).toInt()
    }

    AsyncFunction("deleteAlarm") { id: Int -> AlarmStore.delete(context, id.toLong()) }

    AsyncFunction("setAlarmEnabled") { id: Int, enabled: Boolean ->
      AlarmStore.setEnabled(context, id.toLong(), enabled)
    }

    AsyncFunction("skipNext") { id: Int, skip: Boolean -> AlarmStore.skipNext(context, id.toLong(), skip) }

    AsyncFunction("saveGroup") { json: String ->
      AlarmStore.saveGroup(context, AlarmGroup.fromJson(JSONObject(json))).toInt()
    }

    AsyncFunction("createGroupWithAlarms") { groupJson: String, alarmsJson: String ->
      val arr = JSONArray(alarmsJson)
      val alarms = (0 until arr.length()).map { Alarm.fromJson(arr.getJSONObject(it)) }
      AlarmStore.createGroupWithAlarms(context, AlarmGroup.fromJson(JSONObject(groupJson)), alarms).toInt()
    }

    AsyncFunction("deleteGroup") { id: Int, deleteAlarms: Boolean ->
      AlarmStore.deleteGroup(context, id.toLong(), deleteAlarms)
    }

    AsyncFunction("setGroupEnabled") { id: Int, enabled: Boolean ->
      AlarmStore.setGroupEnabled(context, id.toLong(), enabled)
    }

    // groupId < 0 removes the alarms from their group.
    AsyncFunction("assignToGroup") { idsJson: String, groupId: Int ->
      AlarmStore.assign(context, idList(idsJson), if (groupId < 0) null else groupId.toLong())
    }

    AsyncFunction("dismissGroupToday") { id: Int -> AlarmStore.dismissGroupToday(context, id.toLong()) }
    AsyncFunction("undoGroupToday") { id: Int -> AlarmStore.undoGroupToday(context, id.toLong()) }

    // Re-registers every alarm with AlarmManager (called on launch and after permission changes).
    AsyncFunction("rescheduleAll") { -> AlarmScheduler.scheduleAll(context) }

    // Rings a throwaway alarm after a few seconds to try the whole ring path.
    AsyncFunction("scheduleTestAlarm") { seconds: Int ->
      AlarmScheduler.scheduleTest(context, seconds * 1000L)
    }

    // Rings an alarm (saved or an unsaved draft) right now with its own sound, vibration and ring
    // style, so the user can try it. Nothing is saved or scheduled, and snooze is off.
    AsyncFunction("previewAlarm") { json: String ->
      val draft = Alarm.fromJson(JSONObject(json))
      val alarm = draft.copy(id = AlarmScheduler.PREVIEW_ID, snoozeMinutes = 0)
      RingService.previewAlarm = alarm
      if (alarm.ringStyle == Alarm.RING_SILENT) {
        NotificationHelper.postSilent(context, alarm)
      } else {
        RingService.ringingId = AlarmScheduler.PREVIEW_ID
        RingService.start(context, AlarmScheduler.PREVIEW_ID)
        if (alarm.ringStyle == Alarm.RING_FULL) {
          context.startActivity(
            Intent(context, RingActivity::class.java)
              .putExtra(AlarmScheduler.EXTRA_ID, AlarmScheduler.PREVIEW_ID)
              .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
          )
        }
      }
    }

    // ---- Sound picker ------------------------------------------------------------------------

    AsyncFunction("pickSound") { current: String?, promise: Promise ->
      val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
        .putExtra(
          RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI,
          RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
        )
        .putExtra(
          RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
          current?.let { Uri.parse(it) } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
        )
      launchPicker(intent, REQ_SOUND, promise)
    }

    Function("getSoundTitle") { uri: String? ->
      try {
        val u = uri?.let { Uri.parse(it) } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        RingtoneManager.getRingtone(context, u)?.getTitle(context)
      } catch (e: Exception) {
        null
      }
    }

    // ---- Backup / restore through the Storage Access Framework -------------------------------

    // Asks the user where to save, then writes the backup JSON there. Resolves true when saved.
    AsyncFunction("exportBackupFile") { fileName: String, promise: Promise ->
      pendingText = Backup.export(context)
      val intent = Intent(Intent.ACTION_CREATE_DOCUMENT)
        .addCategory(Intent.CATEGORY_OPENABLE)
        .setType("application/json")
        .putExtra(Intent.EXTRA_TITLE, fileName)
      launchPicker(intent, REQ_EXPORT, promise)
    }

    // Lets the user pick a backup file and resolves with its text (null when cancelled).
    AsyncFunction("pickBackupFile") { promise: Promise ->
      val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
        .addCategory(Intent.CATEGORY_OPENABLE)
        .setType("*/*")
        .putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "text/plain", "application/octet-stream"))
      launchPicker(intent, REQ_IMPORT, promise)
    }

    AsyncFunction("importBackup") { json: String, mode: String ->
      Backup.import(context, json, mode).toString()
    }

    OnActivityResult { _, payload ->
      val promise = pendingPromise ?: return@OnActivityResult
      pendingPromise = null
      val data = payload.data
      val ok = payload.resultCode == Activity.RESULT_OK
      try {
        when (payload.requestCode) {
          REQ_SOUND -> {
            val uri: Uri? = data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            // The system default alarm is stored as null so it follows the user's setting.
            val isDefault = uri == RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            promise.resolve(if (!ok || uri == null) "cancelled" else if (isDefault) "" else uri.toString())
          }
          REQ_EXPORT -> {
            val uri = data?.data
            if (ok && uri != null) {
              context.contentResolver.openOutputStream(uri, "wt")?.use { it.write((pendingText ?: "").toByteArray()) }
              promise.resolve(true)
            } else {
              promise.resolve(false)
            }
            pendingText = null
          }
          REQ_IMPORT -> {
            val uri = data?.data
            if (ok && uri != null) {
              val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
              if (text != null && text.size > MAX_BACKUP_BYTES) {
                promise.reject("E_TOO_LARGE", "That file is too large to be a Nudge backup.", null)
              } else {
                promise.resolve(text?.toString(Charsets.UTF_8))
              }
            } else {
              promise.resolve(null)
            }
          }
          else -> promise.resolve(null)
        }
      } catch (e: Exception) {
        promise.reject("E_PICKER", e.message ?: "File access failed", e)
      }
    }
  }

  companion object {
    private const val REQ_SOUND = 4101
    private const val REQ_EXPORT = 4102
    private const val REQ_IMPORT = 4103
    private const val MAX_BACKUP_BYTES = 5 * 1024 * 1024
  }
}
