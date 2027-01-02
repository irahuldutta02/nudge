package com.irahuldutta02.nudge

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Every alarm and group mutation goes through here so the database and AlarmManager never disagree. */
object AlarmStore {
  fun listJson(ctx: Context): String {
    val now = System.currentTimeMillis()
    val db = AlarmDb.get(ctx)
    val alarms = JSONArray()
    for (a in db.alarms()) {
      alarms.put(a.toJson().put("next", NextTrigger.compute(a, now) ?: JSONObject.NULL))
    }
    val groups = JSONArray()
    for (g in db.groups()) groups.put(g.toJson())
    return JSONObject().put("alarms", alarms).put("groups", groups).toString()
  }

  /** Saves an edited alarm. Editing clears any snooze or skip, since they referred to the old time. */
  fun save(ctx: Context, input: Alarm): Long {
    val a = input.copy(snoozedUntil = 0, skipDate = null)
    val db = AlarmDb.get(ctx)
    val oldGroup = if (a.id != 0L) db.alarm(a.id)?.groupId else null
    val id = db.upsertAlarm(a)
    // Moving the last alarm out of a group leaves nothing to keep the group for.
    if (oldGroup != null && oldGroup != a.groupId) db.deleteEmptyGroups(oldGroup)
    val saved = a.copy(id = id)
    if (saved.enabled) AlarmScheduler.schedule(ctx, saved) else AlarmScheduler.cancel(ctx, id)
    return id
  }

  /** Deletes an alarm, and its group too when it was the last one in it. */
  fun delete(ctx: Context, id: Long) {
    AlarmScheduler.cancel(ctx, id)
    val db = AlarmDb.get(ctx)
    val group = db.alarm(id)?.groupId
    db.deleteAlarm(id)
    if (group != null) db.deleteEmptyGroups(group)
  }

  fun setEnabled(ctx: Context, id: Long, enabled: Boolean) {
    val db = AlarmDb.get(ctx)
    val a = db.alarm(id) ?: return
    val updated = a.copy(enabled = enabled, snoozedUntil = 0, skipDate = null)
    db.upsertAlarm(updated)
    if (enabled) AlarmScheduler.schedule(ctx, updated) else AlarmScheduler.cancel(ctx, id)
  }

  /** Skips (or un-skips) the next occurrence of a repeating alarm. */
  fun skipNext(ctx: Context, id: Long, skip: Boolean) {
    val db = AlarmDb.get(ctx)
    val a = db.alarm(id) ?: return
    if (!a.isRepeating) return
    val updated = if (skip) {
      val next = NextTrigger.occurrence(a.copy(skipDate = null), System.currentTimeMillis())
      a.copy(skipDate = next?.let { NextTrigger.dateOf(it) })
    } else {
      a.copy(skipDate = null)
    }
    db.upsertAlarm(updated)
    AlarmScheduler.schedule(ctx, updated)
  }

  fun snooze(ctx: Context, id: Long) {
    val db = AlarmDb.get(ctx)
    val a = db.alarm(id) ?: return
    if (a.snoozeMinutes <= 0) return
    val updated = a.copy(enabled = true, snoozedUntil = System.currentTimeMillis() + a.snoozeMinutes * 60_000L)
    db.upsertAlarm(updated)
    AlarmScheduler.schedule(ctx, updated)
  }

  fun saveGroup(ctx: Context, g: AlarmGroup): Long = AlarmDb.get(ctx).upsertGroup(g)

  /** Creates a group with its alarms in one go (used by "generate N alarms"). Returns the group id. */
  fun createGroupWithAlarms(ctx: Context, group: AlarmGroup, alarms: List<Alarm>): Long {
    val gid = AlarmDb.get(ctx).upsertGroup(group.copy(id = 0))
    for (a in alarms) save(ctx, a.copy(id = 0, groupId = gid, enabled = true))
    return gid
  }

  /**
   * Saves a group's settings. With [regenerated] the member alarms are replaced by those (new schedule);
   * without it every member keeps its own time and gets [template]'s repeat, sound, ring, volume, dismiss
   * and snooze settings. A member whose label starts with the old name follows the rename.
   */
  fun updateGroupSettings(ctx: Context, group: AlarmGroup, template: Alarm, regenerated: List<Alarm>?) {
    val db = AlarmDb.get(ctx)
    val old = db.groups().firstOrNull { it.id == group.id }
    db.upsertGroup(group)
    val members = db.alarms().filter { it.groupId == group.id }
    if (regenerated != null) {
      // New ones first: deleting the last member would delete the group.
      for (a in regenerated) save(ctx, a.copy(id = 0, groupId = group.id, enabled = group.enabled))
      for (m in members) delete(ctx, m.id)
      return
    }
    for (m in members) {
      val label = if (old != null && old.name != group.name && m.label.startsWith(old.name)) group.name + m.label.removePrefix(old.name) else m.label
      save(ctx, m.copy(
        label = label,
        days = template.days, dates = template.dates, freq = template.freq, interval = template.interval,
        anchor = template.anchor, endDate = template.endDate,
        ringStyle = template.ringStyle, soundUri = template.soundUri, vibrate = template.vibrate,
        ignoreDnd = template.ignoreDnd, volume = template.volume, dismissAction = template.dismissAction,
        snoozeMinutes = template.snoozeMinutes,
      ))
    }
  }

  fun deleteGroup(ctx: Context, id: Long, deleteAlarms: Boolean) {
    val db = AlarmDb.get(ctx)
    for (a in db.alarms().filter { it.groupId == id }) {
      if (deleteAlarms) delete(ctx, a.id) else db.upsertAlarm(a.copy(groupId = null))
    }
    db.deleteGroupRow(id)
  }

  fun setGroupEnabled(ctx: Context, id: Long, enabled: Boolean) {
    val db = AlarmDb.get(ctx)
    val g = db.groups().firstOrNull { it.id == id } ?: return
    db.upsertGroup(g.copy(enabled = enabled))
    for (a in db.alarms().filter { it.groupId == id }) setEnabled(ctx, a.id, enabled)
  }

  fun assign(ctx: Context, ids: List<Long>, groupId: Long?) {
    val db = AlarmDb.get(ctx)
    for (id in ids) db.alarm(id)?.let { db.upsertAlarm(it.copy(groupId = groupId)) }
  }

  /**
   * "Skip today" for a group: every member that would still ring today is skipped for today, and a
   * ring in progress from this group is stopped. A one-time alarm is switched off and marked with
   * today's date, so [undoGroupToday] can tell it from one the user turned off. Returns how many
   * alarms were affected.
   */
  fun dismissGroupToday(ctx: Context, id: Long): Int {
    val db = AlarmDb.get(ctx)
    val now = System.currentTimeMillis()
    val today = NextTrigger.dateOf(now)
    var count = 0
    for (a in db.alarms().filter { it.groupId == id && it.enabled }) {
      val next = NextTrigger.compute(a, now) ?: continue
      if (NextTrigger.dateOf(next) != today) continue
      count++
      val updated = if (a.isRepeating) {
        a.copy(skipDate = today, snoozedUntil = 0)
      } else {
        a.copy(enabled = false, skipDate = today, snoozedUntil = 0)
      }
      db.upsertAlarm(updated)
      AlarmScheduler.schedule(ctx, updated)
    }
    val ringing = RingService.ringingId
    if (ringing != null && db.alarm(ringing)?.groupId == id) RingService.dismiss(ctx)
    return count
  }

  /**
   * Undoes [dismissGroupToday]: members skipped for today ring again. A skipped one-time alarm is
   * switched back on only if its time has not passed yet. Returns how many alarms were restored.
   */
  fun undoGroupToday(ctx: Context, id: Long): Int {
    val db = AlarmDb.get(ctx)
    val now = System.currentTimeMillis()
    val today = NextTrigger.dateOf(now)
    var count = 0
    for (a in db.alarms().filter { it.groupId == id && it.skipDate == today }) {
      val cleared = a.copy(skipDate = null)
      val restored = if (!a.enabled) cleared.copy(enabled = true) else cleared
      val updated = if (NextTrigger.compute(restored, now) != null) restored else cleared
      db.upsertAlarm(updated)
      AlarmScheduler.schedule(ctx, updated)
      count++
    }
    return count
  }

  /** After an alarm rings: clear stale skip/snooze, schedule the next occurrence, retire one-timers. */
  fun afterFire(ctx: Context, alarm: Alarm) {
    val db = AlarmDb.get(ctx)
    val now = System.currentTimeMillis()
    val today = NextTrigger.dateOf(now)
    val cleaned = alarm.copy(
      snoozedUntil = 0,
      skipDate = alarm.skipDate?.takeIf { it > today },
    )
    // A one-time alarm has no next ring once it has fired; the search would otherwise offer tomorrow.
    val next = if (alarm.isRepeating) NextTrigger.compute(cleaned, now) else null
    val final = if (next == null) cleaned.copy(enabled = false) else cleaned
    db.upsertAlarm(final)
    if (next != null) AlarmScheduler.schedule(ctx, final) else AlarmScheduler.cancel(ctx, final.id)
  }

  /**
   * Deletes an alarm that has rung for the last time: a one-time alarm, or a repeating one whose
   * dates or end date have all passed. Its group goes with the last alarm in it. Called once the ring
   * is finished (not while it can still be snoozed), so a ring in progress can always find its alarm.
   */
  fun retireIfFinished(ctx: Context, id: Long) {
    if (id < 0) return
    val a = AlarmDb.get(ctx).alarm(id) ?: return
    if (a.snoozedUntil > System.currentTimeMillis()) return
    if (!a.isRepeating) {
      // A one-time alarm is switched off when it fires, so an off one here has rung and is done.
      if (!a.enabled) delete(ctx, id)
      return
    }
    if (NextTrigger.occurrence(a.copy(skipDate = null), System.currentTimeMillis()) != null) return
    delete(ctx, id)
  }
}
