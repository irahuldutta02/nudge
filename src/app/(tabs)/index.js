import { FlatList, StyleSheet, Text, View } from 'react-native';
import { router } from 'expo-router';
import { Card } from '../../components/m3/Card';
import { EmptyState, ErrorState, LoadingState } from '../../components/m3/ScreenStates';
import { TabScreen } from '../../components/m3/TabScreen';
import { AlarmRow } from '../../features/alarms/AlarmRow';
import { skipAlarm, toggleAlarm } from '../../features/alarms/actions';
import { formatCountdown, formatNext } from '../../features/alarms/model';
import { earliestNext, useAlarms } from '../../features/alarms/store';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';

export default function AlarmsScreen() {
  const theme = useTheme();
  const { status, alarms, groups, error, refresh } = useAlarms();
  const groupName = (id) => groups.find((g) => g.id === id)?.name;
  const next = earliestNext(alarms);

  let body;
  if (status === 'loading') {
    body = <LoadingState label="Loading alarms" />;
  } else if (status === 'error') {
    body = <ErrorState message={error} onRetry={refresh} />;
  } else if (alarms.length === 0) {
    body = (
      <EmptyState
        icon="alarm-plus"
        title="No alarms yet"
        message="Add your first alarm. It will ring even when the app is closed or the phone restarts."
      />
    );
  } else {
    body = (
      <FlatList
        data={alarms}
        keyExtractor={(a) => String(a.id)}
        contentContainerStyle={styles.list}
        ListHeaderComponent={
          <Card
            borderRadius={28}
            style={{ backgroundColor: theme.primaryContainer }}
            contentStyle={styles.banner}
          >
            <Text style={[type.caption, { color: theme.onPrimaryContainer }]}>Next alarm</Text>
            <Text style={[type.title, { color: theme.onPrimaryContainer }]}>
              {next == null ? 'No upcoming alarms' : `${formatNext(next)}  ·  ${formatCountdown(next)}`}
            </Text>
          </Card>
        }
        renderItem={({ item }) => (
          <AlarmRow
            alarm={item}
            groupName={item.groupId != null ? groupName(item.groupId) : undefined}
            onPress={() => router.push(`/alarm/${item.id}`)}
            onToggle={(v) => toggleAlarm(item.id, v)}
            onSkip={(skip) => skipAlarm(item.id, skip)}
          />
        )}
      />
    );
  }

  return (
    <TabScreen
      title="Alarms"
      fab={{ label: 'Add alarm', icon: 'plus', onPress: () => router.push('/alarm/new') }}
    >
      <View style={styles.flex}>{body}</View>
    </TabScreen>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  list: { paddingHorizontal: space.lg, paddingBottom: 96, gap: space.sm },
  banner: { padding: space.xl, gap: 4 },
});
