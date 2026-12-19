export const BACKUP_APP = 'nudge';
export const BACKUP_SCHEMA_VERSION = 1;

const isInt = (v) => Number.isInteger(v);
const DATE_RE = /^\d{4}-\d{2}-\d{2}$/;

/**
 * Checks a parsed backup before anything is imported. Returns a list of problems (empty = valid)
 * written for the user, e.g. "Alarm 3: hour must be 0 to 23".
 * @param {unknown} data
 * @returns {string[]}
 */
export function validateBackup(data) {
  if (data == null || typeof data !== 'object' || Array.isArray(data))
    return ['This file is not a Nudge backup.'];
  const b = /** @type {Record<string, any>} */ (data);
  if (b.app !== BACKUP_APP) return ['This file is not a Nudge backup.'];
  if (!isInt(b.schemaVersion) || b.schemaVersion < 1) return ['The backup has no valid version number.'];
  if (b.schemaVersion > BACKUP_SCHEMA_VERSION) {
    return ['This backup was made by a newer version of Nudge. Update the app and try again.'];
  }
  if (!Array.isArray(b.alarms)) return ['The backup has no alarm list.'];
  if (b.groups !== undefined && !Array.isArray(b.groups)) return ['The backup has an invalid group list.'];

  const problems = [];
  const groupIds = new Set();
  (b.groups ?? []).forEach((g, i) => {
    const n = i + 1;
    if (g == null || typeof g !== 'object') return problems.push(`Group ${n}: not an object.`);
    if (!isInt(g.id)) problems.push(`Group ${n}: missing id.`);
    if (typeof g.name !== 'string' || g.name.trim() === '') problems.push(`Group ${n}: missing name.`);
    groupIds.add(g.id);
  });

  b.alarms.forEach((a, i) => {
    const n = i + 1;
    if (a == null || typeof a !== 'object') return problems.push(`Alarm ${n}: not an object.`);
    if (!isInt(a.hour) || a.hour < 0 || a.hour > 23) problems.push(`Alarm ${n}: hour must be 0 to 23.`);
    if (!isInt(a.minute) || a.minute < 0 || a.minute > 59)
      problems.push(`Alarm ${n}: minute must be 0 to 59.`);
    if (a.days !== undefined && (!isInt(a.days) || a.days < 0 || a.days > 127)) {
      problems.push(`Alarm ${n}: invalid repeat days.`);
    }
    if (a.ringStyle !== undefined && ![0, 1, 2].includes(a.ringStyle)) {
      problems.push(`Alarm ${n}: invalid ring style.`);
    }
    if (a.dates !== undefined) {
      if (!Array.isArray(a.dates) || a.dates.some((d) => typeof d !== 'string' || !DATE_RE.test(d))) {
        problems.push(`Alarm ${n}: dates must be yyyy-mm-dd.`);
      }
    }
    if (a.freq !== undefined && !['', 'daily', 'monthly', 'yearly'].includes(a.freq)) {
      problems.push(`Alarm ${n}: invalid repeat frequency.`);
    }
    if (a.interval !== undefined && (!isInt(a.interval) || a.interval < 1 || a.interval > 99)) {
      problems.push(`Alarm ${n}: repeat interval must be 1 to 99.`);
    }
    for (const k of ['anchor', 'endDate']) {
      if (a[k] !== undefined && a[k] !== '' && (typeof a[k] !== 'string' || !DATE_RE.test(a[k]))) {
        problems.push(`Alarm ${n}: ${k} must be yyyy-mm-dd.`);
      }
    }
    if (a.label !== undefined && typeof a.label !== 'string') problems.push(`Alarm ${n}: invalid label.`);
    if (
      a.snoozeMinutes !== undefined &&
      (!isInt(a.snoozeMinutes) || a.snoozeMinutes < 0 || a.snoozeMinutes > 120)
    ) {
      problems.push(`Alarm ${n}: invalid snooze length.`);
    }
    if (a.groupId != null && !groupIds.has(a.groupId))
      problems.push(`Alarm ${n}: refers to a group that is not in the file.`);
  });

  return problems;
}

/**
 * Parses and validates backup text.
 * @param {string} text
 * @returns {{ ok: true, data: any, alarms: number, groups: number } | { ok: false, problems: string[] }}
 */
export function parseBackup(text) {
  let data;
  try {
    data = JSON.parse(text);
  } catch {
    return { ok: false, problems: ['This file is not valid JSON.'] };
  }
  const problems = validateBackup(data);
  if (problems.length > 0) return { ok: false, problems };
  return { ok: true, data, alarms: data.alarms.length, groups: (data.groups ?? []).length };
}

export function backupFileName(now = new Date()) {
  const p = (n) => String(n).padStart(2, '0');
  return `nudge-backup-${now.getFullYear()}-${p(now.getMonth() + 1)}-${p(now.getDate())}.json`;
}
