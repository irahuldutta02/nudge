import { useState } from 'react';
import { Alert, KeyboardAvoidingView, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { router } from 'expo-router';
import { Chip } from '../../components/ui/Chip';
import { Section } from '../../components/ui/Section';
import { TextField } from '../../components/ui/TextField';
import { StackScreen } from '../../components/ui/StackScreen';
import { Stepper } from '../../components/ui/Stepper';
import { createGroupWithAlarms, getIntSetting } from '../../../modules/nudge-native';
import { AlarmOptions } from '../../features/alarms/AlarmOptions';
import { reportError } from '../../features/alarms/actions';
import { formatTime, newAlarmDefaults } from '../../features/alarms/model';
import { pickTime } from '../../features/alarms/pickTime';
import { mutate } from '../../features/alarms/store';
import { MAX_GROUP_ALARMS, generateGroupAlarms, validateGeneration } from '../../features/groups/generate';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';

const INTERVALS = [1, 2, 5, 10, 15, 30, 60];

export default function GenerateGroupScreen() {
  const theme = useTheme();
  const [name, setName] = useState('');
  const [count, setCount] = useState(4);
  const [interval, setInterval] = useState(10);
  const [options, setOptions] = useState(() => ({
    ...newAlarmDefaults(getIntSetting('default_snooze', 10)),
    hour: 6,
    minute: 0,
    days: 31,
    repeatMode: 'week',
  }));
  const [saving, setSaving] = useState(false);
  const patch = (p) => setOptions((o) => ({ ...o, ...p }));

  const problem = validateGeneration({ count, intervalMinutes: interval });
  const preview = problem
    ? []
    : generateGroupAlarms({
        startHour: options.hour,
        startMinute: options.minute,
        count,
        intervalMinutes: interval,
        baseLabel: '',
        settings: {},
      });

  const create = async () => {
    const trimmed = name.trim();
    if (!trimmed) {
      Alert.alert('Name the group', 'Give the group a name, like “Wake up”.');
      return;
    }
    if (options.repeatMode === 'dates' && options.dates.length === 0) {
      Alert.alert('Pick a date', 'Select at least one date, or pick another repeat option.');
      return;
    }
    setSaving(true);
    try {
      const { repeatMode, id: _id, hour, minute, label: _label, ...settings } = options;
      const alarms = generateGroupAlarms({
        startHour: hour,
        startMinute: minute,
        count,
        intervalMinutes: interval,
        baseLabel: trimmed,
        settings,
      });
      const id = await mutate(() => createGroupWithAlarms({ name: trimmed, enabled: true }, alarms));
      router.replace(`/group/${id}`);
    } catch (e) {
      setSaving(false);
      reportError(e, 'Could not create the group');
    }
  };

  return (
    <StackScreen
      title="Generate alarms"
      leftLabel="Cancel"
      actionLabel="Create"
      onAction={create}
      actionDisabled={saving || !!problem}
    >
      <KeyboardAvoidingView style={styles.flex}>
        <ScrollView contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
          <Section title="Group name">
            <TextField
              accessibilityLabel="Group name"
              value={name}
              onChangeText={setName}
              placeholder="Wake up"
              maxLength={40}
            />
          </Section>

          <Section title="Schedule">
            <Pressable
              accessibilityRole="button"
              accessibilityLabel={`First alarm at ${formatTime(options.hour, options.minute)}`}
              accessibilityHint="Opens the time picker"
              onPress={() =>
                pickTime(options.hour, options.minute, (hour, minute) => patch({ hour, minute }))
              }
              style={styles.start}
            >
              <Text style={[type.body, { color: theme.text }]}>First alarm</Text>
              <Text style={[type.title, { color: theme.primary }]}>
                {formatTime(options.hour, options.minute)}
              </Text>
            </Pressable>
            <Stepper
              label="Number of alarms"
              value={count}
              min={1}
              max={MAX_GROUP_ALARMS}
              onChange={setCount}
            />
            <Text style={[type.body, { color: theme.text }]}>Minutes between alarms</Text>
            <View style={styles.chips}>
              {INTERVALS.map((m) => (
                <Chip key={m} label={String(m)} selected={interval === m} onPress={() => setInterval(m)} />
              ))}
            </View>
            {problem ? (
              <Text accessibilityLiveRegion="polite" style={[type.footnote, { color: theme.error }]}>
                {problem}
              </Text>
            ) : (
              <Text style={[type.footnote, { color: theme.textSecondary }]}>
                {`Rings at ${preview
                  .slice(0, 6)
                  .map((a) => formatTime(a.hour, a.minute))
                  .join(', ')}${preview.length > 6 ? ', …' : ''}`}
              </Text>
            )}
          </Section>

          <AlarmOptions value={options} onChange={patch} />
        </ScrollView>
      </KeyboardAvoidingView>
    </StackScreen>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  content: { padding: space.lg, gap: space.xl, paddingBottom: 48 },
  start: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', minHeight: 52 },
  chips: { flexDirection: 'row', flexWrap: 'wrap', gap: space.sm },
});
