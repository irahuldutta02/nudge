import { Pressable, StyleSheet, Text } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { useTheme } from '../../theme/ThemeProvider';
import { type } from '../../theme/tokens';

/** Material 3 extended floating action button, anchored above the navigation bar. */
export function Fab({ label, icon = 'plus', onPress, bottomOffset = 80 }) {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label}
      onPress={onPress}
      android_ripple={{ color: `${theme.onPrimaryContainer}33` }}
      style={[
        styles.fab,
        { backgroundColor: theme.primaryContainer, bottom: insets.bottom + bottomOffset + 16 },
      ]}
    >
      <MaterialCommunityIcons name={icon} size={24} color={theme.onPrimaryContainer} />
      <Text style={[type.label, { color: theme.onPrimaryContainer }]}>{label}</Text>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  fab: {
    position: 'absolute',
    right: 16,
    height: 56,
    minWidth: 172,
    justifyContent: 'center',
    paddingHorizontal: 20,
    borderRadius: 16,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    overflow: 'hidden',
    elevation: 6,
  },
});
