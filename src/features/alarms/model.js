/** Shared alarm constants and display helpers. Types live in modules/nudge-native/index.js. */

export const RING_FULL = 0;
export const RING_NOTIFICATION = 1;
export const RING_SILENT = 2;

export const RING_STYLES = [
  { value: RING_FULL, label: 'Full screen', hint: 'Takes over the screen, even when locked' },
  { value: RING_NOTIFICATION, label: 'Notification', hint: 'Rings with a heads-up notification' },
  { value: RING_SILENT, label: 'Silent', hint: 'Only shows a notification, no sound' },
];

/** Monday-first, matching the native bitmask (Mon = bit 0 ... Sun = bit 6). */
export const DAYS = [
  { bit: 1, short: 'M', name: 'Monday', abbr: 'Mon' },
  { bit: 2, short: 'T', name: 'Tuesday', abbr: 'Tue' },
  { bit: 4, short: 'W', name: 'Wednesday', abbr: 'Wed' },
  { bit: 8, short: 'T', name: 'Thursday', abbr: 'Thu' },
  { bit: 16, short: 'F', name: 'Friday', abbr: 'Fri' },
  { bit: 32, short: 'S', name: 'Saturday', abbr: 'Sat' },
  { bit: 64, short: 'S', name: 'Sunday', abbr: 'Sun' },
];

export const WEEKDAYS = 1 | 2 | 4 | 8 | 16;
export const WEEKEND = 32 | 64;
export const EVERY_DAY = 127;

export const SNOOZE_OPTIONS = [0, 5, 10, 15, 30];

/** @returns {Partial<import('../../../modules/nudge-native').Alarm>} */
export function newAlarmDefaults(snoozeMinutes = 10) {
  const now = new Date();
  return {
    id: 0,
    groupId: null,
    label: '',
    hour: now.getHours(),
    minute: now.getMinutes(),
    days: 0,
    dates: [],
    freq: '',
    interval: 1,
    anchor: dateKey(now),
    endDate: '',
    enabled: true,
    ringStyle: RING_FULL,
    soundUri: null,
    vibrate: true,
    snoozeMinutes,
  };
}

const pad = (n) => String(n).padStart(2, '0');

/** Local yyyy-MM-dd for a Date. */
export function dateKey(d) {
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

/** Parses yyyy-MM-dd as a local date (never UTC, which would shift the day). */
export function parseDateKey(key) {
  const [y, m, d] = key.split('-').map(Number);
  return new Date(y, m - 1, d);
}

/** "7:05 AM" or "07:05" depending on the device's locale. */
export function formatTime(hour, minute) {
  return new Date(2000, 0, 1, hour, minute).toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
}

/** Splits "7:05 AM" into the clock and its AM/PM suffix, so the suffix can be drawn smaller. */
export function splitTime(text) {
  const m = text.match(/^(.*?)\s*([AaPp]\.?\s?[Mm]\.?)$/);
  return m ? { clock: m[1], period: m[2].replace(/\./g, '').toUpperCase() } : { clock: text, period: '' };
}

/** Repeat modes shown in the editor, in display order. */
export const REPEAT_MODES = [
  { value: 'once', label: 'Once' },
  { value: 'daily', label: 'Daily' },
  { value: 'week', label: 'Weekly' },
  { value: 'monthly', label: 'Monthly' },
  { value: 'yearly', label: 'Yearly' },
  { value: 'dates', label: 'Custom dates' },
];

/** The editor's repeat mode for a saved alarm. */
export function repeatModeOf(alarm) {
  if (alarm.dates?.length) return 'dates';
  if (alarm.freq) return alarm.freq;
  return alarm.days ? 'week' : 'once';
}

/**
 * The alarm fields that make `mode` active, clearing the ones that belong to other modes. `base` is
 * the alarm being edited; it supplies the anchor date and the current weekdays.
 */
export function repeatPatch(mode, base) {
  const anchor = base.anchor || dateKey(new Date());
  const clear = { repeatMode: mode, freq: '', days: 0, dates: [] };
  switch (mode) {
    case 'daily':
    case 'monthly':
    case 'yearly':
      return { ...clear, freq: mode, anchor };
    case 'week': {
      const bit = 1 << ((parseDateKey(anchor).getDay() + 6) % 7);
      return { ...clear, days: base.days || bit, anchor };
    }
    case 'dates':
      return { ...clear, dates: base.dates ?? [], interval: 1, endDate: '' };
    default:
      return { ...clear, interval: 1, endDate: '' };
  }
}

const UNITS = { daily: 'day', week: 'week', monthly: 'month', yearly: 'year' };

/** "Weekdays", "Mon, Wed", "Every day", "Every 2 weeks", "Monthly on the 5th", "3 dates", "Once". */
export function repeatSummary(alarm) {
  const n = alarm.interval ?? 1;
  const mode = repeatModeOf(alarm);
  const until = alarm.endDate
    ? ` until ${parseDateKey(alarm.endDate).toLocaleDateString([], { month: 'short', day: 'numeric', year: 'numeric' })}`
    : '';
  if (mode === 'daily') return `${n === 1 ? 'Every day' : `Every ${n} days`}${until}`;
  if (mode === 'monthly') {
    const day = ordinal(parseDateKey(alarm.anchor).getDate());
    return `${n === 1 ? 'Monthly' : `Every ${n} months`} on the ${day}${until}`;
  }
  if (mode === 'yearly') {
    const d = parseDateKey(alarm.anchor).toLocaleDateString([], { month: 'short', day: 'numeric' });
    return `${n === 1 ? 'Yearly' : `Every ${n} years`} on ${d}${until}`;
  }
  if (mode === 'week' && n > 1) return `Every ${n} weeks: ${dayList(alarm.days)}${until}`;
  if (mode === 'week' && until) return `${weeklySummary(alarm.days)}${until}`;
  return legacySummary(alarm);
}

/** 1 -> "1st", 22 -> "22nd", 13 -> "13th". */
export function ordinal(n) {
  const v = n % 100;
  if (v >= 11 && v <= 13) return `${n}th`;
  return `${n}${['th', 'st', 'nd', 'rd'][n % 10] ?? 'th'}`;
}

/** "day" / "week" / "month" / "year" for a repeat mode, for "Every N ..." labels. */
export function intervalUnit(mode) {
  return UNITS[mode];
}

function dayList(d) {
  return DAYS.filter((x) => d & x.bit)
    .map((x) => x.abbr)
    .join(', ');
}

function weeklySummary(d) {
  if (d === EVERY_DAY) return 'Every day';
  if (d === WEEKDAYS) return 'Weekdays';
  if (d === WEEKEND) return 'Weekends';
  return dayList(d);
}

function legacySummary(alarm) {
  if (alarm.dates?.length) {
    const n = alarm.dates.length;
    if (n === 1) {
      return parseDateKey(alarm.dates[0]).toLocaleDateString([], { month: 'short', day: 'numeric' });
    }
    return `${n} dates`;
  }
  const d = alarm.days ?? 0;
  return d === 0 ? 'Once' : weeklySummary(d);
}

/** "in 2 h 5 min", "in 12 min", "in 3 days" for the next-ring line. */
export function formatCountdown(nextMs, nowMs = Date.now()) {
  const mins = Math.max(0, Math.round((nextMs - nowMs) / 60000));
  if (mins < 1) return 'in under a minute';
  if (mins < 60) return `in ${mins} min`;
  const hours = Math.floor(mins / 60);
  if (hours < 24) {
    const rest = mins % 60;
    return rest ? `in ${hours} h ${rest} min` : `in ${hours} h`;
  }
  const days = Math.floor(hours / 24);
  return `in ${days} ${days === 1 ? 'day' : 'days'}`;
}

/** "Tomorrow 7:00 AM", "Mon 7:00 AM" style label for a ring time. */
export function formatNext(nextMs, nowMs = Date.now()) {
  const next = new Date(nextMs);
  const today = dateKey(new Date(nowMs));
  const tomorrow = dateKey(new Date(nowMs + 86400000));
  const key = dateKey(next);
  const time = next.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
  if (key === today) return `Today ${time}`;
  if (key === tomorrow) return `Tomorrow ${time}`;
  return `${next.toLocaleDateString([], { weekday: 'short', month: 'short', day: 'numeric' })} ${time}`;
}
