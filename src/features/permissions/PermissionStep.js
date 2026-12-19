import { useState } from 'react';
import { ScrollView, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Button } from '../../components/m3/Button';
import { Card } from '../../components/m3/Card';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';
import { PERMISSIONS } from './definitions';

/**
 * One permission at a time. `variant="blocked"` is shown after setup when a permission
 * goes missing again: it states plainly that Nudge will not work, and offers no way past.
 * @param {{ permission: typeof PERMISSIONS[number], status: Record<string, boolean>, variant: 'setup'|'blocked', onGrant: () => void, onAcknowledge?: () => void }} props
 */
export function PermissionStep({ permission, status, variant, onGrant, onAcknowledge }) {
  const [opened, setOpened] = useState(false);
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  const blocked = variant === 'blocked';
  const granted = PERMISSIONS.filter((p) => status[p.key] === true).length;
  const step = PERMISSIONS.findIndex((p) => p.key === permission.key) + 1;

  return (
    <ScrollView
      contentContainerStyle={[
        styles.content,
        { paddingTop: insets.top + space.xxl, paddingBottom: insets.bottom + space.xxl },
      ]}
    >
      {blocked ? null : (
        <Text
          style={[type.caption, { color: theme.textSecondary }]}
          accessibilityLabel={`Step ${step} of ${PERMISSIONS.length}, ${granted} allowed`}
        >
          Step {step} of {PERMISSIONS.length} · {granted} allowed
        </Text>
      )}
      <Text
        accessibilityRole="header"
        style={[type.largeTitle, { color: blocked ? theme.error : theme.text }]}
      >
        {blocked ? `${permission.title} is off` : permission.title}
      </Text>

      <Card contentStyle={styles.card}>
        {blocked ? (
          <Text style={[type.headline, { color: theme.error }]}>
            Nudge will not work without this permission. Your alarms may not ring.
          </Text>
        ) : null}
        <Text style={[type.body, { color: theme.text }]}>{permission.reason}</Text>
      </Card>

      <View style={styles.dots} accessibilityElementsHidden importantForAccessibility="no">
        {PERMISSIONS.map((p) => {
          const current = p.key === permission.key;
          const done = status[p.key] === true;
          return (
            <View
              key={p.key}
              style={[
                styles.dot,
                current && styles.dotCurrent,
                {
                  backgroundColor: current ? theme.primary : done ? theme.success : theme.outlineVariant,
                },
              ]}
            />
          );
        })}
      </View>

      <Button
        label={permission.action}
        onPress={() => {
          setOpened(true);
          onGrant();
        }}
        hint="Opens the Android setting that turns this permission on"
      />
      {onAcknowledge && opened ? (
        <>
          <Text style={[type.footnote, { color: theme.textSecondary }]}>
            Some phones, such as Xiaomi, keep their own battery setting that Nudge cannot read. If you set
            Battery saver to No restrictions for Nudge, continue here.
          </Text>
          <Button
            label="I've allowed it, continue"
            variant="tonal"
            onPress={onAcknowledge}
            hint="Skips the automatic check for this permission"
          />
        </>
      ) : null}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  content: {
    flexGrow: 1,
    justifyContent: 'flex-start',
    paddingTop: 120,
    paddingHorizontal: space.xl,
    gap: space.xl,
  },
  card: { padding: space.xl, gap: space.md },
  dots: { flexDirection: 'row', gap: space.sm, justifyContent: 'center' },
  dot: { width: 8, height: 8, borderRadius: 4 },
  dotCurrent: { width: 24 },
});
