import { useState } from 'react';
import { Alert, KeyboardAvoidingView, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { Button } from '../../components/m3/Button';
import { Card } from '../../components/m3/Card';
import { ErrorState, LoadingState } from '../../components/m3/ScreenStates';
import { Chip } from '../../components/ui/Chip';
import { Section } from '../../components/ui/Section';
import { TextField } from '../../components/ui/TextField';
import { StackScreen } from '../../components/ui/StackScreen';
import { getIntSetting, saveAlarm } from '../../../modules/nudge-native';
import { AlarmOptions } from '../../features/alarms/AlarmOptions';
import { confirmDeleteAlarm, previewAlarm, reportError } from '../../features/alarms/actions';
import { formatNext, formatTime, newAlarmDefaults, repeatModeOf } from '../../features/alarms/model';
import { nextTrigger } from '../../features/alarms/nextTrigger';
import { pickTime } from '../../features/alarms/pickTime';
import { mutate, useAlarms } from '../../features/alarms/store';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';

export default function AlarmEditorRoute() {
  const { id, groupId } = useLocalSearchParams();
  const { status, alarms, groups, error, refresh } = useAlarms();
  const isNew = id === 'new';

  let content;
  if (status === 'loading') content = <LoadingState />;
  else if (status === 'error') content = <ErrorState message={error} onRetry={refresh} />;
  else {
    const existing = isNew ? null : alarms.find((a) => String(a.id) === String(id));
    if (!isNew && !existing) {
      content = <ErrorState title="Alarm not found" message="It may have been deleted." />;
    } else {
      const initial = existing ?? {
        ...newAlarmDefaults(getIntSetting('default_snooze', 10)),
        groupId: groupId != null ? Number(groupId) : null,
      };
      return <Editor key={String(id)} initial={initial} isNew={isNew} groups={groups} />;
    }
  }
  return (
    <StackScreen title={isNew ? 'New alarm' : 'Edit alarm'} leftLabel="Cancel">
      {content}
    </StackScreen>
  );
}

function Editor({ initial, isNew, groups }) {
  const theme = useTheme();
  const [draft, setDraft] = useState({
    ...initial,
    repeatMode: repeatModeOf(initial),
  });
  const [saving, setSaving] = useState(false);
  // Captured once: the preview only needs to be right for the moment the editor opened.
  const [now] = useState(() => Date.now());
  const patch = (p) => setDraft((d) => ({ ...d, ...p }));

  const datesMissing = draft.repeatMode === 'dates' && (draft.dates?.length ?? 0) === 0;
  const next = datesMissing ? null : nextTrigger({ ...draft, enabled: true }, now);

  const save = async () => {
    if (datesMissing) {
      Alert.alert('Pick a date', 'Select at least one date, or pick another repeat option.');
      return;
    }
    if (next == null) {
      Alert.alert('This alarm would never ring', 'Its dates or end date are all in the past.');
      return;
    }
    setSaving(true);
    try {
      const { repeatMode, next: _next, ...alarm } = draft;
      await mutate(() => saveAlarm({ ...alarm, enabled: true }));
      router.back();
    } catch (e) {
      setSaving(false);
      reportError(e, 'Could not save the alarm');
    }
  };

  return (
    <StackScreen
      title={isNew ? 'New alarm' : 'Edit alarm'}
      leftLabel="Cancel"
      actionLabel="Save"
      onAction={save}
      actionDisabled={saving}
    >
      <KeyboardAvoidingView style={styles.flex}>
        <ScrollView contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
          <Card style={{ backgroundColor: theme.primaryContainer }}>
            <Pressable
              accessibilityRole="button"
              accessibilityLabel={`Alarm time ${formatTime(draft.hour, draft.minute)}`}
              accessibilityHint="Opens the time picker"
              onPress={() => pickTime(draft.hour, draft.minute, (hour, minute) => patch({ hour, minute }))}
              style={styles.time}
            >
              <Text style={[type.display, styles.timeText, { color: theme.onPrimaryContainer }]}>
                {formatTime(draft.hour, draft.minute)}
              </Text>
              <Text style={[type.callout, { color: theme.onPrimaryContainer }]}>
                {next != null ? `Next ring: ${formatNext(next)}` : 'Tap to set the time'}
              </Text>
            </Pressable>
          </Card>

          <TextField
            accessibilityLabel="Alarm label"
            value={draft.label}
            onChangeText={(label) => patch({ label })}
            placeholder="Alarm"
            maxLength={60}
          />

          <AlarmOptions value={draft} onChange={patch} />

          {groups.length > 0 ? (
            <Section title="Group">
              <View style={styles.chips}>
                <Chip
                  label="None"
                  selected={draft.groupId == null}
                  onPress={() => patch({ groupId: null })}
                />
                {groups.map((g) => (
                  <Chip
                    key={g.id}
                    label={g.name}
                    selected={draft.groupId === g.id}
                    onPress={() => patch({ groupId: g.id })}
                  />
                ))}
              </View>
            </Section>
          ) : null}

          <Button
            label="Preview alarm"
            variant="tonal"
            hint="Rings now with this alarm's sound, vibration and ring style. Nothing is saved."
            onPress={() => previewAlarm(draft)}
          />

          {!isNew ? (
            <Button
              label="Delete alarm"
              variant="danger"
              onPress={async () => {
                if (await confirmDeleteAlarm(initial)) router.back();
              }}
            />
          ) : null}
        </ScrollView>
      </KeyboardAvoidingView>
    </StackScreen>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  content: { padding: space.lg, gap: space.xl, paddingBottom: 48 },
  time: { alignItems: 'center', paddingVertical: space.xl, minHeight: 120, justifyContent: 'center', gap: 4 },
  timeText: { fontSize: 64, lineHeight: 72 },
  chips: { flexDirection: 'row', flexWrap: 'wrap', gap: space.sm },
});
