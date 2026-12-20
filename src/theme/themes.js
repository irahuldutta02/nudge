import { brandPalettes } from './tokens';

/** Converts HSL (degrees, percent, percent) to #RRGGBB. */
export function hsl(h, s, l) {
  const sat = s / 100;
  const light = l / 100;
  const k = (n) => (n + h / 30) % 12;
  const a = sat * Math.min(light, 1 - light);
  const f = (n) => light - a * Math.max(-1, Math.min(k(n) - 3, Math.min(9 - k(n), 1)));
  const hex = (x) =>
    Math.round(x * 255)
      .toString(16)
      .padStart(2, '0');
  return `#${hex(f(0))}${hex(f(8))}${hex(f(4))}`.toUpperCase();
}

/** Builds a light and a dark Material-3 style palette around one hue. */
export function palettesFromHue(h) {
  return {
    dark: {
      scheme: 'dark',
      background: hsl(h, 22, 8),
      surfaceContainer: hsl(h, 20, 13),
      surfaceContainerHigh: hsl(h, 18, 18),
      primary: hsl(h, 85, 74),
      onPrimary: hsl(h, 70, 12),
      primaryContainer: hsl(h, 55, 27),
      onPrimaryContainer: hsl(h, 90, 88),
      secondaryContainer: hsl(h, 28, 26),
      onSecondaryContainer: hsl(h, 45, 90),
      text: hsl(h, 14, 91),
      textSecondary: hsl(h, 10, 76),
      outline: hsl(h, 8, 58),
      outlineVariant: hsl(h, 12, 28),
      error: '#F2B8B5',
      success: '#7DDC9A',
    },
    light: {
      scheme: 'light',
      background: hsl(h, 40, 98),
      surfaceContainer: hsl(h, 30, 94),
      surfaceContainerHigh: hsl(h, 28, 90),
      primary: hsl(h, 70, 33),
      onPrimary: '#FFFFFF',
      primaryContainer: hsl(h, 90, 89),
      onPrimaryContainer: hsl(h, 80, 11),
      secondaryContainer: hsl(h, 45, 88),
      onSecondaryContainer: hsl(h, 55, 14),
      text: hsl(h, 20, 11),
      textSecondary: hsl(h, 10, 33),
      outline: hsl(h, 8, 46),
      outlineVariant: hsl(h, 20, 80),
      error: '#B3261C',
      success: '#1B6E36',
    },
  };
}

/**
 * The themes on offer. "system" is filled in at runtime from the Android wallpaper colors (Material
 * You); the rest are fixed palettes. `swatch` is the dot shown in the picker.
 * @type {{ id: string, name: string, hue?: number, swatch: string }[]}
 */
export const THEMES = [
  { id: 'system', name: 'Material You', swatch: '#8AB4F8' },
  { id: 'amber', name: 'Amber', swatch: '#FFB627' },
  { id: 'ocean', name: 'Ocean', hue: 205, swatch: hsl(205, 85, 62) },
  { id: 'forest', name: 'Forest', hue: 145, swatch: hsl(145, 55, 50) },
  { id: 'rose', name: 'Rose', hue: 340, swatch: hsl(340, 80, 64) },
  { id: 'violet', name: 'Violet', hue: 268, swatch: hsl(268, 75, 68) },
  { id: 'sunset', name: 'Sunset', hue: 14, swatch: hsl(14, 85, 60) },
];

/** Appearance modes, stored as numbers. */
export const MODES = [
  { id: 0, name: 'System', icon: 'theme-light-dark' },
  { id: 1, name: 'Light', icon: 'white-balance-sunny' },
  { id: 2, name: 'Dark', icon: 'weather-night' },
];

/**
 * Light and dark palettes for a theme.
 * @param {string} id
 * @param {{ dark: object, light: object }} systemPalettes the Material You palettes
 */
export function palettesFor(id, systemPalettes) {
  if (id === 'system') return systemPalettes;
  if (id === 'amber') return brandPalettes;
  const theme = THEMES.find((t) => t.id === id);
  return theme?.hue != null ? palettesFromHue(theme.hue) : systemPalettes;
}

/** Picks the palette for a mode: 0 follows the system, 1 is light, 2 is dark. */
export function pickScheme(palettes, mode, systemScheme) {
  const light = mode === 1 || (mode !== 2 && systemScheme === 'light');
  return light ? palettes.light : palettes.dark;
}

/** Settings keys and palette entries the native ring screen reads (it cannot see the JS theme). */
export const RING_COLOR_KEYS = {
  ring_bg: 'background',
  ring_fg: 'text',
  ring_muted: 'textSecondary',
  ring_accent: 'primary',
  ring_on_accent: 'onPrimary',
  ring_secondary: 'secondaryContainer',
  ring_on_secondary: 'onSecondaryContainer',
};

/** "#RRGGBB" as an opaque signed ARGB int, the way Android stores colors. */
export function hexToArgb(hex) {
  return parseInt(`FF${hex.replace('#', '')}`, 16) | 0;
}

/** The ring screen's colors for a palette, keyed by settings name. */
export function ringColors(palette) {
  return Object.fromEntries(
    Object.entries(RING_COLOR_KEYS).map(([key, name]) => [key, hexToArgb(palette[name])]),
  );
}
