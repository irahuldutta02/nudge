import { Alert, FlatList, Pressable, StyleSheet, Text, View } from 'react-native';
import { router } from 'expo-router';
import { Card } from '../../components/m3/Card';
import { EmptyState, ErrorState, LoadingState } from '../../components/m3/ScreenStates';
import { TabScreen } from '../../components/m3/TabScreen';
import { Toggle } from '../../components/ui/Toggle';
import { formatNext } from '../../features/alarms/model';
import { earliestNext, useAlarms } from '../../features/alarms/store';
import { toggleGroup } from '../../features/groups/actions';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';

function newGroup() {
  Alert.alert('New group', 'How do you want to create it?', [
    { text: 'Generate alarms', onPress: () => router.push('/group/new') },
    { text: 'Group existing alarms', onPress: () => router.push('/group/pick') },
    { text: 'Cancel', style: 'cancel' },
  ]);
}

export default function GroupsScreen() {
  const theme = useTheme();
  const { status, alarms, groups, error, refresh } = useAlarms();

  let body;
  if (status === 'loading') {
    body = <LoadingState label="Loading groups" />;
  } else if (status === 'error') {
    body = <ErrorState message={error} onRetry={refresh} />;
  } else if (groups.length === 0) {
    body = (
      <EmptyState
        title="No groups yet"
        icon="layers-outline"
        message="Make a group to ring several alarms in a row, like a wake-up sequence every 10 minutes, and control them together."
      />
    );
  } else {
    body = (
      <FlatList
        data={groups}
        keyExtractor={(g) => String(g.id)}
        contentContainerStyle={styles.list}
        renderItem={({ item }) => {
          const members = alarms.filter((a) => a.groupId === item.id);
          const on = members.length ? members.some((a) => a.enabled) : item.enabled;
          const next = earliestNext(members);
          const summary = `${members.length} ${members.length === 1 ? 'alarm' : 'alarms'}`;
          const nextText = !on ? 'Off' : next == null ? 'No upcoming rings' : `Next: ${formatNext(next)}`;
          return (
            <Card>
              <Pressable
                accessibilityRole="button"
                accessibilityLabel={`${item.name}, ${summary}, ${nextText}`}
                accessibilityHint="Opens the group"
                onPress={() => router.push(`/group/${item.id}`)}
                android_ripple={{ color: `${theme.text}1F` }}
                style={styles.card}
              >
                <View style={styles.flex}>
                  <Text style={[type.title, { color: theme.text }]}>{item.name}</Text>
                  <Text
                    style={[type.callout, { color: theme.textSecondary }]}
                  >{`${summary}  ·  ${nextText}`}</Text>
                </View>
                <Toggle
                  label={`${item.name} on or off`}
                  value={on}
                  onValueChange={(v) => toggleGroup(item.id, v)}
                />
              </Pressable>
            </Card>
          );
        }}
      />
    );
  }

  return (
    <TabScreen title="Groups" fab={{ label: 'New group', icon: 'plus', onPress: newGroup }}>
      <View style={styles.flex}>{body}</View>
    </TabScreen>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  list: { paddingHorizontal: space.lg, paddingBottom: 96, gap: space.sm },
  card: { flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.xl },
});
