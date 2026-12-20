import { StyleSheet, Text, View } from 'react-native';
import { useTheme } from '../../theme/ThemeProvider';
import { radius, space, type } from '../../theme/tokens';
import { Touchable } from './Touchable';

/**
 * A single row of equal-width choices where exactly one is picked, for short labels like numbers.
 * @param {{ options: { value: *, label: string }[], value: *, onChange: (v: *) => void, label: string }} props
 */
export function Segmented({ options, value, onChange, label }) {
  const theme = useTheme();
  return (
    <View
      accessibilityRole="radiogroup"
      accessibilityLabel={label}
      style={[styles.track, { backgroundColor: theme.surfaceContainerHigh }]}
    >
      {options.map((o) => {
        const picked = o.value === value;
        return (
          <Touchable
            key={String(o.value)}
            radius={radius.pill}
            rippleColor={`${theme.text}1F`}
            accessibilityRole="radio"
            accessibilityLabel={o.label}
            accessibilityState={{ selected: picked, checked: picked }}
            onPress={() => onChange(o.value)}
            outerStyle={styles.cellOuter}
            style={[styles.cell, picked && { backgroundColor: theme.primary }]}
          >
            <Text style={[type.label, { color: picked ? theme.onPrimary : theme.textSecondary }]}>
              {o.label}
            </Text>
          </Touchable>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  track: { flexDirection: 'row', borderRadius: radius.pill, padding: space.xs, gap: 2 },
  cellOuter: { flex: 1 },
  cell: { height: 40, alignItems: 'center', justifyContent: 'center', borderRadius: radius.pill },
});
