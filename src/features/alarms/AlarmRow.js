import { Pressable, StyleSheet, Text, View } from 'react-native';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { StateCard } from '../../components/m3/StateCard';
import { Touchable } from '../../components/ui/Touchable';
import { Toggle } from '../../components/ui/Toggle';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';
import { DAYS, formatNext, formatTime, repeatModeOf, repeatSummary, splitTime } from './model';

/**
 * One alarm in a list: a large time with a small AM/PM, the label, a weekday strip (or a repeat
 * pill), a switch, and the next ring with an inline Skip action. Tapping the card
 * opens the editor.
 *
 * @param {{ alarm: import('../../../modules/nudge-native').Alarm, groupName?: string,
 *   onPress: () => void, onToggle: (enabled: boolean) => void, onSkip: (skip: boolean) => void }} props
 */
export function AlarmRow({ alarm, groupName, onPress, onToggle, onSkip }) {
  const theme = useTheme();
  const time = formatTime(alarm.hour, alarm.minute);
  const { clock, period } = splitTime(time);
  const mode = repeatModeOf(alarm);
  const weekly = mode === 'week' && (alarm.interval ?? 1) === 1 && !alarm.endDate && alarm.days !== 0;
  const repeats = alarm.days !== 0 || !!alarm.freq || (alarm.dates?.length ?? 0) > 0;
  const skipping = alarm.skipDate != null && alarm.enabled;
  const name = alarm.label || '';
  const title = name || 'Alarm';
  const summary = repeatSummary(alarm);
  const nextLine = !alarm.enabled
    ? 'Off'
    : alarm.next == null
      ? 'Will not ring again'
      : formatNext(alarm.next);
  const description = `${time}, ${title}, ${summary}, ${nextLine === 'Off' ? nextLine : `Next: ${nextLine}`}`;
  const canSkip = repeats && alarm.enabled && (alarm.next != null || skipping);
  const strong = alarm.enabled ? theme.text : theme.textSecondary;

  return (
    <StateCard enabled={alarm.enabled}>
      <Pressable
        accessibilityRole="button"
        accessibilityLabel={description}
        accessibilityHint="Opens the alarm editor"
        onPress={onPress}
        android_ripple={{ color: `${theme.text}1F` }}
        style={styles.main}
      >
        <View style={styles.top}>
          <View style={styles.flex}>
            <View style={styles.timeRow}>
              <Text style={[styles.time, { color: strong }]}>{clock}</Text>
              {period ? <Text style={[type.headline, { color: theme.textSecondary }]}>{period}</Text> : null}
            </View>
            {name || groupName ? (
              <Text numberOfLines={1} style={[type.headline, { color: strong }]}>
                {name}
                {groupName ? (
                  <Text style={{ color: theme.textSecondary }}>{name ? `  ·  ${groupName}` : groupName}</Text>
                ) : null}
              </Text>
            ) : null}
            {weekly ? (
              <View style={styles.days}>
                {DAYS.map((d) => {
                  const on = (alarm.days & d.bit) !== 0;
                  return (
                    <View
                      key={d.bit}
                      style={[
                        styles.day,
                        on
                          ? { backgroundColor: alarm.enabled ? theme.primary : theme.outline }
                          : { backgroundColor: theme.surfaceContainerHigh },
                      ]}
                    >
                      <Text style={[type.caption, { color: on ? theme.onPrimary : theme.textSecondary }]}>
                        {d.short}
                      </Text>
                    </View>
                  );
                })}
              </View>
            ) : (
              <View style={[styles.pill, { backgroundColor: theme.secondaryContainer }]}>
                <MaterialCommunityIcons
                  name={repeats ? 'repeat' : 'numeric-1-circle-outline'}
                  size={14}
                  color={theme.onSecondaryContainer}
                />
                <Text numberOfLines={1} style={[type.caption, { color: theme.onSecondaryContainer }]}>
                  {summary}
                </Text>
              </View>
            )}
          </View>
          <Toggle label={`${title} at ${time}`} value={alarm.enabled} onValueChange={onToggle} />
        </View>
        <View style={styles.nextRow}>
          <MaterialCommunityIcons
            name={alarm.enabled ? 'clock-outline' : 'bell-off-outline'}
            size={16}
            color={theme.textSecondary}
          />
          <Text numberOfLines={1} style={[type.callout, styles.flex, { color: theme.textSecondary }]}>
            {nextLine}
          </Text>
        </View>
        {canSkip ? (
          <View style={styles.skipRow}>
            <Touchable
              radius={18}
              rippleColor={`${theme.primary}33`}
              accessibilityRole="button"
              accessibilityLabel={skipping ? 'Skipping next ring. Tap to undo' : 'Skip next ring'}
              accessibilityState={{ selected: skipping }}
              onPress={() => onSkip(!skipping)}
              style={[styles.action, skipping && { backgroundColor: theme.secondaryContainer }]}
            >
              <Text style={[type.label, { color: skipping ? theme.onSecondaryContainer : theme.primary }]}>
                {skipping ? 'Skipping next' : 'Skip next'}
              </Text>
            </Touchable>
          </View>
        ) : null}
      </Pressable>
    </StateCard>
  );
}

const styles = StyleSheet.create({
  main: { paddingHorizontal: space.xl, paddingTop: space.md, paddingBottom: space.sm },
  top: { flexDirection: 'row', alignItems: 'flex-start', gap: space.md },
  flex: { flex: 1 },
  timeRow: { flexDirection: 'row', alignItems: 'baseline', gap: 6 },
  time: { fontSize: 48, lineHeight: 54, fontWeight: '300', letterSpacing: -1 },
  days: { flexDirection: 'row', alignItems: 'center', gap: 6, height: 26, marginTop: space.xs },
  day: { width: 26, height: 26, borderRadius: 13, alignItems: 'center', justifyContent: 'center' },
  pill: {
    flexDirection: 'row',
    alignItems: 'center',
    alignSelf: 'flex-start',
    gap: 6,
    height: 26,
    paddingHorizontal: 10,
    borderRadius: 13,
    marginTop: space.xs,
    maxWidth: '100%',
  },
  nextRow: { flexDirection: 'row', alignItems: 'center', gap: 6, marginTop: space.xs, minHeight: 28 },
  skipRow: { flexDirection: 'row', marginTop: space.xs },
  action: {
    height: 36,
    paddingHorizontal: 10,
    borderRadius: 18,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 4,
  },
});
