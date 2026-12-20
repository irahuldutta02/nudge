import { StyleSheet, Text, View } from 'react-native';
import { Touchable } from './Touchable';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { router } from 'expo-router';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';
import { Button } from '../m3/Button';

/**
 * Material 3 small top app bar for screens pushed over the tabs: a navigation icon (close for
 * "Cancel", back arrow otherwise) and the title. An action such as Save or Create becomes a full-width
 * button pinned to the bottom, so it stays in reach however long the form is.
 */
export function StackScreen({ title, leftLabel = 'Back', actionLabel, onAction, actionDisabled, children }) {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  const close = leftLabel === 'Cancel';
  return (
    <View style={[styles.root, { paddingTop: insets.top, paddingBottom: insets.bottom }]}>
      <View style={styles.header}>
        <Touchable
          radius={24}
          rippleColor={`${theme.text}1F`}
          accessibilityRole="button"
          accessibilityLabel={close ? 'Close' : 'Back'}
          onPress={() => (router.canGoBack() ? router.back() : router.replace('/'))}
          style={styles.nav}
        >
          <MaterialCommunityIcons name={close ? 'close' : 'arrow-left'} size={24} color={theme.text} />
        </Touchable>
        <Text
          accessibilityRole="header"
          numberOfLines={1}
          style={[type.title, styles.title, { color: theme.text }]}
        >
          {title}
        </Text>
        <View style={styles.nav} />
      </View>
      <View style={styles.body}>{children}</View>
      {actionLabel ? (
        <View
          style={[styles.bar, { borderTopColor: theme.outlineVariant, backgroundColor: theme.background }]}
        >
          <Button fullWidth label={actionLabel} onPress={onAction} disabled={actionDisabled} />
        </View>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  body: { flex: 1 },
  bar: {
    paddingHorizontal: space.lg,
    paddingTop: space.md,
    paddingBottom: space.md,
    borderTopWidth: StyleSheet.hairlineWidth,
  },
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
