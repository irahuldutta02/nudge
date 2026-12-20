import { StyleSheet, Text, View } from 'react-native';
import { Touchable } from './Touchable';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';

/** Number stepper with minus and plus buttons. */
export function Stepper({ label, value, min, max, onChange }) {
  const theme = useTheme();
  const step = (delta) => {
    const next = Math.min(max, Math.max(min, value + delta));
    if (next !== value) {
      onChange(next);
    }
  };
  const button = (name, delta, disabled, a11y) => (
    <Touchable
      radius={20}
      rippleColor={`${theme.onSecondaryContainer}33`}
      accessibilityRole="button"
      accessibilityLabel={a11y}
      accessibilityState={{ disabled }}
      disabled={disabled}
      onPress={() => step(delta)}
      style={[styles.button, { backgroundColor: theme.secondaryContainer, opacity: disabled ? 0.4 : 1 }]}
    >
      <MaterialCommunityIcons name={name} size={24} color={theme.onSecondaryContainer} />
    </Touchable>
  );
  return (
    <View style={styles.row} accessible={false}>
      <Text numberOfLines={1} style={[type.body, styles.label, { color: theme.text }]}>
        {label}
      </Text>
      {button('minus', -1, value <= min, `Decrease ${label}`)}
      <Text
        accessibilityLabel={`${label}: ${value}`}
        style={[type.headline, styles.value, { color: theme.text }]}
      >
        {value}
      </Text>
      {button('plus', 1, value >= max, `Increase ${label}`)}
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: 'row', alignItems: 'center', gap: space.sm, minHeight: 48 },
  label: { flex: 1 },
  value: { minWidth: 32, textAlign: 'center' },
  button: {
    width: 40,
    height: 40,
    borderRadius: 20,
    alignItems: 'center',
    justifyContent: 'center',
  },
});
