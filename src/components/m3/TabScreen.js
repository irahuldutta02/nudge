import { StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';
import { Fab } from './Fab';

/** Tab page scaffold: a large top app bar title, content, and an optional extended FAB. */
export function TabScreen({ title, fab, children }) {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  return (
    <View style={[styles.root, { paddingTop: insets.top, paddingBottom: insets.bottom + 80 }]}>
      <View style={styles.bar}>
        <Text accessibilityRole="header" style={[type.largeTitle, { color: theme.text }]}>
          {title}
        </Text>
      </View>
      {children}
      {fab ? <Fab {...fab} /> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  bar: { minHeight: 112, justifyContent: 'flex-end', paddingHorizontal: space.xl, paddingBottom: space.lg },
});
