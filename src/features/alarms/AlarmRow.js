import { Pressable, StyleSheet, Text, View } from 'react-native';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { Card } from '../../components/m3/Card';
import { Toggle } from '../../components/ui/Toggle';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';
import { previewAlarm } from './actions';
import { formatNext, formatTime, parseDateKey, repeatSummary } from './model';

/**
 * One alarm in a list, laid out like Google Clock: a large time, label and repeat below, a switch
 * on the right. Tapping opens the editor; repeating alarms get a Skip next / Undo skip action.
 *
 * @param {{ alarm: import('../../../modules/nudge-native').Alarm, groupName?: string,
 *   onPress: () => void, onToggle: (enabled: boolean) => void, onSkip: (skip: boolean) => void }} props
 */
export function AlarmRow({ alarm, groupName, onPress, onToggle, onSkip }) {
  const theme = useTheme();
  const time = formatTime(alarm.hour, alarm.minute);
  const repeats = alarm.days !== 0 || !!alarm.freq || (alarm.dates?.length ?? 0) > 0;
  const skipping = alarm.skipDate != null && alarm.enabled;
  const title = alarm.label || 'Alarm';
  const nextLine = !alarm.enabled
    ? 'Off'
    : alarm.next == null
      ? 'Will not ring again'
      : `Next: ${formatNext(alarm.next)}`;
  const description = `${time}, ${title}, ${repeatSummary(alarm)}, ${nextLine}`;

  return (
    <Card>
      <Pressable
        accessibilityRole="button"
        accessibilityLabel={description}
        accessibilityHint="Opens the alarm editor"
        onPress={onPress}
        android_ripple={{ color: `${theme.text}1F` }}
        style={styles.main}
      >
        <View style={styles.flex}>
          <Text style={[type.display, { color: alarm.enabled ? theme.text : theme.textSecondary }]}>
            {time}
          </Text>
          <Text
            numberOfLines={1}
            style={[type.body, { color: alarm.enabled ? theme.text : theme.textSecondary }]}
          >
            {title}
            <Text style={{ color: theme.textSecondary }}>{`  ·  ${repeatSummary(alarm)}`}</Text>
          </Text>
          <Text style={[type.callout, { color: theme.textSecondary }]}>
            {groupName ? `${groupName}  ·  ` : ''}
            {nextLine}
          </Text>
        </View>
        <Toggle label={`${title} at ${time}`} value={alarm.enabled} onValueChange={onToggle} />
      </Pressable>
      <View style={styles.actions}>
        <Pressable
          accessibilityRole="button"
          accessibilityLabel={`Preview ${title} at ${time}`}
          accessibilityHint="Rings the alarm now so you can hear it"
          onPress={() => previewAlarm(alarm)}
          android_ripple={{ color: `${theme.primary}33` }}
          style={styles.action}
        >
          <MaterialCommunityIcons name="play-circle-outline" size={20} color={theme.primary} />
          <Text style={[type.label, { color: theme.primary }]}>Preview</Text>
        </Pressable>
        {repeats && alarm.enabled && (alarm.next != null || skipping) ? (
          <Pressable
            accessibilityRole="button"
            accessibilityLabel={skipping ? 'Undo skip' : 'Skip next ring'}
            onPress={() => onSkip(!skipping)}
            android_ripple={{ color: `${theme.primary}33` }}
            style={styles.action}
          >
            <Text style={[type.label, { color: theme.primary }]}>
              {skipping
                ? `Skipping ${parseDateKey(alarm.skipDate).toLocaleDateString([], { weekday: 'short' })} · Undo`
                : 'Skip next'}
            </Text>
          </Pressable>
        ) : null}
      </View>
    </Card>
  );
}

const styles = StyleSheet.create({
  main: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: space.md,
    padding: space.xl,
    paddingBottom: space.lg,
  },
  flex: { flex: 1 },
  actions: { flexDirection: 'row', gap: space.sm, paddingHorizontal: space.md, paddingBottom: space.sm },
  action: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    minHeight: 44,
    paddingHorizontal: space.md,
    borderRadius: 22,
    overflow: 'hidden',
  },
});
