import { useState } from 'react';
import { Alert, FlatList, Pressable, StyleSheet, Text, View } from 'react-native';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { router } from 'expo-router';
import { Card } from '../../components/m3/Card';
import { EmptyState, ErrorState, LoadingState } from '../../components/m3/ScreenStates';
import { TextField } from '../../components/ui/TextField';
import { StackScreen } from '../../components/ui/StackScreen';
import { assignToGroup, saveGroup } from '../../../modules/nudge-native';
import { reportError } from '../../features/alarms/actions';
import { formatTime, repeatSummary } from '../../features/alarms/model';
import { mutate, useAlarms } from '../../features/alarms/store';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';

export default function GroupExistingScreen() {
  const theme = useTheme();
  const { status, alarms, groups, error, refresh } = useAlarms();
  const [name, setName] = useState('');
  const [selected, setSelected] = useState([]);
  const [saving, setSaving] = useState(false);

  const toggle = (id) => setSelected((s) => (s.includes(id) ? s.filter((x) => x !== id) : [...s, id]));

  const create = async () => {
    const trimmed = name.trim();
    if (!trimmed) {
      Alert.alert('Name the group', 'Give the group a name, like “Gym days”.');
      return;
    }
    setSaving(true);
    try {
      const id = await mutate(async () => {
        const gid = await saveGroup({ name: trimmed, enabled: true });
        await assignToGroup(selected, gid);
        return gid;
      });
      router.replace(`/group/${id}`);
    } catch (e) {
      setSaving(false);
      reportError(e, 'Could not create the group');
    }
  };

  let body;
  if (status === 'loading') body = <LoadingState />;
  else if (status === 'error') body = <ErrorState message={error} onRetry={refresh} />;
  else if (alarms.length === 0) {
    body = (
      <EmptyState
        title="No alarms to group"
        message="Create some alarms first, then group them here."
        actionLabel="Add alarm"
        onAction={() => router.replace('/alarm/new')}
      />
    );
  } else {
    body = (
      <FlatList
        data={alarms}
        keyExtractor={(a) => String(a.id)}
        contentContainerStyle={styles.content}
        keyboardShouldPersistTaps="handled"
        ListHeaderComponent={
          <Card contentStyle={styles.nameCard}>
            <TextField
              accessibilityLabel="Group name"
              value={name}
              onChangeText={setName}
              placeholder="Group name"
              maxLength={40}
            />
            <Text style={[type.footnote, { color: theme.textSecondary }]}>
              Choose the alarms to put in this group. An alarm can be in one group at a time.
            </Text>
          </Card>
        }
        renderItem={({ item }) => {
          const on = selected.includes(item.id);
          const current = groups.find((g) => g.id === item.groupId)?.name;
          const title = item.label || 'Alarm';
          return (
            <Card borderRadius={16}>
              <Pressable
                accessibilityRole="checkbox"
                accessibilityState={{ checked: on }}
                accessibilityLabel={`${formatTime(item.hour, item.minute)}, ${title}`}
                onPress={() => toggle(item.id)}
                style={styles.pick}
              >
                <MaterialCommunityIcons
                  name={on ? 'checkbox-marked' : 'checkbox-blank-outline'}
                  size={24}
                  color={on ? theme.primary : theme.outline}
                />
                <View style={styles.flex}>
                  <Text style={[type.headline, { color: theme.text }]}>
                    {formatTime(item.hour, item.minute)}
                  </Text>
                  <Text numberOfLines={1} style={[type.callout, { color: theme.textSecondary }]}>
                    {`${title}  ·  ${repeatSummary(item)}${current ? `  ·  now in ${current}` : ''}`}
                  </Text>
                </View>
              </Pressable>
            </Card>
          );
        }}
      />
    );
  }

  return (
    <StackScreen
      title="Group alarms"
      leftLabel="Cancel"
      actionLabel="Create"
      onAction={create}
      actionDisabled={saving || selected.length === 0}
    >
      {body}
    </StackScreen>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  content: { padding: space.lg, gap: space.md, paddingBottom: 48 },
  nameCard: { padding: space.lg, gap: space.sm },
  pick: { flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.lg, minHeight: 64 },
});
