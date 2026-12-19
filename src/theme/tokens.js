/**
 * Material 3 design tokens. Colors follow the M3 role names (surface, primary, secondaryContainer...)
 * and are taken from the Android system (Material You) palette, so the app matches the wallpaper
 * colors and the system light/dark setting like a Google app.
 */

/** Fallback palettes from the app icon, used only if the system palette cannot be read. */
export const brandPalettes = {
  dark: {
    scheme: 'dark',
    background: '#10131F',
    surfaceContainer: '#1C2030',
    surfaceContainerHigh: '#262B3D',
    primary: '#FFB627',
    onPrimary: '#3F2A00',
    primaryContainer: '#5B3E00',
    onPrimaryContainer: '#FFDEA8',
    secondaryContainer: '#3A4268',
    onSecondaryContainer: '#DCE1FF',
    text: '#E3E1EC',
    textSecondary: '#C6C5D0',
    outline: '#90909A',
    outlineVariant: '#45464F',
    error: '#F2B8B5',
    success: '#7DDC9A',
  },
  light: {
    scheme: 'light',
    background: '#FBF8FF',
    surfaceContainer: '#EFEDF6',
    surfaceContainerHigh: '#E9E7F0',
    primary: '#8A5100',
    onPrimary: '#FFFFFF',
    primaryContainer: '#FFDCBA',
    onPrimaryContainer: '#2C1700',
    secondaryContainer: '#DCE1FF',
    onSecondaryContainer: '#151B44',
    text: '#1B1B21',
    textSecondary: '#46464F',
    outline: '#777680',
    outlineVariant: '#C7C5D0',
    error: '#B3261C',
    success: '#1B6E36',
  },
};

/** M3 shape scale. */
export const radius = { xs: 4, sm: 8, md: 16, lg: 24, xl: 28, pill: 999 };
export const space = { xs: 4, sm: 8, md: 12, lg: 16, xl: 24, xxl: 32 };

/** M3 type scale (Roboto is the Android system font). */
export const type = {
  largeTitle: { fontSize: 32, lineHeight: 40, fontWeight: '400' }, // headline large
  title: { fontSize: 22, lineHeight: 28, fontWeight: '400' }, // title large
  headline: { fontSize: 16, lineHeight: 24, fontWeight: '500', letterSpacing: 0.15 }, // title medium
  body: { fontSize: 16, lineHeight: 24, fontWeight: '400', letterSpacing: 0.5 }, // body large
  callout: { fontSize: 14, lineHeight: 20, fontWeight: '400', letterSpacing: 0.25 }, // body medium
  footnote: { fontSize: 12, lineHeight: 16, fontWeight: '400', letterSpacing: 0.4 }, // body small
  label: { fontSize: 14, lineHeight: 20, fontWeight: '500', letterSpacing: 0.1 }, // label large
  caption: { fontSize: 12, lineHeight: 16, fontWeight: '500', letterSpacing: 0.5 }, // label medium
  display: { fontSize: 48, lineHeight: 56, fontWeight: '400' },
};

/** Adds an alpha to a #RRGGBB color. */
export const withAlpha = (hex, a) =>
  `${hex}${Math.round(a * 255)
    .toString(16)
    .padStart(2, '0')}`;

/**
 * Builds light and dark palettes from the Android system tonal palette using Material 3's tone mapping.
 * @param {Record<string, string>} p shades from NudgeNative.getSystemPalette()
 */
export function palettesFromSystem(p) {
  return {
    dark: {
      scheme: 'dark',
      background: p.neutral1_900,
      surfaceContainer: p.neutral1_800,
      surfaceContainerHigh: p.neutral1_700,
      primary: p.accent1_200,
      onPrimary: p.accent1_800,
      primaryContainer: p.accent1_700,
      onPrimaryContainer: p.accent1_100,
      secondaryContainer: p.accent2_700,
      onSecondaryContainer: p.accent2_100,
      text: p.neutral1_100,
      textSecondary: p.neutral2_200,
      outline: p.neutral2_400,
      outlineVariant: p.neutral2_700,
      error: '#F2B8B5',
      success: '#7DDC9A',
    },
    light: {
      scheme: 'light',
      background: p.neutral1_10,
      surfaceContainer: p.neutral1_50,
      surfaceContainerHigh: p.neutral1_100,
      primary: p.accent1_600,
      onPrimary: p.accent1_0,
      primaryContainer: p.accent1_100,
      onPrimaryContainer: p.accent1_900,
      secondaryContainer: p.accent2_100,
      onSecondaryContainer: p.accent2_900,
      text: p.neutral1_900,
      textSecondary: p.neutral2_700,
      outline: p.neutral2_500,
      outlineVariant: p.neutral2_200,
      error: '#B3261C',
      success: '#1B6E36',
    },
  };
}
