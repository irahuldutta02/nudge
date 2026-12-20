import { StyleSheet, Text } from 'react-native';
import { Touchable } from '../ui/Touchable';
import { useTheme } from '../../theme/ThemeProvider';
import { radius, type } from '../../theme/tokens';

/**
 * Material 3 button. `primary` is filled, `tonal` is filled-tonal, `danger` is an outlined error
 * button, `text` is a plain text button.
 * @param {{ label: string, onPress: () => void, variant?: 'primary'|'tonal'|'danger'|'text', disabled?: boolean, hint?: string, small?: boolean, fullWidth?: boolean }} props
 */
export function Button({
  label,
  onPress,
  variant = 'primary',
  disabled = false,
  hint,
  small = false,
  fullWidth = false,
}) {
  const theme = useTheme();
  const palette = {
    primary: { bg: theme.primary, fg: theme.onPrimary, border: 'transparent', ripple: theme.onPrimary },
    tonal: {
      bg: theme.secondaryContainer,
      fg: theme.onSecondaryContainer,
      border: 'transparent',
      ripple: theme.onSecondaryContainer,
    },
    danger: { bg: 'transparent', fg: theme.error, border: theme.outline, ripple: theme.error },
    text: { bg: 'transparent', fg: theme.primary, border: 'transparent', ripple: theme.primary },
  }[variant];

  return (
    <Touchable
      radius={radius.pill}
      rippleColor={`${palette.ripple}33`}
      accessibilityRole="button"
      accessibilityLabel={label}
      accessibilityHint={hint}
      accessibilityState={{ disabled }}
      disabled={disabled}
      onPress={onPress}
      style={[
        styles.button,
        small && styles.small,
        fullWidth && styles.full,
        { backgroundColor: palette.bg, borderColor: palette.border, opacity: disabled ? 0.5 : 1 },
      ]}
    >
      <Text style={[type.label, { color: palette.fg }]}>{label}</Text>
    </Touchable>
  );
}

const styles = StyleSheet.create({
  full: { alignSelf: 'stretch' },
  small: { minHeight: 40, paddingHorizontal: 18 },
  button: {
    minHeight: 48,
    paddingHorizontal: 24,
    borderRadius: radius.pill,
    borderWidth: 1,
    alignItems: 'center',
    justifyContent: 'center',
    overflow: 'hidden',
  },
});
