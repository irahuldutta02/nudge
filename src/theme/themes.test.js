import { ringColors, hexToArgb, THEMES, hsl, palettesFor, palettesFromHue, pickScheme } from './themes';

const KEYS = [
  'background',
  'surfaceContainer',
  'surfaceContainerHigh',
  'primary',
  'onPrimary',
  'primaryContainer',
  'onPrimaryContainer',
  'secondaryContainer',
  'onSecondaryContainer',
  'text',
  'textSecondary',
  'outline',
  'outlineVariant',
];
const system = { dark: { scheme: 'dark', tag: 'system' }, light: { scheme: 'light', tag: 'system' } };

describe('hsl', () => {
  it('converts the primaries and greys', () => {
    expect(hsl(0, 100, 50)).toBe('#FF0000');
    expect(hsl(120, 100, 50)).toBe('#00FF00');
    expect(hsl(240, 100, 50)).toBe('#0000FF');
    expect(hsl(0, 0, 100)).toBe('#FFFFFF');
  });
});

describe('palettes', () => {
  it('gives every fixed theme a complete light and dark palette', () => {
    for (const t of THEMES.filter((x) => x.id !== 'system')) {
      const p = palettesFor(t.id, system);
      for (const mode of ['light', 'dark']) {
        for (const key of KEYS) expect(p[mode][key]).toMatch(/^#[0-9A-F]{6}$/i);
      }
    }
  });

  it('is darker for the dark scheme', () => {
    const p = palettesFromHue(200);
    expect(p.dark.background < p.light.background).toBe(true);
  });

  it('uses the system palettes for the system theme and unknown ids', () => {
    expect(palettesFor('system', system)).toBe(system);
    expect(palettesFor('nope', system)).toBe(system);
  });
});

describe('pickScheme', () => {
  const p = { light: 'L', dark: 'D' };
  it('follows the system in mode 0', () => {
    expect(pickScheme(p, 0, 'light')).toBe('L');
    expect(pickScheme(p, 0, 'dark')).toBe('D');
    expect(pickScheme(p, 0, null)).toBe('D');
  });
  it('forces light or dark in modes 1 and 2', () => {
    expect(pickScheme(p, 1, 'dark')).toBe('L');
    expect(pickScheme(p, 2, 'light')).toBe('D');
  });
});

describe('ring screen colors', () => {
  test('hexToArgb gives an opaque signed int', () => {
    expect(hexToArgb('#000000')).toBe(-16777216);
    expect(hexToArgb('#FFFFFF')).toBe(-1);
    expect(hexToArgb('#102030')).toBe(0xff102030 | 0);
  });

  test('every ring color is derived from the chosen palette', () => {
    const palette = palettesFromHue(200).dark;
    const colors = ringColors(palette);
    expect(Object.keys(colors).sort()).toEqual([
      'ring_accent',
      'ring_bg',
      'ring_fg',
      'ring_muted',
      'ring_on_accent',
      'ring_on_secondary',
      'ring_secondary',
    ]);
    expect(colors.ring_bg).toBe(hexToArgb(palette.background));
    expect(colors.ring_accent).toBe(hexToArgb(palette.primary));
  });
});
