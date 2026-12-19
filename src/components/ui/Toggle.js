import { Switch } from 'react-native';
import { useTheme } from '../../theme/ThemeProvider';

/** Material 3 switch colors on the native Android switch. */
export function Toggle({ value, onValueChange, label }) {
  const theme = useTheme();
  return (
    <Switch
      accessibilityLabel={label}
      value={value}
      onValueChange={onValueChange}
      trackColor={{ false: theme.surfaceContainerHigh, true: theme.primary }}
      thumbColor={value ? theme.onPrimary : theme.outline}
    />
  );
}
