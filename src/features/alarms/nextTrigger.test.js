import { dateKey } from './model';
import { nextOccurrence, nextTrigger } from './nextTrigger';

// Wednesday 2026-03-11 at 10:00 local time.
const NOW = new Date(2026, 2, 11, 10, 0, 0).getTime();
const local = (y, m, d, h, min) => new Date(y, m - 1, d, h, min).getTime();
const base = { hour: 7, minute: 30, days: 0, dates: [], enabled: true };

describe('nextTrigger', () => {
  test('one-time alarm later today rings today', () => {
    expect(nextTrigger({ ...base, hour: 11, minute: 0 }, NOW)).toBe(local(2026, 3, 11, 11, 0));
  });

  test('one-time alarm whose time has passed rings tomorrow', () => {
    expect(nextTrigger(base, NOW)).toBe(local(2026, 3, 12, 7, 30));
  });

  test('an alarm exactly at the current time does not ring again immediately', () => {
    expect(nextTrigger({ ...base, hour: 10, minute: 0 }, NOW)).toBe(local(2026, 3, 12, 10, 0));
  });

  test('disabled alarms never ring', () => {
    expect(nextTrigger({ ...base, enabled: false }, NOW)).toBeNull();
  });

  test('weekly days pick the next matching weekday (Mon + Fri from Wednesday -> Friday)', () => {
    expect(nextTrigger({ ...base, days: 1 | 16 }, NOW)).toBe(local(2026, 3, 13, 7, 30));
  });

  test('weekly alarm on today with the time still ahead rings today', () => {
    // Wednesday = bit 4
    expect(nextTrigger({ ...base, days: 4, hour: 12, minute: 0 }, NOW)).toBe(local(2026, 3, 11, 12, 0));
  });

  test('weekly alarm on today with the time passed rings next week', () => {
    expect(nextTrigger({ ...base, days: 4 }, NOW)).toBe(local(2026, 3, 18, 7, 30));
  });

  test('Sunday maps to the last bit', () => {
    expect(nextTrigger({ ...base, days: 64 }, NOW)).toBe(local(2026, 3, 15, 7, 30));
  });

  test('crosses a month boundary', () => {
    const now = new Date(2026, 2, 31, 23, 0).getTime();
    expect(nextTrigger({ ...base, days: 127 }, now)).toBe(local(2026, 4, 1, 7, 30));
  });

  test('selected dates: picks the earliest future date, ignoring past ones', () => {
    const dates = ['2026-03-01', '2026-03-20', '2026-03-14'];
    expect(nextTrigger({ ...base, dates }, NOW)).toBe(local(2026, 3, 14, 7, 30));
  });

  test('selected dates all in the past means it never rings', () => {
    expect(nextTrigger({ ...base, dates: ['2026-03-01'] }, NOW)).toBeNull();
  });

  test('dates win over weekly days', () => {
    expect(nextTrigger({ ...base, days: 127, dates: ['2026-03-20'] }, NOW)).toBe(local(2026, 3, 20, 7, 30));
  });

  test('skip date skips only that occurrence', () => {
    const alarm = { ...base, days: 127, hour: 12, minute: 0, skipDate: '2026-03-11' };
    expect(nextTrigger(alarm, NOW)).toBe(local(2026, 3, 12, 12, 0));
  });

  test('skipping one of several selected dates moves to the next date', () => {
    const alarm = { ...base, dates: ['2026-03-14', '2026-03-15'], skipDate: '2026-03-14' };
    expect(nextTrigger(alarm, NOW)).toBe(local(2026, 3, 15, 7, 30));
  });

  test('a pending snooze rings before the next occurrence', () => {
    const snoozedUntil = NOW + 5 * 60000;
    expect(nextTrigger({ ...base, days: 127, snoozedUntil }, NOW)).toBe(snoozedUntil);
  });

  test('an expired snooze is ignored', () => {
    const alarm = { ...base, days: 127, snoozedUntil: NOW - 1000 };
    expect(nextTrigger(alarm, NOW)).toBe(local(2026, 3, 12, 7, 30));
  });

  test('a snooze keeps a finished one-time alarm alive', () => {
    const snoozedUntil = NOW + 10 * 60000;
    expect(nextTrigger({ ...base, dates: ['2026-03-01'], snoozedUntil }, NOW)).toBe(snoozedUntil);
  });

  test('nextOccurrence ignores the snooze', () => {
    const alarm = { ...base, days: 127, snoozedUntil: NOW + 60000 };
    expect(nextOccurrence(alarm, NOW)).toBe(local(2026, 3, 12, 7, 30));
  });

  test('dateKey is zero padded and local', () => {
    expect(dateKey(new Date(2026, 0, 5))).toBe('2026-01-05');
  });
});

describe('nextTrigger: daily, monthly and yearly repeats', () => {
  const rep = { ...base, hour: 12, minute: 0 };

  test('daily rings every day, today if still ahead', () => {
    expect(nextTrigger({ ...rep, freq: 'daily', anchor: '2026-03-01' }, NOW)).toBe(local(2026, 3, 11, 12, 0));
  });

  test('every 3 days follows the anchor phase', () => {
    // Anchor Mar 1: rings Mar 1, 4, 7, 10, 13.
    const a = { ...rep, freq: 'daily', interval: 3, anchor: '2026-03-01' };
    expect(nextTrigger(a, NOW)).toBe(local(2026, 3, 13, 12, 0));
  });

  test('a future anchor delays the first ring', () => {
    const a = { ...rep, freq: 'daily', anchor: '2026-03-20' };
    expect(nextTrigger(a, NOW)).toBe(local(2026, 3, 20, 12, 0));
  });

  test('nothing rings after the end date', () => {
    const a = { ...rep, freq: 'daily', anchor: '2026-03-01', endDate: '2026-03-10' };
    expect(nextTrigger(a, NOW)).toBeNull();
  });

  test('the end date itself still rings', () => {
    const a = { ...rep, freq: 'daily', anchor: '2026-03-01', endDate: '2026-03-11' };
    expect(nextTrigger(a, NOW)).toBe(local(2026, 3, 11, 12, 0));
  });

  test('monthly rings on the anchor day of month', () => {
    const a = { ...rep, freq: 'monthly', anchor: '2026-01-15' };
    expect(nextTrigger(a, NOW)).toBe(local(2026, 3, 15, 12, 0));
  });

  test('monthly on the 31st falls back to the last day of shorter months', () => {
    const a = { ...rep, freq: 'monthly', anchor: '2026-01-31' };
    expect(nextTrigger(a, NOW)).toBe(local(2026, 3, 31, 12, 0));
    expect(nextTrigger(a, local(2026, 4, 1, 0, 0))).toBe(local(2026, 4, 30, 12, 0));
    expect(nextTrigger(a, local(2026, 2, 1, 0, 0))).toBe(local(2026, 2, 28, 12, 0));
  });

  test('every 2 months skips the off months', () => {
    const a = { ...rep, freq: 'monthly', interval: 2, anchor: '2026-01-05' };
    // Jan, Mar, May ... Mar 5 has passed, so May 5.
    expect(nextTrigger(a, NOW)).toBe(local(2026, 5, 5, 12, 0));
  });

  test('yearly rings on the anchor month and day', () => {
    const a = { ...rep, freq: 'yearly', anchor: '2025-08-02' };
    expect(nextTrigger(a, NOW)).toBe(local(2026, 8, 2, 12, 0));
  });

  test('yearly on Feb 29 rings on Feb 28 in non-leap years', () => {
    const a = { ...rep, freq: 'yearly', anchor: '2024-02-29' };
    expect(nextTrigger(a, NOW)).toBe(local(2027, 2, 28, 12, 0));
    expect(nextTrigger(a, local(2027, 3, 1, 0, 0))).toBe(local(2028, 2, 29, 12, 0));
  });

  test('every 2 weeks only rings on alternating weeks', () => {
    // Anchor Monday Mar 2 (week 0). Wed Mar 11 is week 1 (off), so Mon+Wed next ring Mon Mar 16.
    const a = { ...rep, days: 1 | 4, interval: 2, anchor: '2026-03-02' };
    expect(nextTrigger(a, NOW)).toBe(local(2026, 3, 16, 12, 0));
  });

  test('skipping the first occurrence of an every-2-days alarm still finds the one after', () => {
    // Anchored on the 2nd, rings on the even days. At noon on the 10th the next ring is the 12th, two
    // days out, and skipping it must give the 14th rather than nothing.
    const a = { ...rep, freq: 'daily', interval: 2, anchor: '2026-03-02', skipDate: '2026-03-12' };
    expect(nextTrigger(a, local(2026, 3, 10, 12, 0))).toBe(local(2026, 3, 14, 12, 0));
  });

  test('skipping the next occurrence moves to the following one', () => {
    const a = { ...rep, freq: 'daily', anchor: '2026-03-01', skipDate: '2026-03-11' };
    expect(nextTrigger(a, NOW)).toBe(local(2026, 3, 12, 12, 0));
  });
});
