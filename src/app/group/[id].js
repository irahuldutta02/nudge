import { useState } from 'react';
import { FlatList, StyleSheet, Text, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { Button } from '../../components/m3/Button';
import { ErrorState, LoadingState } from '../../components/m3/ScreenStates';
import { Section } from '../../components/ui/Section';
import { TextField } from '../../components/ui/TextField';
import { SwitchRow } from '../../components/ui/Row';
import { StackScreen } from '../../components/ui/StackScreen';
import { saveGroup } from '../../../modules/nudge-native';
import { AlarmRow } from '../../features/alarms/AlarmRow';
import { reportError, skipAlarm, toggleAlarm } from '../../features/alarms/actions';
import { mutate, useAlarms } from '../../features/alarms/store';
import { confirmDeleteGroup, confirmDismissToday, toggleGroup } from '../../features/groups/actions';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';

export default function GroupDetailRoute() {
  const { id } = useLocalSearchParams();
  const { status, alarms, groups, error, refresh } = useAlarms();
  if (status === 'loading') {
    return (
      <StackScreen title="Group">
        <LoadingState />
      </StackScreen>
    );
  }
  if (status === 'error') {
    return (
      <StackScreen title="Group">
        <ErrorState message={error} onRetry={refresh} />
      </StackScreen>
    );
  }
  const group = groups.find((g) => String(g.id) === String(id));
  if (!group) {
    return (
      <StackScreen title="Group">
        <ErrorState title="Group not found" message="It may have been deleted." />
      </StackScreen>
    );
  }
  return <GroupDetail key={group.id} group={group} members={alarms.filter((a) => a.groupId === group.id)} />;
}

function GroupDetail({ group, members }) {
  const theme = useTheme();
  const [name, setName] = useState(group.name);
  const on = members.length ? members.some((a) => a.enabled) : group.enabled;

  const rename = async () => {
    const trimmed = name.trim();
    if (!trimmed) {
      setName(group.name);
      return;
    }
    if (trimmed === group.name) return;
    try {
      await mutate(() => saveGroup({ ...group, name: trimmed }));
    } catch (e) {
      reportError(e);
    }
  };

  return (
    <StackScreen title="Group">
      <FlatList
        data={members}
        keyExtractor={(a) => String(a.id)}
        contentContainerStyle={styles.content}
        keyboardShouldPersistTaps="handled"
        ListHeaderComponent={
          <View style={styles.header}>
            <Section title="Name">
              <TextField
                accessibilityLabel="Group name"
                value={name}
                onChangeText={setName}
                onEndEditing={rename}
                maxLength={40}
              />
              <SwitchRow
                label="Group on"
                subtitle="Turns every alarm in the group on or off"
                value={on}
                onValueChange={(v) => toggleGroup(group.id, v)}
              />
            </Section>
            <Button
              label="Dismiss the rest of today"
              variant="tonal"
              hint="Skips every alarm in this group that has not rung yet today"
              onPress={() => confirmDismissToday(group)}
            />
            <Button
              label="Add alarm to group"
              onPress={() => router.push(`/alarm/new?groupId=${group.id}`)}
            />
            <Text style={[type.footnote, { color: theme.textSecondary }]}>
              {members.length === 0
                ? 'No alarms in this group yet.'
                : `${members.length} ${members.length === 1 ? 'alarm' : 'alarms'}`}
            </Text>
          </View>
        }
        renderItem={({ item }) => (
          <AlarmRow
            alarm={item}
            onPress={() => router.push(`/alarm/${item.id}`)}
            onToggle={(v) => toggleAlarm(item.id, v)}
            onSkip={(skip) => skipAlarm(item.id, skip)}
          />
        )}
        ListFooterComponent={
          <View style={styles.footer}>
            <Button
              label="Delete group"
              variant="danger"
              onPress={async () => {
                if (await confirmDeleteGroup(group, members.length)) router.back();
              }}
            />
          </View>
        }
      />
    </StackScreen>
  );
}

const styles = StyleSheet.create({
  content: { padding: space.lg, gap: space.md, paddingBottom: 48 },
  header: { gap: space.lg, marginBottom: space.sm },
  footer: { marginTop: space.lg },
});
