import { backupFileName, parseBackup, validateBackup } from './backup';

const alarm = (over = {}) => ({
  id: 1,
  hour: 7,
  minute: 30,
  days: 31,
  dates: [],
  ringStyle: 0,
  label: 'Gym',
  ...over,
});
const backup = (over = {}) => ({ app: 'nudge', schemaVersion: 1, groups: [], alarms: [alarm()], ...over });

describe('validateBackup', () => {
  test('accepts and validates the repeat fields', () => {
    const ok = alarm({ freq: 'monthly', interval: 2, anchor: '2026-01-31', endDate: '' });
    expect(validateBackup(backup({ alarms: [ok] }))).toEqual([]);
    const bad = validateBackup(
      backup({ alarms: [alarm({ freq: 'hourly' }), alarm({ interval: 0 }), alarm({ anchor: 'soon' })] }),
    );
    expect(bad).toEqual([
      'Alarm 1: invalid repeat frequency.',
      'Alarm 2: repeat interval must be 1 to 99.',
      'Alarm 3: anchor must be yyyy-mm-dd.',
    ]);
  });

  test('accepts a valid backup', () => {
    expect(validateBackup(backup())).toEqual([]);
  });

  test('accepts an empty backup', () => {
    expect(validateBackup(backup({ alarms: [] }))).toEqual([]);
  });

  test('rejects things that are not objects or not Nudge files', () => {
    expect(validateBackup(null)).toHaveLength(1);
    expect(validateBackup([])).toHaveLength(1);
    expect(validateBackup({ app: 'other', schemaVersion: 1, alarms: [] })).toEqual([
      'This file is not a Nudge backup.',
    ]);
  });

  test('rejects a missing or newer schema version', () => {
    expect(validateBackup(backup({ schemaVersion: undefined }))[0]).toMatch(/version number/);
    expect(validateBackup(backup({ schemaVersion: 2 }))[0]).toMatch(/newer version/);
  });

  test('rejects a missing alarm list', () => {
    expect(validateBackup(backup({ alarms: undefined }))[0]).toMatch(/alarm list/);
  });

  test('reports which alarm is wrong and why', () => {
    const problems = validateBackup(
      backup({ alarms: [alarm(), alarm({ hour: 25 }), alarm({ minute: -1 })] }),
    );
    expect(problems).toEqual(['Alarm 2: hour must be 0 to 23.', 'Alarm 3: minute must be 0 to 59.']);
  });

  test('rejects bad days, ring styles, dates and snooze', () => {
    const problems = validateBackup(
      backup({
        alarms: [
          alarm({ days: 200 }),
          alarm({ ringStyle: 7 }),
          alarm({ dates: ['2026/01/01'] }),
          alarm({ snoozeMinutes: 999 }),
        ],
      }),
    );
    expect(problems).toHaveLength(4);
  });

  test('requires group references to exist in the file', () => {
    const ok = backup({ groups: [{ id: 5, name: 'Morning' }], alarms: [alarm({ groupId: 5 })] });
    expect(validateBackup(ok)).toEqual([]);
    const bad = backup({ groups: [], alarms: [alarm({ groupId: 5 })] });
    expect(validateBackup(bad)[0]).toMatch(/group that is not in the file/);
  });

  test('rejects groups without a name', () => {
    expect(validateBackup(backup({ groups: [{ id: 1, name: ' ' }] }))[0]).toMatch(/missing name/);
  });
});

describe('parseBackup', () => {
  test('rejects invalid JSON', () => {
    expect(parseBackup('{nope')).toEqual({ ok: false, problems: ['This file is not valid JSON.'] });
  });

  test('returns counts for a valid file', () => {
    const r = parseBackup(JSON.stringify(backup({ groups: [{ id: 1, name: 'A' }] })));
    expect(r).toMatchObject({ ok: true, alarms: 1, groups: 1 });
  });

  test('returns problems for an invalid file', () => {
    const r = parseBackup(JSON.stringify(backup({ alarms: [alarm({ hour: 99 })] })));
    expect(r.ok).toBe(false);
  });
});

describe('backupFileName', () => {
  test('is dated and zero padded', () => {
    expect(backupFileName(new Date(2026, 0, 5))).toBe('nudge-backup-2026-01-05.json');
  });
});
