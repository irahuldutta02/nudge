import { firstMissing, grantedCount, PERMISSIONS } from './definitions';

const allOn = Object.fromEntries(PERMISSIONS.map((p) => [p.key, true]));

describe('permission definitions', () => {
  test('returns null while status is unknown, never a fall-through', () => {
    expect(firstMissing(null)).toBeNull();
    expect(grantedCount(null)).toBe(0);
  });

  test('returns null only when every permission is granted', () => {
    expect(firstMissing(allOn)).toBeNull();
    expect(grantedCount(allOn)).toBe(PERMISSIONS.length);
  });

  test('returns the first missing permission in asking order', () => {
    expect(firstMissing({ ...allOn, exactAlarms: false, batteryOptimization: false }).key).toBe(
      'exactAlarms',
    );
  });

  test('treats an absent key as not granted', () => {
    const { fullScreenIntent, ...rest } = allOn;
    expect(fullScreenIntent).toBe(true);
    expect(firstMissing(rest).key).toBe('fullScreenIntent');
  });
});
