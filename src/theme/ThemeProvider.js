import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { useColorScheme } from 'react-native';
import { getIntSetting, getSystemPalette, setIntSetting } from '../../modules/nudge-native';
import { THEMES, palettesFor, pickScheme, ringColors } from './themes';
import { brandPalettes, palettesFromSystem } from './tokens';

const ThemeContext = createContext(brandPalettes.dark);
const SettingsContext = createContext({
  themeId: 'system',
  mode: 0,
  setThemeId: () => {},
  setMode: () => {},
});

/** System (Material You) palettes when available, else the icon-based fallback. */
function loadSystemPalettes() {
  try {
    return palettesFromSystem(getSystemPalette());
  } catch (e) {
    console.warn('System palette unavailable, using the brand palette:', e);
    return brandPalettes;
  }
}

function readSetting(key, fallback) {
  try {
    return getIntSetting(key, fallback);
  } catch {
    return fallback;
  }
}

/**
 * Provides the colors. The user picks a theme (Material You from the wallpaper, or one of the fixed
 * palettes) and a mode (follow the system, always light, always dark); both are remembered.
 */
export function ThemeProvider({ children }) {
  const system = useColorScheme();
  const systemPalettes = useMemo(() => loadSystemPalettes(), []);
  const [themeIndex, setThemeIndex] = useState(() => readSetting('theme_palette', 0));
  const [mode, setModeState] = useState(() => readSetting('theme_mode', 0));
  const themeId = THEMES[themeIndex]?.id ?? 'system';

  const setThemeId = useCallback((id) => {
    const index = Math.max(
      0,
      THEMES.findIndex((t) => t.id === id),
    );
    setThemeIndex(index);
    try {
      setIntSetting('theme_palette', index);
    } catch (e) {
      console.warn('Could not save the theme:', e);
    }
  }, []);
  const setMode = useCallback((value) => {
    setModeState(value);
    try {
      setIntSetting('theme_mode', value);
    } catch (e) {
      console.warn('Could not save the appearance mode:', e);
    }
  }, []);

  const theme = useMemo(
    () => pickScheme(palettesFor(themeId, systemPalettes), mode, system),
    [themeId, systemPalettes, mode, system],
  );
  // The full-screen ring screen is native, so hand it the colors it should use.
  useEffect(() => {
    try {
      for (const [key, value] of Object.entries(ringColors(theme))) setIntSetting(key, value);
    } catch (e) {
      console.warn('Could not save the ring screen colors:', e);
    }
  }, [theme]);
  const settings = useMemo(
    () => ({ themeId, mode, setThemeId, setMode }),
    [themeId, mode, setThemeId, setMode],
  );

  return (
    <SettingsContext.Provider value={settings}>
      <ThemeContext.Provider value={theme}>{children}</ThemeContext.Provider>
    </SettingsContext.Provider>
  );
}

export function useTheme() {
  return useContext(ThemeContext);
}

/** The chosen theme and mode, and their setters. */
export function useThemeSettings() {
  return useContext(SettingsContext);
}
