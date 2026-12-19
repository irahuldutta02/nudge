const fs = require('fs');
const path = require('path');
const { withAndroidStyles, withDangerousMod, withPlugins } = require('expo/config-plugins');

const DIALOG_BG = `<?xml version="1.0" encoding="utf-8"?>
<inset xmlns:android="http://schemas.android.com/apk/res/android"
  android:insetLeft="8dp" android:insetRight="8dp">
  <shape android:shape="rectangle">
    <solid android:color="?attr/colorSurfaceContainerHigh" />
    <corners android:radius="28dp" />
  </shape>
</inset>
`;

/** Rounded Material 3 window background for plain (non-Material builder) alert dialogs. */
function withDialogBackground(config) {
  return withDangerousMod(config, [
    'android',
    async (cfg) => {
      const dir = path.join(cfg.modRequest.platformProjectRoot, 'app/src/main/res/drawable');
      fs.mkdirSync(dir, { recursive: true });
      fs.writeFileSync(path.join(dir, 'nudge_dialog_background.xml'), DIALOG_BG);
      return cfg;
    },
  ]);
}

/** Sets (or replaces) an <item name="..."> entry on a style. */
function setItem(style, name, value) {
  style.item = (style.item ?? []).filter((i) => i.$.name !== name);
  style.item.push({ $: { name }, _: value });
}

/**
 * Makes the app theme a Material 3 DynamicColors theme, so native dialogs (alerts, the time
 * picker) and system widgets follow the user's Android light/dark theme and Material You
 * wallpaper colors.
 *
 * The template's hardcoded `colorPrimary` is dropped (it overrides the dynamic color and made
 * dialog buttons dark blue on a dark surface), and alert dialogs use the rounded Material 3
 * style instead of the default boxy one.
 */
module.exports = function withMaterialTheme(config) {
  return withPlugins(config, [withDialogBackground, withStyles]);
};

function withStyles(config) {
  return withAndroidStyles(config, (cfg) => {
    const styles = cfg.modResults.resources.style ?? [];
    const appTheme = styles.find((s) => s.$.name === 'AppTheme');
    if (appTheme) {
      appTheme.$.parent = 'Theme.Material3.DynamicColors.DayNight.NoActionBar';
      appTheme.item = (appTheme.item ?? []).filter((i) => i.$.name !== 'colorPrimary');
      // React Native builds its AppCompat AlertDialog from `alertDialogTheme`.
      const dialog = styles.find((s) => s.$.name === 'NudgeAlertDialog');
      if (!dialog) {
        styles.push({
          $: { name: 'NudgeAlertDialog', parent: 'ThemeOverlay.Material3.MaterialAlertDialog' },
          item: [{ $: { name: 'android:windowBackground' }, _: '@drawable/nudge_dialog_background' }],
        });
      }
      setItem(appTheme, 'alertDialogTheme', '@style/NudgeAlertDialog');
      setItem(appTheme, 'materialAlertDialogTheme', '@style/NudgeAlertDialog');
    }
    cfg.modResults.resources.style = styles;
    return cfg;
  });
}
