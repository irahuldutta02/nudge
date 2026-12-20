import { useState } from 'react';
import { FlatList, LayoutAnimation, StyleSheet, Text, View } from 'react-native';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { router } from 'expo-router';
import { Card } from '../../components/m3/Card';
import { EmptyState, ErrorState, LoadingState } from '../../components/m3/ScreenStates';
import { TabScreen } from '../../components/m3/TabScreen';
import { AlarmRow } from '../../features/alarms/AlarmRow';
import { skipAlarm, toggleAlarm } from '../../features/alarms/actions';
import { formatCountdown, formatNext } from '../../features/alarms/model';
import { earliestNext, useAlarms } from '../../features/alarms/store';
import { GroupStack } from '../../features/groups/GroupStack';
import { buildEntries } from '../../features/groups/entries';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';

export default function AlarmsScreen() {
  const theme = useTheme();
  const { status, alarms, groups, error, refresh } = useAlarms();
  const [open, setOpen] = useState(() => new Set());
  const entries = buildEntries(alarms, groups);
  const toggleOpen = (id) => {
    LayoutAnimation.configureNext(LayoutAnimation.Presets.easeInEaseOut);
    setOpen((prev) => {
      const nextSet = new Set(prev);
      if (!nextSet.delete(id)) nextSet.add(id);
      return nextSet;
    });
  };
  const renderAlarm = (item) => (
    <AlarmRow
      key={item.id}
      alarm={item}
      onPress={() => router.push(`/alarm/${item.id}`)}
      onToggle={(v) => toggleAlarm(item.id, v)}
      onSkip={(skip) => skipAlarm(item.id, skip)}
    />
  );
  const next = earliestNext(alarms);

  let body;
  if (status === 'loading') {
    body = <LoadingState label="Loading alarms" />;
  } else if (status === 'error') {
    body = <ErrorState message={error} onRetry={refresh} />;
  } else if (entries.length === 0) {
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
        data={entries}
        keyExtractor={(e) => e.key}
        contentContainerStyle={styles.list}
        ListHeaderComponent={
          <Card
            borderRadius={32}
            style={{ backgroundColor: theme.primaryContainer, marginBottom: space.md }}
            contentStyle={styles.banner}
          >
            <View style={[styles.bannerIcon, { backgroundColor: `${theme.onPrimaryContainer}1F` }]}>
              <MaterialCommunityIcons name="alarm" size={28} color={theme.onPrimaryContainer} />
            </View>
            <View style={styles.flex}>
              <Text style={[type.caption, { color: theme.onPrimaryContainer, opacity: 0.8 }]}>
                NEXT ALARM
              </Text>
              <Text
                numberOfLines={1}
                adjustsFontSizeToFit
                minimumFontScale={0.8}
                style={[type.title, { color: theme.onPrimaryContainer }]}
              >
                {next == null ? 'No upcoming alarms' : formatNext(next)}
              </Text>
              <Text
                numberOfLines={1}
                style={[type.callout, { color: theme.onPrimaryContainer, opacity: 0.8 }]}
              >
                {next == null ? 'Turn an alarm on to see it here' : formatCountdown(next)}
              </Text>
            </View>
          </Card>
        }
        renderItem={({ item }) =>
          item.type === 'alarm' ? (
            renderAlarm(item.alarm)
          ) : (
            <GroupStack
              group={item.group}
              members={item.members}
              expanded={open.has(item.group.id)}
              onToggleExpanded={() => toggleOpen(item.group.id)}
            >
              {item.members.map(renderAlarm)}
            </GroupStack>
          )
        }
      />
    );
  }

  return (
    <TabScreen
      title="Alarms"
      fab={[
        { label: 'Add alarm', icon: 'plus', onPress: () => router.push('/alarm/new') },
        {
          label: 'Add group alarms',
          icon: 'layers-plus',
          small: true,
          onPress: () => router.push('/group/new'),
        },
      ]}
    >
      <View style={styles.flex}>{body}</View>
    </TabScreen>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  list: { paddingHorizontal: space.lg, paddingBottom: 192, gap: space.md },
  banner: {
    height: 112,
    paddingHorizontal: space.xl,
    flexDirection: 'row',
    alignItems: 'center',
    gap: space.lg,
  },
  bannerIcon: { width: 52, height: 52, borderRadius: 26, alignItems: 'center', justifyContent: 'center' },
});
