import { buildEntries, dotPositions, formatGap, summarizeGroup } from './entries';

const alarm = (id, groupId = null) => ({ id, groupId });
const group = (id) => ({ id, name: `G${id}` });

describe('buildEntries', () => {
  it('keeps ungrouped alarms as individual entries', () => {
    const e = buildEntries([alarm(1), alarm(2)], []);
    expect(e.map((x) => x.key)).toEqual(['a1', 'a2']);
  });

  it('folds members into one entry placed at the first member', () => {
    const e = buildEntries([alarm(1), alarm(2, 10), alarm(3), alarm(4, 10)], [group(10)]);
    expect(e.map((x) => x.key)).toEqual(['a1', 'g10', 'a3']);
    expect(e[1].members.map((a) => a.id)).toEqual([2, 4]);
  });

  it('lists empty groups last', () => {
    const e = buildEntries([alarm(1)], [group(5)]);
    expect(e.map((x) => x.key)).toEqual(['a1', 'g5']);
    expect(e[1].members).toEqual([]);
  });

  it('treats an alarm pointing at a missing group as ungrouped', () => {
    expect(buildEntries([alarm(1, 99)], []).map((x) => x.key)).toEqual(['a1']);
  });
});

describe('summarizeGroup', () => {
  const at = (hour, minute) => ({ hour, minute });

  it('finds an even gap', () => {
    const s = summarizeGroup([at(8, 30), at(8, 0), at(8, 15), at(8, 45)]);
    expect(s).toEqual({ count: 4, first: at(8, 0), last: at(8, 45), gapMinutes: 15 });
  });

  it('has no gap when the spacing varies', () => {
    expect(summarizeGroup([at(7, 0), at(7, 10), at(7, 45)]).gapMinutes).toBeNull();
  });

  it('has no gap for a single alarm, and nothing for no alarms', () => {
    expect(summarizeGroup([at(6, 0)]).gapMinutes).toBeNull();
    expect(summarizeGroup([])).toBeNull();
  });
});

describe('formatGap', () => {
  it('writes minutes and hours', () => {
    expect(formatGap(15)).toBe('15 min');
    expect(formatGap(60)).toBe('1 h');
    expect(formatGap(90)).toBe('1 h 30 min');
  });
});

describe('dotPositions', () => {
  const at = (hour, minute) => ({ hour, minute });

  it('spreads alarms along the span in time order', () => {
    expect(dotPositions([at(8, 30), at(8, 0), at(8, 15)])).toEqual([0, 0.5, 1]);
  });

  it('puts a single alarm, or alarms at one time, in the middle', () => {
    expect(dotPositions([at(6, 0)])).toEqual([0.5]);
    expect(dotPositions([])).toEqual([]);
  });
});
