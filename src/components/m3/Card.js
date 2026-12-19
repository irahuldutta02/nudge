import { StyleSheet, View } from 'react-native';
import { useTheme } from '../../theme/ThemeProvider';
import { radius } from '../../theme/tokens';

/** Material 3 filled card: a tonal surface container with a large rounded shape and no shadow. */
export function Card({ children, style, contentStyle, borderRadius = radius.xl }) {
  const theme = useTheme();
  return (
    <View style={[styles.shell, { borderRadius, backgroundColor: theme.surfaceContainer }, style]}>
      <View style={contentStyle}>{children}</View>
    </View>
  );
}

const styles = StyleSheet.create({ shell: { overflow: 'hidden' } });
