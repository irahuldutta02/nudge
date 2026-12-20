import { useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { Touchable } from './Touchable';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { dateKey } from '../../features/alarms/model';
import { useTheme } from '../../theme/ThemeProvider';
import { type } from '../../theme/tokens';

const WEEKDAY_LABELS = ['M', 'T', 'W', 'T', 'F', 'S', 'S'];

/** Cells for one month, Monday-first; null pads the grid. */
export function monthCells(year, month) {
  const first = new Date(year, month, 1);
  const lead = (first.getDay() + 6) % 7;
  const days = new Date(year, month + 1, 0).getDate();
  const cells = [];
  for (let i = 0; i < lead; i++) cells.push(null);
  for (let d = 1; d <= days; d++) cells.push(new Date(year, month, d));
  while (cells.length % 7 !== 0) cells.push(null);
  return cells;
}

/**
 * Multi-select month calendar. Past days are disabled.
 * @param {{ selected: string[], onToggle: (key: string) => void, today?: Date }} props
 */
export function Calendar({ selected, onToggle, today = new Date() }) {
  const theme = useTheme();
  const [cursor, setCursor] = useState({ y: today.getFullYear(), m: today.getMonth() });
  const todayKey = dateKey(today);
  const cells = monthCells(cursor.y, cursor.m);
  const title = new Date(cursor.y, cursor.m, 1).toLocaleDateString([], { month: 'long', year: 'numeric' });
  const atCurrentMonth = cursor.y === today.getFullYear() && cursor.m === today.getMonth();
  const move = (delta) => {
    const d = new Date(cursor.y, cursor.m + delta, 1);
    setCursor({ y: d.getFullYear(), m: d.getMonth() });
  };

  const rows = [];
  for (let i = 0; i < cells.length; i += 7) rows.push(cells.slice(i, i + 7));

  return (
    <View style={styles.wrap}>
      <View style={styles.header}>
        <Touchable
          radius={24}
          rippleColor={`${theme.text}1F`}
          accessibilityRole="button"
          accessibilityLabel="Previous month"
          disabled={atCurrentMonth}
          onPress={() => move(-1)}
          style={[styles.nav, { opacity: atCurrentMonth ? 0.3 : 1 }]}
        >
          <MaterialCommunityIcons name="chevron-left" size={24} color={theme.text} />
        </Touchable>
        <Text accessibilityRole="header" style={[type.headline, { color: theme.text }]}>
          {title}
        </Text>
        <Touchable
          radius={24}
          rippleColor={`${theme.text}1F`}
          accessibilityRole="button"
          accessibilityLabel="Next month"
          onPress={() => move(1)}
          style={styles.nav}
        >
          <MaterialCommunityIcons name="chevron-right" size={24} color={theme.text} />
        </Touchable>
      </View>
      <View style={styles.weekRow}>
        {WEEKDAY_LABELS.map((l, i) => (
          <Text key={i} style={[type.footnote, styles.weekday, { color: theme.textSecondary }]}>
            {l}
          </Text>
        ))}
      </View>
      {rows.map((row, r) => (
        <View key={r} style={styles.weekRow}>
          {row.map((d, c) => {
            if (!d) return <View key={c} style={styles.cell} />;
            const key = dateKey(d);
            const isSelected = selected.includes(key);
            const past = key < todayKey;
            return (
              <View key={c} style={styles.cell}>
                <Touchable
                  radius={20}
                  rippleColor={`${theme.primary}33`}
                  outerStyle={[
                    styles.dayOuter,
                    isSelected && { backgroundColor: theme.primary },
                    !isSelected && key === todayKey && { borderColor: theme.outline, borderWidth: 1 },
                  ]}
                  accessibilityRole="button"
                  accessibilityLabel={d.toLocaleDateString([], {
                    weekday: 'long',
                    month: 'long',
                    day: 'numeric',
                  })}
                  accessibilityState={{ selected: isSelected, disabled: past }}
                  disabled={past}
                  onPress={() => {
                    onToggle(key);
                  }}
                  style={styles.day}
                >
                  <Text
                    style={[
                      type.callout,
                      { color: isSelected ? theme.onPrimary : theme.text, opacity: past ? 0.3 : 1 },
                    ]}
                  >
                    {d.getDate()}
                  </Text>
                </Touchable>
              </View>
            );
          })}
        </View>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: 2 },
  header: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  nav: { width: 48, height: 48, alignItems: 'center', justifyContent: 'center' },
  weekRow: { flexDirection: 'row' },
  cell: { flex: 1, height: 44, alignItems: 'center', justifyContent: 'center', textAlign: 'center' },
  weekday: { flex: 1, height: 28, textAlign: 'center', textAlignVertical: 'center' },
  dayOuter: { width: 40, height: 40, borderRadius: 20 },
  day: { width: 40, height: 40, alignItems: 'center', justifyContent: 'center' },
});
