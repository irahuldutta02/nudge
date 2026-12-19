import { Pressable, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { router } from 'expo-router';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';
import { Button } from '../m3/Button';

/**
 * Material 3 small top app bar for screens pushed over the tabs: a navigation icon (close for
 * "Cancel", back arrow otherwise), the title, and an optional action button such as Save.
 */
export function StackScreen({ title, leftLabel = 'Back', actionLabel, onAction, actionDisabled, children }) {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  const close = leftLabel === 'Cancel';
  return (
    <View style={[styles.root, { paddingTop: insets.top, paddingBottom: insets.bottom }]}>
      <View style={styles.header}>
        <Pressable
          accessibilityRole="button"
          accessibilityLabel={close ? 'Close' : 'Back'}
          onPress={() => (router.canGoBack() ? router.back() : router.replace('/'))}
          android_ripple={{ color: `${theme.text}1F`, borderless: true, radius: 24 }}
          style={styles.nav}
        >
          <MaterialCommunityIcons name={close ? 'close' : 'arrow-left'} size={24} color={theme.text} />
        </Pressable>
        <Text
          accessibilityRole="header"
          numberOfLines={1}
          style={[type.title, styles.title, { color: theme.text }]}
        >
          {title}
        </Text>
        {actionLabel ? (
          <Button label={actionLabel} onPress={onAction} disabled={actionDisabled} />
        ) : (
          <View style={styles.nav} />
        )}
      </View>
      {children}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: space.sm,
    paddingRight: space.lg,
    minHeight: 64,
    gap: space.xs,
  },
  nav: { width: 48, height: 48, alignItems: 'center', justifyContent: 'center' },
  title: { flex: 1, paddingLeft: space.xs },
});
