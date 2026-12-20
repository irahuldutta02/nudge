import { useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { Touchable } from '../../components/ui/Touchable';
import { Calendar } from '../../components/ui/Calendar';
import { Stepper } from '../../components/ui/Stepper';
import { pickDate } from './pickTime';
import { Chip } from '../../components/ui/Chip';
import { Row, SwitchRow } from '../../components/ui/Row';
import { Section } from '../../components/ui/Section';
import { getSoundTitle, pickSound } from '../../../modules/nudge-native';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';
import {
  DAYS,
  EVERY_DAY,
  REPEAT_MODES,
  RING_STYLES,
  SNOOZE_OPTIONS,
  WEEKDAYS,
  WEEKEND,
  dateKey,
  formatTime,
  parseDateKey,
  repeatModeOf,
  repeatPatch,
} from './model';

/**
 * The settings shared by the alarm editor and the group generator: repeat (once, daily, weekly,
 * monthly, yearly or calendar dates), ring style, sound, vibration and snooze.
 *
 * `value.repeatMode` ('once' | 'daily' | 'week' | 'monthly' | 'yearly' | 'dates') is UI state; callers strip it before saving.
 *
 * @param {{ value: Partial<import('../../../modules/nudge-native').Alarm> & { repeatMode?: string },
 *   onChange: (patch: Partial<import('../../../modules/nudge-native').Alarm>) => void }} props
 */
export function AlarmOptions({ value, onChange }) {
  const theme = useTheme();
  const mode = value.repeatMode ?? repeatModeOf(value);
  const [soundTitle, setSoundTitle] = useState(() => getSoundTitle(value.soundUri ?? null));

  const toggleDay = (bit) => onChange({ days: value.days & bit ? value.days & ~bit : value.days | bit });
  const toggleDate = (key) => {
    const dates = value.dates ?? [];
    onChange({ dates: dates.includes(key) ? dates.filter((d) => d !== key) : [...dates, key].sort() });
  };
  // Only one repeat style is active at a time.
  const switchMode = (next) => onChange(repeatPatch(next, value));
  const choosePreset = (mask) => onChange({ days: value.days === mask ? 0 : mask });
  const interval = value.interval ?? 1;
  const anchor = value.anchor || dateKey(new Date());
  const longDate = (key) =>
    parseDateKey(key).toLocaleDateString([], {
      weekday: 'short',
      month: 'short',
      day: 'numeric',
      year: 'numeric',
    });
  const shortDate = (key) =>
    parseDateKey(key).toLocaleDateString([], { day: 'numeric', month: 'short', year: 'numeric' });
  const repeats = mode === 'daily' || mode === 'week' || mode === 'monthly' || mode === 'yearly';

  const choose = async () => {
    const result = await pickSound(value.soundUri ?? null);
    if (result.cancelled) return;
    onChange({ soundUri: result.uri });
    setSoundTitle(getSoundTitle(result.uri));
  };

  return (
    <>
      <Section title="Repeat">
        <View style={styles.chips}>
          {REPEAT_MODES.map((m) => (
            <Chip
              key={m.value}
              label={m.label}
              selected={mode === m.value}
              onPress={() => switchMode(m.value)}
            />
          ))}
        </View>
        {mode === 'once' ? (
          <Text style={[type.footnote, { color: theme.textSecondary }]}>
            Rings once at the next occurrence of this time, then switches off.
          </Text>
        ) : null}
        {mode === 'week' ? (
          <>
            <View style={styles.days}>
              {DAYS.map((d) => (
                <Chip
                  circle
                  key={d.bit}
                  label={d.short}
                  accessibilityLabel={d.name}
                  selected={!!(value.days & d.bit)}
                  onPress={() => toggleDay(d.bit)}
                />
              ))}
            </View>
            <View style={styles.chips}>
              <Chip
                label="Weekdays"
                selected={value.days === WEEKDAYS}
                onPress={() => choosePreset(WEEKDAYS)}
              />
              <Chip
                label="Weekends"
                selected={value.days === WEEKEND}
                onPress={() => choosePreset(WEEKEND)}
              />
              <Chip
                label="Every day"
                selected={value.days === EVERY_DAY}
                onPress={() => choosePreset(EVERY_DAY)}
              />
            </View>
            <Text style={[type.footnote, { color: theme.textSecondary }]}>
              {value.days
                ? 'Repeats on the selected days.'
                : 'No days selected: rings once, then switches off.'}
            </Text>
          </>
        ) : null}
        {repeats ? (
          <>
            <Stepper
              label={`Every ${interval === 1 ? UNIT_LABEL[mode] : `${interval} ${UNIT_LABEL[mode]}s`}`}
              value={interval}
              min={1}
              max={99}
              onChange={(n) => onChange({ interval: n, anchor })}
            />
            <Row
              label={START_LABEL[mode]}
              value={longDate(anchor)}
              onPress={() => pickDate(anchor, (key) => onChange({ anchor: key }))}
            />
            <Row
              label="Ends"
              value={value.endDate ? longDate(value.endDate) : 'Never'}
              onPress={() =>
                pickDate(
                  value.endDate || anchor,
                  (key) => onChange({ endDate: key < anchor ? anchor : key }),
                  {
                    min: parseDateKey(anchor),
                  },
                )
              }
            />
            {value.endDate ? (
              <Chip label="Never end" selected={false} onPress={() => onChange({ endDate: '' })} />
            ) : null}
          </>
        ) : null}
        {mode === 'dates' ? (
          <>
            <Calendar selected={value.dates ?? []} onToggle={toggleDate} />
            <Text style={[type.footnote, { color: theme.textSecondary }]}>
              {datesSummary(value.dates ?? [])}
            </Text>
            <View style={styles.dateGrid}>
              {[...(value.dates ?? [])].sort().map((key) => (
                <Touchable
                  key={key}
                  radius={18}
                  rippleColor={`${theme.onSecondaryContainer}33`}
                  outerStyle={styles.dateOuter}
                  accessibilityRole="button"
                  accessibilityLabel={`Remove ${longDate(key)}`}
                  onPress={() => toggleDate(key)}
                  style={[styles.dateChip, { backgroundColor: theme.secondaryContainer }]}
                >
                  <Text
                    numberOfLines={1}
                    style={[type.label, styles.flex, { color: theme.onSecondaryContainer }]}
                  >
                    {shortDate(key)}
                  </Text>
                  <MaterialCommunityIcons name="close" size={18} color={theme.onSecondaryContainer} />
                </Touchable>
              ))}
            </View>
          </>
        ) : null}
      </Section>

      <Section title="Ring style">
        {RING_STYLES.map((s) => (
          <Row
            key={s.value}
            label={s.label}
            subtitle={s.hint}
            selected={value.ringStyle === s.value}
            onPress={() => onChange({ ringStyle: s.value })}
          />
        ))}
      </Section>

      {value.ringStyle !== 2 ? (
        <Section title="Sound">
          <Row label="Alarm sound" value={soundTitle ?? 'Default'} onPress={choose} />
          <SwitchRow
            label="Vibrate"
            value={!!value.vibrate}
            onValueChange={(v) => onChange({ vibrate: v })}
          />
        </Section>
      ) : null}

      {value.ringStyle !== 2 ? (
        <Section title="Snooze" footer="Snooze appears on the ring screen and in the notification.">
          <View style={styles.chips}>
            {SNOOZE_OPTIONS.map((m) => (
              <Chip
                key={m}
                label={m === 0 ? 'Off' : `${m} min`}
                selected={value.snoozeMinutes === m}
                onPress={() => onChange({ snoozeMinutes: m })}
              />
            ))}
          </View>
        </Section>
      ) : null}
    </>
  );
}

const UNIT_LABEL = { daily: 'day', week: 'week', monthly: 'month', yearly: 'year' };
const START_LABEL = {
  daily: 'Starts on',
  week: 'Starts the week of',
  monthly: 'Day of month, starting',
  yearly: 'Date, starting',
};

function datesSummary(dates) {
  if (dates.length === 0) return 'Tap days to select them. The alarm rings only on the selected dates.';
  return `${dates.length} ${dates.length === 1 ? 'date' : 'dates'} selected. Tap a date below to remove it.`;
}

export { formatTime };

const styles = StyleSheet.create({
  flex: { flex: 1 },
  chips: { flexDirection: 'row', flexWrap: 'wrap', gap: space.sm },
  dateChip: {
    height: 36,
    paddingLeft: 14,
    paddingRight: 8,
    borderRadius: 18,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 6,
    overflow: 'hidden',
  },
  dateOuter: { width: '48.5%' },
  dateGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: space.sm },
  days: { flexDirection: 'row', justifyContent: 'space-between' },
});
