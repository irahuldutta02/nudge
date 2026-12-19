import { StyleSheet, Text, View } from 'react-native';
import { Card } from '../m3/Card';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';

/** Titled group: a primary-colored label above a tonal card, as in Google's settings screens. */
export function Section({ title, footer, children }) {
  const theme = useTheme();
  return (
    <View style={styles.wrap}>
      {title ? (
        <Text accessibilityRole="header" style={[type.label, styles.title, { color: theme.primary }]}>
          {title}
        </Text>
      ) : null}
      <Card contentStyle={styles.card}>{children}</Card>
      {footer ? (
        <Text style={[type.footnote, styles.footer, { color: theme.textSecondary }]}>{footer}</Text>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.sm },
  title: { paddingHorizontal: space.lg },
  footer: { paddingHorizontal: space.lg },
  card: { padding: space.lg, gap: space.md },
});
