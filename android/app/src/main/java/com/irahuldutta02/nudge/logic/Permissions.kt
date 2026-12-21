package com.irahuldutta02.nudge.logic

/** Every permission Nudge cannot work without, in the order they are asked. `key` matches NudgePermissions.status. */
data class PermissionInfo(val key: String, val title: String, val reason: String, val action: String)

val PERMISSIONS = listOf(
  PermissionInfo(
    "notifications",
    "Notifications",
    "Nudge shows your alarm as a notification with Snooze and Dismiss, and tells you about missed alarms.",
    "Allow notifications",
  ),
  PermissionInfo(
    "exactAlarms",
    "Alarms & reminders",
    "Android only lets an app fire at the exact minute you chose if you allow this. Without it alarms can be late.",
    "Open alarm settings",
  ),
  PermissionInfo(
    "fullScreenIntent",
    "Full-screen alerts",
    "This lets the alarm light up the screen and ring over your lock screen, even when the phone is asleep.",
    "Open full-screen settings",
  ),
  PermissionInfo(
    "batteryOptimization",
    "Unrestricted battery",
    "Stops Android from putting Nudge to sleep, so alarms still ring after the app is closed or the phone idles.",
    "Allow unrestricted battery",
  ),
)

/** The first permission that is not granted, or null when everything is granted (or status is unknown). */
fun firstMissing(status: Map<String, Boolean>?): PermissionInfo? =
  status?.let { s -> PERMISSIONS.firstOrNull { s[it.key] != true } }

fun grantedCount(status: Map<String, Boolean>?): Int =
  status?.let { s -> PERMISSIONS.count { s[it.key] == true } } ?: 0

/** Extra steps some phone makers need so a background app is not stopped. */
private val TIPS = mapOf(
  "xiaomi" to listOf("Open Settings, Apps, Manage apps, Nudge.", "Turn on Autostart.", "Set Battery saver to No restrictions."),
  "redmi" to listOf("Open Settings, Apps, Manage apps, Nudge.", "Turn on Autostart.", "Set Battery saver to No restrictions."),
  "poco" to listOf("Open Settings, Apps, Manage apps, Nudge.", "Turn on Autostart.", "Set Battery saver to No restrictions."),
  "samsung" to listOf(
    "Open Settings, Battery, Background usage limits.",
    "Make sure Nudge is not under Sleeping apps or Deep sleeping apps.",
    "Turn off Put unused apps to sleep for Nudge.",
  ),
  "oppo" to listOf("Open Settings, Battery, Nudge.", "Allow background activity and auto launch."),
  "realme" to listOf("Open Settings, Battery, Nudge.", "Allow background activity and auto launch."),
  "oneplus" to listOf(
    "Open Settings, Battery, Battery optimization, Nudge.",
    "Choose Don\u2019t optimize, and allow auto launch.",
  ),
  "vivo" to listOf("Open Settings, Battery, Background power consumption.", "Allow Nudge to run in the background."),
  "huawei" to listOf(
    "Open Settings, Battery, App launch, Nudge.",
    "Switch to Manage manually and allow all three options.",
  ),
  "honor" to listOf(
    "Open Settings, Battery, App launch, Nudge.",
    "Switch to Manage manually and allow all three options.",
  ),
)

private val GENERIC_TIPS = listOf(
  "Do not swipe Nudge away with a \u201Cclear all\u201D or \u201Coptimize\u201D cleaner app.",
  "If alarms are ever late, look for Autostart or Background activity for Nudge in system settings.",
)

data class Tips(val title: String, val steps: List<String>)

fun tipsFor(manufacturer: String): Tips {
  val key = TIPS.keys.firstOrNull { manufacturer.contains(it) }
  return if (key != null) {
    Tips("On ${manufacturer.replaceFirstChar { it.uppercase() }} phones", TIPS.getValue(key) + GENERIC_TIPS.first())
  } else {
    Tips("Keeping alarms reliable", GENERIC_TIPS)
  }
}
