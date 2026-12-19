import { MAX_GROUP_ALARMS, generateGroupAlarms, validateGeneration } from './generate';

const run = (over = {}) =>
  generateGroupAlarms({
    startHour: 6,
    startMinute: 0,
    count: 4,
    intervalMinutes: 10,
    baseLabel: 'Wake',
    settings: { days: 31, ringStyle: 0, vibrate: true },
    ...over,
  });

describe('generateGroupAlarms', () => {
  test('creates N alarms at the interval', () => {
    const alarms = run();
    expect(alarms.map((a) => [a.hour, a.minute])).toEqual([
      [6, 0],
      [6, 10],
      [6, 20],
      [6, 30],
    ]);
  });

  test('carries over the shared settings and numbers the labels', () => {
    const alarms = run({ count: 2 });
    expect(alarms.map((a) => a.label)).toEqual(['Wake 1', 'Wake 2']);
    expect(alarms.every((a) => a.days === 31 && a.vibrate === true && a.enabled)).toBe(true);
  });

  test('rolls minutes into the next hour', () => {
    const alarms = run({ startMinute: 50, count: 3, intervalMinutes: 15 });
    expect(alarms.map((a) => [a.hour, a.minute])).toEqual([
      [6, 50],
      [7, 5],
      [7, 20],
    ]);
  });

  test('wraps past midnight', () => {
    const alarms = run({ startHour: 23, startMinute: 30, count: 3, intervalMinutes: 45 });
    expect(alarms.map((a) => [a.hour, a.minute])).toEqual([
      [23, 30],
      [0, 15],
      [1, 0],
    ]);
  });

  test('a single alarm is allowed', () => {
    expect(run({ count: 1 })).toHaveLength(1);
  });

  test('new alarms always have id 0 so they are inserted', () => {
    expect(run().every((a) => a.id === 0)).toBe(true);
  });

  test('throws with the validation message for bad input', () => {
    expect(() => run({ count: 0 })).toThrow('at least 1');
  });
});

describe('validateGeneration', () => {
  test('accepts a normal request', () => {
    expect(validateGeneration({ count: 5, intervalMinutes: 5 })).toBeNull();
  });
  test('rejects non-integers, zero and negatives', () => {
    expect(validateGeneration({ count: 2.5, intervalMinutes: 5 })).toMatch(/at least 1/);
    expect(validateGeneration({ count: 3, intervalMinutes: 0 })).toMatch(/interval/);
    expect(validateGeneration({ count: -1, intervalMinutes: 5 })).toMatch(/at least 1/);
  });
  test('caps the count', () => {
    expect(validateGeneration({ count: MAX_GROUP_ALARMS + 1, intervalMinutes: 1 })).toMatch(/at most/);
  });
  test('rejects a span longer than a day', () => {
    expect(validateGeneration({ count: 30, intervalMinutes: 60 })).toMatch(/more than a day/);
  });
});
