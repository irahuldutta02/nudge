package com.irahuldutta02.nudge

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray

/**
 * SQLite store shared by the JS bridge and the Kotlin receivers/services, so alarms keep working
 * when the JS runtime is not running. The schema version is SQLite's `user_version`; add a branch to
 * [onUpgrade] for each new version and bump [VERSION].
 */
class AlarmDb private constructor(context: Context) : SQLiteOpenHelper(context, "nudge.db", null, VERSION) {
  override fun onCreate(db: SQLiteDatabase) {
    db.execSQL(
      """CREATE TABLE alarms (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        group_id INTEGER,
        label TEXT NOT NULL DEFAULT '',
        hour INTEGER NOT NULL,
        minute INTEGER NOT NULL,
        days INTEGER NOT NULL DEFAULT 0,
        dates TEXT NOT NULL DEFAULT '[]',
        freq TEXT NOT NULL DEFAULT '',
        repeat_interval INTEGER NOT NULL DEFAULT 1,
        anchor TEXT NOT NULL DEFAULT '',
        end_date TEXT NOT NULL DEFAULT '',
        enabled INTEGER NOT NULL DEFAULT 1,
        ring_style INTEGER NOT NULL DEFAULT 0,
        sound_uri TEXT,
        vibrate INTEGER NOT NULL DEFAULT 1,
        ignore_dnd INTEGER NOT NULL DEFAULT 1,
        volume INTEGER NOT NULL DEFAULT 0,
        dismiss_action INTEGER NOT NULL DEFAULT 0,
        snooze_minutes INTEGER NOT NULL DEFAULT 10,
        skip_date TEXT,
        snoozed_until INTEGER NOT NULL DEFAULT 0,
        created_at INTEGER NOT NULL
      )""",
    )
    db.execSQL("CREATE INDEX idx_alarms_group ON alarms(group_id)")
    db.execSQL(
      """CREATE TABLE alarm_groups (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        name TEXT NOT NULL,
        enabled INTEGER NOT NULL DEFAULT 1,
        created_at INTEGER NOT NULL
      )""",
    )
  }

  override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
    // Migrations run in order, one block per version.
    if (oldVersion < 2) {
      db.execSQL("ALTER TABLE alarms ADD COLUMN freq TEXT NOT NULL DEFAULT ''")
      db.execSQL("ALTER TABLE alarms ADD COLUMN repeat_interval INTEGER NOT NULL DEFAULT 1")
      db.execSQL("ALTER TABLE alarms ADD COLUMN anchor TEXT NOT NULL DEFAULT ''")
      db.execSQL("ALTER TABLE alarms ADD COLUMN end_date TEXT NOT NULL DEFAULT ''")
    }
    if (oldVersion < 3) {
      db.execSQL("ALTER TABLE alarms ADD COLUMN ignore_dnd INTEGER NOT NULL DEFAULT 1")
      db.execSQL("ALTER TABLE alarms ADD COLUMN volume INTEGER NOT NULL DEFAULT 0")
      db.execSQL("ALTER TABLE alarms ADD COLUMN dismiss_action INTEGER NOT NULL DEFAULT 0")
    }
  }

  private fun readAlarm(c: Cursor) = Alarm(
    id = c.getLong(c.getColumnIndexOrThrow("id")),
    groupId = c.getColumnIndexOrThrow("group_id").let { if (c.isNull(it)) null else c.getLong(it) },
    label = c.getString(c.getColumnIndexOrThrow("label")),
    hour = c.getInt(c.getColumnIndexOrThrow("hour")),
    minute = c.getInt(c.getColumnIndexOrThrow("minute")),
    days = c.getInt(c.getColumnIndexOrThrow("days")),
    dates = JSONArray(c.getString(c.getColumnIndexOrThrow("dates"))).let { a ->
      (0 until a.length()).map { a.getString(it) }
    },
    freq = c.getString(c.getColumnIndexOrThrow("freq")),
    interval = c.getInt(c.getColumnIndexOrThrow("repeat_interval")),
    anchor = c.getString(c.getColumnIndexOrThrow("anchor")),
    endDate = c.getString(c.getColumnIndexOrThrow("end_date")),
    enabled = c.getInt(c.getColumnIndexOrThrow("enabled")) == 1,
    ringStyle = c.getInt(c.getColumnIndexOrThrow("ring_style")),
    soundUri = c.getColumnIndexOrThrow("sound_uri").let { if (c.isNull(it)) null else c.getString(it) },
    vibrate = c.getInt(c.getColumnIndexOrThrow("vibrate")) == 1,
    ignoreDnd = c.getInt(c.getColumnIndexOrThrow("ignore_dnd")) == 1,
    volume = c.getInt(c.getColumnIndexOrThrow("volume")),
    dismissAction = c.getInt(c.getColumnIndexOrThrow("dismiss_action")),
    snoozeMinutes = c.getInt(c.getColumnIndexOrThrow("snooze_minutes")),
    skipDate = c.getColumnIndexOrThrow("skip_date").let { if (c.isNull(it)) null else c.getString(it) },
    snoozedUntil = c.getLong(c.getColumnIndexOrThrow("snoozed_until")),
    createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
  )

  private fun values(a: Alarm) = ContentValues().apply {
    if (a.id != 0L) put("id", a.id)
    if (a.groupId == null) putNull("group_id") else put("group_id", a.groupId)
    put("label", a.label)
    put("hour", a.hour)
    put("minute", a.minute)
    put("days", a.days)
    put("dates", JSONArray(a.dates).toString())
    put("freq", a.freq)
    put("repeat_interval", a.interval)
    put("anchor", a.anchor)
    put("end_date", a.endDate)
    put("enabled", if (a.enabled) 1 else 0)
    put("ring_style", a.ringStyle)
    if (a.soundUri == null) putNull("sound_uri") else put("sound_uri", a.soundUri)
    put("vibrate", if (a.vibrate) 1 else 0)
    put("ignore_dnd", if (a.ignoreDnd) 1 else 0)
    put("volume", a.volume)
    put("dismiss_action", a.dismissAction)
    put("snooze_minutes", a.snoozeMinutes)
    if (a.skipDate == null) putNull("skip_date") else put("skip_date", a.skipDate)
    put("snoozed_until", a.snoozedUntil)
    put("created_at", a.createdAt)
  }

  fun alarms(): List<Alarm> {
    val out = ArrayList<Alarm>()
    readableDatabase.query("alarms", null, null, null, null, null, "hour, minute, id").use { c ->
      while (c.moveToNext()) out.add(readAlarm(c))
    }
    return out
  }

  fun alarm(id: Long): Alarm? =
    readableDatabase.query("alarms", null, "id = ?", arrayOf(id.toString()), null, null, null).use { c ->
      if (c.moveToFirst()) readAlarm(c) else null
    }

  /** Inserts (id 0) or replaces. Returns the row id. */
  fun upsertAlarm(a: Alarm): Long =
    writableDatabase.insertWithOnConflict("alarms", null, values(a), SQLiteDatabase.CONFLICT_REPLACE)

  fun deleteAlarm(id: Long) {
    writableDatabase.delete("alarms", "id = ?", arrayOf(id.toString()))
  }

  fun groups(): List<AlarmGroup> {
    val out = ArrayList<AlarmGroup>()
    readableDatabase.query("alarm_groups", null, null, null, null, null, "created_at, id").use { c ->
      while (c.moveToNext()) {
        out.add(
          AlarmGroup(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            name = c.getString(c.getColumnIndexOrThrow("name")),
            enabled = c.getInt(c.getColumnIndexOrThrow("enabled")) == 1,
            createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
          ),
        )
      }
    }
    return out
  }

  fun upsertGroup(g: AlarmGroup): Long {
    val v = ContentValues().apply {
      if (g.id != 0L) put("id", g.id)
      put("name", g.name)
      put("enabled", if (g.enabled) 1 else 0)
      put("created_at", g.createdAt)
    }
    return writableDatabase.insertWithOnConflict("alarm_groups", null, v, SQLiteDatabase.CONFLICT_REPLACE)
  }

  fun deleteGroupRow(id: Long) {
    writableDatabase.delete("alarm_groups", "id = ?", arrayOf(id.toString()))
  }

  /** Deletes groups without alarms: only [id] if given, otherwise all of them. Returns how many went. */
  fun deleteEmptyGroups(id: Long? = null): Int {
    val empty = "NOT EXISTS (SELECT 1 FROM alarms WHERE alarms.group_id = alarm_groups.id)"
    return if (id == null) writableDatabase.delete("alarm_groups", empty, null)
    else writableDatabase.delete("alarm_groups", "id = ? AND $empty", arrayOf(id.toString()))
  }

  fun clearAll() {
    writableDatabase.delete("alarms", null, null)
    writableDatabase.delete("alarm_groups", null, null)
  }

  companion object {
    const val VERSION = 3

    @Volatile private var instance: AlarmDb? = null

    fun get(context: Context): AlarmDb =
      instance ?: synchronized(this) {
        instance ?: AlarmDb(context.applicationContext).also { instance = it }
      }
  }
}
