export const MAX_GROUP_ALARMS = 48;

/**
 * Validates the "generate N alarms" form. Returns an error message, or null when it is fine.
 * @param {{ count: number, intervalMinutes: number }} p
 */
export function validateGeneration({ count, intervalMinutes }) {
  if (!Number.isInteger(count) || count < 1) return 'Enter at least 1 alarm.';
  if (count > MAX_GROUP_ALARMS) return `A group can generate at most ${MAX_GROUP_ALARMS} alarms at once.`;
  if (!Number.isInteger(intervalMinutes) || intervalMinutes < 1)
    return 'The interval must be at least 1 minute.';
  if ((count - 1) * intervalMinutes >= 24 * 60)
    return 'The alarms would span more than a day. Use a shorter interval or fewer alarms.';
  return null;
}

/**
 * Builds `count` alarms starting at startHour:startMinute, one every `intervalMinutes`. Times that
 * pass midnight wrap to the next morning (hour 23:30 + 60 min -> 00:30).
 *
 * @param {Object} p
 * @param {number} p.startHour
 * @param {number} p.startMinute
 * @param {number} p.count
 * @param {number} p.intervalMinutes
 * @param {string} p.baseLabel Alarms are labelled "<baseLabel> 1", "<baseLabel> 2" ...
 * @param {Partial<import('../../../modules/nudge-native').Alarm>} p.settings Shared by every alarm
 * @returns {Partial<import('../../../modules/nudge-native').Alarm>[]}
 */
export function generateGroupAlarms({ startHour, startMinute, count, intervalMinutes, baseLabel, settings }) {
  const error = validateGeneration({ count, intervalMinutes });
  if (error) throw new Error(error);
  const alarms = [];
  for (let i = 0; i < count; i++) {
    const total = (startHour * 60 + startMinute + i * intervalMinutes) % (24 * 60);
    alarms.push({
      ...settings,
      id: 0,
      hour: Math.floor(total / 60),
      minute: total % 60,
      label: `${baseLabel} ${i + 1}`.trim(),
      enabled: true,
    });
  }
  return alarms;
}
