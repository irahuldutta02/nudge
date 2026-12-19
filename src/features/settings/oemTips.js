/**
 * Extra steps some phone makers need so a background app is not stopped. Wording is deliberately
 * generic because menu names move between Android skins and versions.
 */
const TIPS = {
  xiaomi: [
    'Open Settings, Apps, Manage apps, Nudge.',
    'Turn on Autostart.',
    'Set Battery saver to No restrictions.',
  ],
  redmi: [
    'Open Settings, Apps, Manage apps, Nudge.',
    'Turn on Autostart.',
    'Set Battery saver to No restrictions.',
  ],
  poco: [
    'Open Settings, Apps, Manage apps, Nudge.',
    'Turn on Autostart.',
    'Set Battery saver to No restrictions.',
  ],
  samsung: [
    'Open Settings, Battery, Background usage limits.',
    'Make sure Nudge is not under Sleeping apps or Deep sleeping apps.',
    'Turn off Put unused apps to sleep for Nudge.',
  ],
  oppo: ['Open Settings, Battery, Nudge.', 'Allow background activity and auto launch.'],
  realme: ['Open Settings, Battery, Nudge.', 'Allow background activity and auto launch.'],
  oneplus: [
    'Open Settings, Battery, Battery optimization, Nudge.',
    'Choose Don’t optimize, and allow auto launch.',
  ],
  vivo: ['Open Settings, Battery, Background power consumption.', 'Allow Nudge to run in the background.'],
  huawei: [
    'Open Settings, Battery, App launch, Nudge.',
    'Switch to Manage manually and allow all three options.',
  ],
  honor: [
    'Open Settings, Battery, App launch, Nudge.',
    'Switch to Manage manually and allow all three options.',
  ],
};

const GENERIC = [
  'Do not swipe Nudge away with a “clear all” or “optimize” cleaner app.',
  'If alarms are ever late, look for Autostart or Background activity for Nudge in system settings.',
];

/**
 * @param {string} manufacturer lowercase, from getDeviceInfo()
 * @returns {{ title: string, steps: string[], specific: boolean }}
 */
export function tipsFor(manufacturer) {
  const key = Object.keys(TIPS).find((k) => manufacturer.includes(k));
  return key
    ? {
        title: `On ${manufacturer.charAt(0).toUpperCase()}${manufacturer.slice(1)} phones`,
        steps: [...TIPS[key], ...GENERIC.slice(0, 1)],
        specific: true,
      }
    : { title: 'Keeping alarms reliable', steps: GENERIC, specific: false };
}
