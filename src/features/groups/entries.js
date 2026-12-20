/**
 * Turns the flat alarm and group lists into the rows of the Alarms page: every ungrouped alarm is
 * its own entry, and each group is one entry that holds its member alarms. A group sits where its
 * first member sits; groups with no alarms come last so they can still be opened.
 *
 * @param {Array<{ id: number, groupId: number|null }>} alarms
 * @param {Array<{ id: number }>} groups
 * @returns {Array<{ type: 'alarm', key: string, alarm: object } | { type: 'group', key: string, group: object, members: object[] }>}
 */
export function buildEntries(alarms, groups) {
  const byId = new Map(groups.map((g) => [g.id, { type: 'group', key: `g${g.id}`, group: g, members: [] }]));
  const entries = [];
  const placed = new Set();
  for (const alarm of alarms) {
    const entry = alarm.groupId != null ? byId.get(alarm.groupId) : undefined;
    if (!entry) {
      entries.push({ type: 'alarm', key: `a${alarm.id}`, alarm });
      continue;
    }
    entry.members.push(alarm);
    if (!placed.has(entry)) {
      placed.add(entry);
      entries.push(entry);
    }
  }
  for (const entry of byId.values()) if (!placed.has(entry)) entries.push(entry);
  return entries;
}

/** "15 min", "1 h", "1 h 30 min". */
export function formatGap(minutes) {
  if (minutes < 60) return `${minutes} min`;
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  return m ? `${h} h ${m} min` : `${h} h`;
}

/**
 * What a group's alarms add up to, for the folded card: the first and last time of day, how many,
 * and the gap between them when it is the same every time (null when it is not).
 *
 * @param {Array<{ hour: number, minute: number }>} members
 * @returns {{ count: number, first: { hour: number, minute: number }, last: { hour: number, minute: number }, gapMinutes: number|null } | null}
 */
export function summarizeGroup(members) {
  if (members.length === 0) return null;
  const sorted = [...members].sort((a, b) => a.hour * 60 + a.minute - (b.hour * 60 + b.minute));
  const mins = sorted.map((a) => a.hour * 60 + a.minute);
  let gapMinutes = null;
  if (mins.length > 1) {
    const gap = mins[1] - mins[0];
    const even = gap > 0 && mins.every((m, i) => i === 0 || m - mins[i - 1] === gap);
    gapMinutes = even ? gap : null;
  }
  const at = (a) => ({ hour: a.hour, minute: a.minute });
  return { count: sorted.length, first: at(sorted[0]), last: at(sorted[sorted.length - 1]), gapMinutes };
}

/** Where each alarm sits along the group's first-to-last span, 0 to 1. One alarm sits in the middle. */
export function dotPositions(members) {
  const mins = members.map((a) => a.hour * 60 + a.minute).sort((a, b) => a - b);
  if (mins.length === 0) return [];
  const span = mins[mins.length - 1] - mins[0];
  return mins.map((m) => (span === 0 ? 0.5 : (m - mins[0]) / span));
}
