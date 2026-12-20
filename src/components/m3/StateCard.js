import { StyleSheet, View } from 'react-native';
import { useTheme } from '../../theme/ThemeProvider';
import { Card } from './Card';

/**
 * The card used for alarms and groups. On, it is a filled tonal card; off, it is an outline on the page color and keeps exactly the
 * same size and turns into an outline, so switching never moves anything around it.
 */
export function StateCard({ enabled, children }) {
  const theme = useTheme();
  return (
    <Card borderRadius={28} style={{ backgroundColor: enabled ? theme.surfaceContainer : theme.background }}>
      <View style={[styles.outline, { borderColor: enabled ? 'transparent' : theme.outlineVariant }]}>
        {children}
      </View>
    </Card>
  );
}

const styles = StyleSheet.create({ outline: { borderWidth: 1, borderRadius: 28, overflow: 'hidden' } });
