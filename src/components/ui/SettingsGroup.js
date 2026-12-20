import { Children, Fragment } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { Card } from '../m3/Card';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';

/**
 * Titled settings group: a small primary label above one tonal card whose items are separated by
 * inset dividers, like the Android system settings.
 */
export function SettingsGroup({ title, footer, children }) {
  const theme = useTheme();
  const items = Children.toArray(children).filter(Boolean);
  return (
    <View style={styles.wrap}>
      {title ? (
        <Text accessibilityRole="header" style={[type.label, styles.title, { color: theme.primary }]}>
          {title}
        </Text>
      ) : null}
      <Card borderRadius={24}>
        {items.map((child, i) => (
          <Fragment key={child.key ?? i}>
            {i > 0 ? <View style={[styles.divider, { backgroundColor: theme.outlineVariant }]} /> : null}
            {child}
          </Fragment>
        ))}
      </Card>
      {footer ? (
        <Text style={[type.footnote, styles.footer, { color: theme.textSecondary }]}>{footer}</Text>
      ) : null}
    </View>
  );
}

/**
 * One settings item: a round icon, a title with supporting text, an optional trailing element, and
 * optional content below (chips, steps). Pass `onPress` to make the whole row tappable.
 *
 * @param {{ icon?: string, title: string, subtitle?: string, trailing?: import('react').ReactNode,
 *   onPress?: () => void, tone?: 'default'|'success'|'danger', hint?: string,
 *   children?: import('react').ReactNode }} props
 */
export function SettingsItem({ icon, title, subtitle, trailing, onPress, tone = 'default', hint, children }) {
  const theme = useTheme();
  const iconBg = tone === 'danger' ? theme.surfaceContainerHigh : theme.secondaryContainer;
  const iconFg =
    tone === 'danger' ? theme.error : tone === 'success' ? theme.success : theme.onSecondaryContainer;
  const top = (
    <View style={styles.row}>
      {icon ? (
        <View style={[styles.icon, { backgroundColor: iconBg }]}>
          <MaterialCommunityIcons name={icon} size={22} color={iconFg} />
        </View>
      ) : null}
      <View style={styles.flex}>
        <Text style={[type.body, { color: theme.text }]}>{title}</Text>
        {subtitle ? <Text style={[type.callout, { color: theme.textSecondary }]}>{subtitle}</Text> : null}
      </View>
      {trailing ??
        (onPress ? (
          <MaterialCommunityIcons name="chevron-right" size={24} color={theme.textSecondary} />
        ) : null)}
    </View>
  );
  return (
    <View>
      {onPress ? (
        <Pressable
          accessibilityRole="button"
          accessibilityLabel={subtitle ? `${title}, ${subtitle}` : title}
          accessibilityHint={hint}
          onPress={onPress}
          android_ripple={{ color: `${theme.text}1F` }}
        >
          {top}
        </Pressable>
      ) : (
        top
      )}
      {children ? <View style={styles.extra}>{children}</View> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.sm },
  title: { paddingHorizontal: space.lg },
  footer: { paddingHorizontal: space.lg },
  divider: { height: StyleSheet.hairlineWidth, marginLeft: 72 },
  row: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: space.lg,
    minHeight: 64,
    paddingHorizontal: space.lg,
    paddingVertical: space.md,
  },
  flex: { flex: 1 },
  icon: { width: 40, height: 40, borderRadius: 20, alignItems: 'center', justifyContent: 'center' },
  extra: { paddingLeft: 72, paddingRight: space.lg, paddingBottom: space.lg, gap: space.sm },
});
