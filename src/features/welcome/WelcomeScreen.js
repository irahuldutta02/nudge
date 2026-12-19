import { StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { Button } from '../../components/m3/Button';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';

export function WelcomeScreen({ onStart }) {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  return (
    <View style={[styles.root, { paddingTop: insets.top, paddingBottom: insets.bottom + space.xl }]}>
      <View style={styles.hero}>
        <View style={[styles.badge, { backgroundColor: theme.primaryContainer }]}>
          <MaterialCommunityIcons name="alarm" size={56} color={theme.onPrimaryContainer} />
        </View>
        <Text accessibilityRole="header" style={[type.largeTitle, styles.centered, { color: theme.text }]}>
          Nudge
        </Text>
        <Text style={[type.body, styles.centered, { color: theme.textSecondary }]}>
          Alarms that work the way your day does: grouped, scheduled by calendar, and always on time.
        </Text>
      </View>
      <Button label="Get started" onPress={onStart} />
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, paddingHorizontal: space.xl },
  hero: { flex: 1, justifyContent: 'center', alignItems: 'center', gap: space.lg },
  badge: { width: 112, height: 112, borderRadius: 32, alignItems: 'center', justifyContent: 'center' },
  centered: { textAlign: 'center' },
});
