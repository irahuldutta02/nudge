import { dateKey, parseDateKey } from './model';

/**
 * Next time an alarm rings after `nowMs`, or null if it never will. Pure function, mirrored in
 * Kotlin (NextTrigger.kt) which does the real scheduling; this copy powers the editor preview and
 * is the one with unit tests.
 *
 * Rules: dates (if any) win; else `freq` ('daily' | 'monthly' | 'yearly', every `interval` units from
 * `anchor`) or weekly `days`; no freq, days or dates means one-time (today if still ahead, else
 * tomorrow); nothing rings after `endDate`; a skipped date is ignored; a pending snooze can ring earlier.
 *
 * @param {Pick<import('../../../modules/nudge-native').Alarm, 'hour'|'minute'|'days'|'dates'|'enabled'> &
 *   Partial<import('../../../modules/nudge-native').Alarm>} alarm
 * @param {number} nowMs
 * @returns {number|null}
 */
export function nextTrigger(alarm, nowMs) {
  if (alarm.enabled === false) return null;
  const base = nextOccurrence(alarm, nowMs);
  const snooze = alarm.snoozedUntil && alarm.snoozedUntil > nowMs ? alarm.snoozedUntil : null;
  if (base == null) return snooze;
  if (snooze == null) return base;
  return Math.min(base, snooze);
}

/** The next scheduled occurrence ignoring any snooze. */
export function nextOccurrence(alarm, nowMs) {
  const at = (date) =>
    new Date(date.getFullYear(), date.getMonth(), date.getDate(), alarm.hour, alarm.minute).getTime();

  if (alarm.dates && alarm.dates.length > 0) {
    for (const key of [...alarm.dates].sort()) {
      const t = at(parseDateKey(key));
      if (t > nowMs && key !== alarm.skipDate) return t;
    }
    return null;
  }

  const freq = alarm.freq ?? '';
  const days = alarm.days ?? 0;
  const interval = Math.max(1, alarm.interval ?? 1);
  const now = new Date(nowMs);
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  const anchor = alarm.anchor ? parseDateKey(alarm.anchor) : null;
  const start = anchor && anchor > today ? anchor : today;

  // A skipped occurrence needs one more period of look-ahead to find the one after it.
  const reach = horizonDays(freq, interval) * (alarm.skipDate ? 2 : 1);
  for (let offset = 0; offset <= reach; offset++) {
    const d = new Date(start.getFullYear(), start.getMonth(), start.getDate() + offset);
    const key = dateKey(d);
    if (alarm.endDate && key > alarm.endDate) return null;
    const t = at(d);
    if (t <= nowMs || key === alarm.skipDate) continue;
    if (matches(d, { freq, days, interval, anchor: anchor ?? start })) return t;
  }
  return null;
}

/** How many days ahead a search has to look to be sure it finds the next match. */
function horizonDays(freq, interval) {
  if (freq === 'daily') return interval + 1;
  if (freq === 'monthly') return 31 * interval + 62;
  if (freq === 'yearly') return 366 * interval + 7;
  return 7 * interval + 7;
}

const dayNumber = (d) => Math.round(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()) / 86400000);
const daysInMonth = (y, m) => new Date(y, m + 1, 0).getDate();

/** Whether `d` is a ring day. Never before the anchor; the anchor also fixes every-N phases. */
function matches(d, { freq, days, interval, anchor }) {
  if (d < anchor) return false;
  if (freq === 'daily') return (dayNumber(d) - dayNumber(anchor)) % interval === 0;
  if (freq === 'monthly') {
    const months = (d.getFullYear() - anchor.getFullYear()) * 12 + d.getMonth() - anchor.getMonth();
    // A 31st alarm rings on the last day of shorter months.
    const day = Math.min(anchor.getDate(), daysInMonth(d.getFullYear(), d.getMonth()));
    return months % interval === 0 && d.getDate() === day;
  }
  if (freq === 'yearly') {
    const years = d.getFullYear() - anchor.getFullYear();
    // Feb 29 rings on Feb 28 in non-leap years.
    const day = Math.min(anchor.getDate(), daysInMonth(d.getFullYear(), anchor.getMonth()));
    return years % interval === 0 && d.getMonth() === anchor.getMonth() && d.getDate() === day;
  }
  // Weekly days (or one-time when no days). JS getDay(): Sunday = 0; native bitmask: Monday = bit 0.
  if (days === 0) return true;
  if (!(days & (1 << ((d.getDay() + 6) % 7)))) return false;
  const monday = (x) => dayNumber(x) - ((x.getDay() + 6) % 7);
  return ((monday(d) - monday(anchor)) / 7) % interval === 0;
}
