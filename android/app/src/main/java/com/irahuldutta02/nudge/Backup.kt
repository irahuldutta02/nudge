package com.irahuldutta02.nudge

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Versioned JSON backup. The JS side validates the file before it gets here (src/features/backup);
 * this side still tolerates missing fields so an old backup never crashes an import.
 */
object Backup {
  const val SCHEMA_VERSION = 1

  fun export(ctx: Context): String {
    val db = AlarmDb.get(ctx)
    val alarms = JSONArray()
    for (a in db.alarms()) {
      // Snooze state is transient, so it is not part of a backup.
      alarms.put(a.copy(snoozedUntil = 0, skipDate = null).toJson())
    }
    val groups = JSONArray()
    for (g in db.groups()) groups.put(g.toJson())
    return JSONObject()
      .put("app", "nudge")
      .put("schemaVersion", SCHEMA_VERSION)
      .put("exportedAt", System.currentTimeMillis())
      .put("groups", groups)
      .put("alarms", alarms)
      .toString(2)
  }

  /** mode is "replace" (wipe, then load) or "merge" (add, skipping alarms that already exist). */
  fun import(ctx: Context, json: String, mode: String): JSONObject {
    val root = JSONObject(json)
    val db = AlarmDb.get(ctx)
    val groupsIn = root.optJSONArray("groups") ?: JSONArray()
    val alarmsIn = root.optJSONArray("alarms") ?: JSONArray()

    if (mode == "replace") {
      for (a in db.alarms()) AlarmScheduler.cancel(ctx, a.id)
      db.clearAll()
    }

    val existing = db.alarms().map { Triple(it.hour, it.minute, it.label) to it }
    val groupMap = HashMap<Long, Long>()
    val existingGroups = db.groups()
    var groupsAdded = 0
    for (i in 0 until groupsIn.length()) {
      val g = AlarmGroup.fromJson(groupsIn.getJSONObject(i))
      val match = if (mode == "merge") existingGroups.firstOrNull { it.name == g.name } else null
      groupMap[g.id] = match?.id ?: db.upsertGroup(g.copy(id = 0)).also { groupsAdded++ }
    }

    var added = 0
    var skipped = 0
    for (i in 0 until alarmsIn.length()) {
      val a = Alarm.fromJson(alarmsIn.getJSONObject(i))
      val duplicate = mode == "merge" && existing.any { (key, e) ->
        key == Triple(a.hour, a.minute, a.label) && e.days == a.days && e.dates == a.dates &&
          e.freq == a.freq && e.interval == a.interval && e.anchor == a.anchor && e.endDate == a.endDate
      }
      if (duplicate) {
        skipped++
        continue
      }
      val gid = a.groupId?.let { groupMap[it] }
      val id = db.upsertAlarm(a.copy(id = 0, groupId = gid, snoozedUntil = 0, skipDate = null))
      if (a.enabled) AlarmScheduler.schedule(ctx, a.copy(id = id))
      added++
    }
    // A backup can hold an empty group, and a merge can skip every alarm of a new one.
    groupsAdded = (groupsAdded - db.deleteEmptyGroups()).coerceAtLeast(0)
    return JSONObject().put("alarms", added).put("groups", groupsAdded).put("skipped", skipped)
  }
}
