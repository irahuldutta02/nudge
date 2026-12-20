import { StyleSheet, Text, View } from 'react-native';
import { Touchable } from '../ui/Touchable';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';
import { FabStack } from './Fab';

/**
 * Tab page scaffold: a large top app bar title with optional icon actions on the right, content,
 * and and optional floating action buttons.
 * @param {{ title: string, actions?: { icon: string, label: string, onPress: () => void }[], fab?: { label: string, icon: string, onPress: () => void, small?: boolean }[], children?: import('react').ReactNode }} props
 */
export function TabScreen({ title, actions, fab, children }) {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  return (
    <View style={[styles.root, { paddingTop: insets.top, paddingBottom: insets.bottom + 80 }]}>
      <View style={styles.bar}>
        <Text accessibilityRole="header" style={[type.largeTitle, styles.title, { color: theme.text }]}>
          {title}
        </Text>
        {actions?.map((a) => (
          <Touchable
            key={a.label}
            radius={24}
            rippleColor={`${theme.text}1F`}
            outerStyle={styles.actionWrap}
            accessibilityRole="button"
            accessibilityLabel={a.label}
            onPress={a.onPress}
            style={styles.action}
          >
            <MaterialCommunityIcons name={a.icon} size={26} color={theme.text} />
          </Touchable>
        ))}
      </View>
      {children}
      {fab?.length ? <FabStack items={fab} /> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  title: { flex: 1 },
  bar: {
    minHeight: 112,
    flexDirection: 'row',
    alignItems: 'flex-end',
    paddingHorizontal: space.xl,
    paddingBottom: space.lg,
  },
  actionWrap: { marginBottom: -4 },
  action: { width: 48, height: 48, alignItems: 'center', justifyContent: 'center' },
});
