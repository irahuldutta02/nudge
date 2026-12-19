import { createContext, useContext, useMemo } from 'react';
import { useColorScheme } from 'react-native';
import { getSystemPalette } from '../../modules/nudge-native';
import { brandPalettes, palettesFromSystem } from './tokens';

const ThemeContext = createContext(brandPalettes.dark);

/** System (Material You) palettes when available, else the icon-based fallback. */
function loadPalettes() {
  try {
    return palettesFromSystem(getSystemPalette());
  } catch (e) {
    console.warn('System palette unavailable, using the brand palette:', e);
    return brandPalettes;
  }
}

/** Follows the Android system theme (light/dark) and wallpaper colors. */
export function ThemeProvider({ children }) {
  const system = useColorScheme();
  const palettes = useMemo(() => loadPalettes(), []);
  const theme = system === 'light' ? palettes.light : palettes.dark;
  return <ThemeContext.Provider value={theme}>{children}</ThemeContext.Provider>;
}

export function useTheme() {
  return useContext(ThemeContext);
}
