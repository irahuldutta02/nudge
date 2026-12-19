import { Pressable, StyleSheet, Text, View } from 'react-native';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';
import { Toggle } from './Toggle';

/** Material 3 list item: headline, optional supporting text, trailing value, radio or chevron. */
export function Row({ label, value, subtitle, onPress, danger, selected, accessibilityHint }) {
  const theme = useTheme();
  const content = (
    <View style={styles.row}>
      <View style={styles.flex}>
        <Text style={[type.body, { color: danger ? theme.error : theme.text }]}>{label}</Text>
        {subtitle ? <Text style={[type.callout, { color: theme.textSecondary }]}>{subtitle}</Text> : null}
      </View>
      {value ? <Text style={[type.callout, { color: theme.textSecondary }]}>{value}</Text> : null}
      {selected !== undefined ? (
        <MaterialCommunityIcons
          name={selected ? 'radiobox-marked' : 'radiobox-blank'}
          size={24}
          color={selected ? theme.primary : theme.outline}
        />
      ) : onPress ? (
        <MaterialCommunityIcons name="chevron-right" size={24} color={theme.textSecondary} />
      ) : null}
    </View>
  );
  if (!onPress) return content;
  return (
    <Pressable
      accessibilityRole={selected !== undefined ? 'radio' : 'button'}
      accessibilityState={selected !== undefined ? { selected } : undefined}
      accessibilityLabel={value ? `${label}, ${value}` : label}
      accessibilityHint={accessibilityHint}
      onPress={onPress}
      android_ripple={{ color: `${theme.text}1F` }}
    >
      {content}
    </Pressable>
  );
}

/** List item with a switch. */
export function SwitchRow({ label, subtitle, value, onValueChange }) {
  const theme = useTheme();
  return (
    <View style={styles.row}>
      <View style={styles.flex}>
        <Text style={[type.body, { color: theme.text }]}>{label}</Text>
        {subtitle ? <Text style={[type.callout, { color: theme.textSecondary }]}>{subtitle}</Text> : null}
      </View>
      <Toggle label={label} value={value} onValueChange={onValueChange} />
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: 'row', alignItems: 'center', gap: space.lg, minHeight: 56, paddingVertical: 8 },
  flex: { flex: 1 },
});
