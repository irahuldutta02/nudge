package expo.modules.nudgenative

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

/**
 * Permission checks and the system settings pages that fix each one.
 * Plain Context-based code so alarm receivers can reuse it with no JS runtime.
 */
object NudgePermissions {
  fun status(context: Context): Map<String, Boolean> {
    val alarmManager = context.getSystemService(AlarmManager::class.java)
    val notificationManager = context.getSystemService(NotificationManager::class.java)
    val powerManager = context.getSystemService(PowerManager::class.java)
    return mapOf(
      "notifications" to NotificationManagerCompat.from(context).areNotificationsEnabled(),
      "exactAlarms" to alarmManager.canScheduleExactAlarms(),
      // Android 14+ can revoke this per app; minSdk is 35 so no version check is needed.
      "fullScreenIntent" to notificationManager.canUseFullScreenIntent(),
      "batteryOptimization" to powerManager.isIgnoringBatteryOptimizations(context.packageName),
    )
  }

  /** The most specific settings screen for a permission key, or null for an unknown key. */
  fun settingsIntent(context: Context, key: String): Intent? {
    val packageUri = Uri.parse("package:${context.packageName}")
    val intent = when (key) {
      "notifications" -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
      "exactAlarms" -> Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri)
      "fullScreenIntent" -> Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, packageUri)
      "batteryOptimization" -> Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri)
      else -> return null
    }
    return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
}
