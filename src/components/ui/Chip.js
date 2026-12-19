import { Pressable, StyleSheet, Text } from 'react-native';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { useTheme } from '../../theme/ThemeProvider';
import { type } from '../../theme/tokens';

/**
 * Material 3 filter chip: outlined when off, secondary-container with a check when on.
 * `circle` makes a round day toggle, as in the Google Clock weekday picker.
 */
export function Chip({ label, selected, onPress, accessibilityLabel, circle = false }) {
  const theme = useTheme();
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={accessibilityLabel ?? label}
      accessibilityState={{ selected }}
      onPress={onPress}
      android_ripple={{ color: `${theme.text}1F` }}
      style={[
        circle ? styles.circle : styles.chip,
        selected
          ? { backgroundColor: circle ? theme.primary : theme.secondaryContainer, borderColor: 'transparent' }
          : { borderColor: theme.outline },
      ]}
    >
      {selected && !circle ? (
        <MaterialCommunityIcons name="check" size={18} color={theme.onSecondaryContainer} />
      ) : null}
      <Text
        style={[
          type.label,
          {
            color: selected ? (circle ? theme.onPrimary : theme.onSecondaryContainer) : theme.textSecondary,
          },
        ]}
      >
        {label}
      </Text>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  chip: {
    height: 40,
    paddingHorizontal: 16,
    borderRadius: 8,
    borderWidth: 1,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    overflow: 'hidden',
  },
  circle: {
    width: 40,
    height: 40,
    borderRadius: 20,
    borderWidth: 1,
    alignItems: 'center',
    justifyContent: 'center',
    overflow: 'hidden',
  },
});
