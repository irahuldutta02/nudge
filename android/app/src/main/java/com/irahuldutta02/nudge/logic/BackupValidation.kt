package com.irahuldutta02.nudge.logic

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.LocalDate

const val BACKUP_APP = "nudge"
const val BACKUP_SCHEMA_VERSION = 1

private val DATE_RE = Regex("^\\d{4}-\\d{2}-\\d{2}$")

private fun JSONObject.isInt(key: String): Boolean {
  val v = opt(key)
  return v is Int || v is Long || (v is Double && v == Math.floor(v) && !v.isInfinite())
}

/** Problems with a parsed backup, written for the user (empty = valid). */
fun validateBackup(b: JSONObject?): List<String> {
  if (b == null || b.optString("app") != BACKUP_APP) return listOf("This file is not a Nudge backup.")
  if (!b.isInt("schemaVersion") || b.getInt("schemaVersion") < 1) {
    return listOf("The backup has no valid version number.")
  }
  if (b.getInt("schemaVersion") > BACKUP_SCHEMA_VERSION) {
    return listOf("This backup was made by a newer version of Nudge. Update the app and try again.")
  }
  val alarms = b.optJSONArray("alarms") ?: return listOf("The backup has no alarm list.")
  if (b.has("groups") && b.optJSONArray("groups") == null) return listOf("The backup has an invalid group list.")

  val problems = ArrayList<String>()
  val groupIds = HashSet<Int>()
  val groups = b.optJSONArray("groups") ?: JSONArray()
  for (i in 0 until groups.length()) {
    val n = i + 1
    val g = groups.optJSONObject(i)
    if (g == null) {
      problems.add("Group $n: not an object.")
      continue
    }
    if (!g.isInt("id")) problems.add("Group $n: missing id.") else groupIds.add(g.getInt("id"))
    if (g.optString("name").isBlank()) problems.add("Group $n: missing name.")
  }

  for (i in 0 until alarms.length()) {
    val n = i + 1
    val a = alarms.optJSONObject(i)
    if (a == null) {
      problems.add("Alarm $n: not an object.")
      continue
    }
    if (!a.isInt("hour") || a.getInt("hour") !in 0..23) problems.add("Alarm $n: hour must be 0 to 23.")
    if (!a.isInt("minute") || a.getInt("minute") !in 0..59) problems.add("Alarm $n: minute must be 0 to 59.")
    if (a.has("days") && (!a.isInt("days") || a.getInt("days") !in 0..127)) problems.add("Alarm $n: invalid repeat days.")
    if (a.has("ringStyle") && !(a.isInt("ringStyle") && a.getInt("ringStyle") in 0..2)) {
      problems.add("Alarm $n: invalid ring style.")
    }
    if (a.has("dismissAction") && !(a.isInt("dismissAction") && a.getInt("dismissAction") in 0..3)) {
      problems.add("Alarm $n: invalid dismiss action.")
    }
    if (a.has("volume") && !(a.isInt("volume") && a.getInt("volume") in 0..100)) {
      problems.add("Alarm $n: volume must be 0 to 100.")
    }
    if (a.has("ignoreDnd") && a.opt("ignoreDnd") !is Boolean) problems.add("Alarm $n: invalid Do Not Disturb setting.")
    if (a.has("dates")) {
      val dates = a.optJSONArray("dates")
      val bad = dates == null || (0 until dates.length()).any { (dates.opt(it) as? String)?.let(DATE_RE::matches) != true }
      if (bad) problems.add("Alarm $n: dates must be yyyy-mm-dd.")
    }
    if (a.has("freq") && a.opt("freq") !in listOf("", "daily", "monthly", "yearly")) {
      problems.add("Alarm $n: invalid repeat frequency.")
    }
    if (a.has("interval") && (!a.isInt("interval") || a.getInt("interval") !in 1..99)) {
      problems.add("Alarm $n: repeat interval must be 1 to 99.")
    }
    for (k in listOf("anchor", "endDate")) {
      val v = a.opt(k)
      if (a.has(k) && v != "" && !(v is String && DATE_RE.matches(v))) problems.add("Alarm $n: $k must be yyyy-mm-dd.")
    }
    if (a.has("label") && a.opt("label") !is String) problems.add("Alarm $n: invalid label.")
    if (a.has("snoozeMinutes") && !(a.isInt("snoozeMinutes") && a.getInt("snoozeMinutes") in 0..120)) {
      problems.add("Alarm $n: invalid snooze length.")
    }
    if (a.has("groupId") && !a.isNull("groupId") && !(a.isInt("groupId") && a.getInt("groupId") in groupIds)) {
      problems.add("Alarm $n: refers to a group that is not in the file.")
    }
  }
  return problems
}

sealed interface ParsedBackup {
  data class Ok(val alarms: Int, val groups: Int) : ParsedBackup
  data class Invalid(val problems: List<String>) : ParsedBackup
}

fun parseBackup(text: String): ParsedBackup {
  val data = try {
    JSONObject(text)
  } catch (e: JSONException) {
    return ParsedBackup.Invalid(listOf("This file is not valid JSON."))
  }
  val problems = validateBackup(data)
  if (problems.isNotEmpty()) return ParsedBackup.Invalid(problems)
  return ParsedBackup.Ok(data.getJSONArray("alarms").length(), data.optJSONArray("groups")?.length() ?: 0)
}

fun backupFileName(now: LocalDate = LocalDate.now()): String = "nudge-backup-${dateKey(now)}.json"
