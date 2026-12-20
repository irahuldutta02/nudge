import { StyleSheet, View } from 'react-native';
import { Touchable } from '../ui/Touchable';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { useTheme } from '../../theme/ThemeProvider';

/**
 * Material 3 floating action buttons, stacked in the bottom-right corner above the navigation bar.
 * The first item is drawn at the bottom and is the main one; later items sit above it, in the secondary color.
 *
 * @param {{ items: { label: string, icon: string, onPress: () => void, small?: boolean }[],
 *   bottomOffset?: number }} props
 */
export function FabStack({ items, bottomOffset = 80 }) {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  return (
    <View pointerEvents="box-none" style={[styles.stack, { bottom: insets.bottom + bottomOffset + 16 }]}>
      {[...items].reverse().map((item) => {
        const small = !!item.small;
        const fg = small ? theme.onSecondaryContainer : theme.onPrimaryContainer;
        return (
          <Touchable
            key={item.label}
            radius={16}
            rippleColor={`${fg}33`}
            accessibilityRole="button"
            accessibilityLabel={item.label}
            onPress={item.onPress}
            outerStyle={styles.outer}
            style={[
              styles.fab,
              { backgroundColor: small ? theme.secondaryContainer : theme.primaryContainer },
            ]}
          >
            <MaterialCommunityIcons name={item.icon} size={26} color={fg} />
          </Touchable>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { position: 'absolute', right: 16, alignItems: 'flex-end', gap: 12 },
  outer: { elevation: 4 },
  fab: { width: 56, height: 56, alignItems: 'center', justifyContent: 'center' },
});
