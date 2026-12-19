import { ActivityIndicator, StyleSheet, Text, View } from 'react-native';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';
import { Button } from './Button';

/** Shared loading / empty / error states, used by every screen. */

export function LoadingState({ label = 'Loading' }) {
  const theme = useTheme();
  return (
    <View style={styles.center} accessibilityRole="progressbar" accessibilityLabel={label}>
      <ActivityIndicator size="large" color={theme.primary} />
    </View>
  );
}

export function EmptyState({ icon = 'inbox-outline', title, message, actionLabel, onAction }) {
  const theme = useTheme();
  return (
    <View style={styles.anchored}>
      <View style={[styles.badge, { backgroundColor: theme.secondaryContainer }]}>
        <MaterialCommunityIcons name={icon} size={40} color={theme.onSecondaryContainer} />
      </View>
      <Text accessibilityRole="header" style={[type.title, styles.text, { color: theme.text }]}>
        {title}
      </Text>
      <Text style={[type.body, styles.text, { color: theme.textSecondary }]}>{message}</Text>
      {actionLabel ? <Button label={actionLabel} onPress={onAction} /> : null}
    </View>
  );
}

export function ErrorState({ title = 'Something went wrong', message, onRetry }) {
  const theme = useTheme();
  return (
    <View style={styles.anchored}>
      <View style={[styles.badge, { backgroundColor: theme.surfaceContainerHigh }]}>
        <MaterialCommunityIcons name="alert-circle-outline" size={40} color={theme.error} />
      </View>
      <Text accessibilityRole="header" style={[type.title, styles.text, { color: theme.text }]}>
        {title}
      </Text>
      <Text style={[type.body, styles.text, { color: theme.textSecondary }]}>{message}</Text>
      {onRetry ? <Button label="Try again" variant="tonal" onPress={onRetry} /> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', padding: space.xxl, gap: space.lg },
  // Empty and error states start at the same height on every screen, so the icon and title never
  // jump when the message is longer or shorter.
  anchored: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'flex-start',
    paddingTop: 140,
    paddingHorizontal: space.xxl,
    gap: space.lg,
  },
  badge: { width: 80, height: 80, borderRadius: 40, alignItems: 'center', justifyContent: 'center' },
  text: { textAlign: 'center' },
});
