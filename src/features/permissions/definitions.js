/**
 * Every permission Nudge cannot work without, in the order they are asked.
 * `key` matches the keys returned by NudgeNative.getPermissionStatus().
 */
export const PERMISSIONS = [
  {
    key: 'notifications',
    title: 'Notifications',
    reason:
      'Nudge shows your alarm as a notification with Snooze and Dismiss, and tells you about missed alarms.',
    action: 'Allow notifications',
  },
  {
    key: 'exactAlarms',
    title: 'Alarms & reminders',
    reason:
      'Android only lets an app fire at the exact minute you chose if you allow this. Without it alarms can be late.',
    action: 'Open alarm settings',
  },
  {
    key: 'fullScreenIntent',
    title: 'Full-screen alerts',
    reason:
      'This lets the alarm light up the screen and ring over your lock screen, even when the phone is asleep.',
    action: 'Open full-screen settings',
  },
  {
    key: 'batteryOptimization',
    title: 'Unrestricted battery',
    reason:
      'Stops Android from putting Nudge to sleep, so alarms still ring after the app is closed or the phone idles.',
    action: 'Allow unrestricted battery',
  },
];

/**
 * The first permission that is not granted, or null when everything is granted.
 * @param {Record<string, boolean> | null} status
 */
export function firstMissing(status) {
  if (!status) return null;
  return PERMISSIONS.find((p) => status[p.key] !== true) ?? null;
}

/** @param {Record<string, boolean> | null} status */
export function grantedCount(status) {
  if (!status) return 0;
  return PERMISSIONS.filter((p) => status[p.key] === true).length;
}
