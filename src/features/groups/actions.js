import { Alert } from 'react-native';
import { deleteGroup, dismissGroupToday, setGroupEnabled } from '../../../modules/nudge-native';
import { reportError } from '../alarms/actions';
import { mutate } from '../alarms/store';

export async function toggleGroup(id, enabled) {
  try {
    await mutate(() => setGroupEnabled(id, enabled));
  } catch (e) {
    reportError(e);
  }
}

/** Confirms, then skips every remaining ring of the group for today. */
export function confirmDismissToday(group) {
  Alert.alert(
    `Dismiss the rest of today for ${group.name}?`,
    'Alarms in this group that have not rung yet today are skipped. They ring as usual from tomorrow.',
    [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Dismiss',
        onPress: async () => {
          try {
            const count = await mutate(() => dismissGroupToday(group.id));
            Alert.alert(
              count === 0 ? 'Nothing left today' : 'Done',
              count === 0
                ? 'No alarms in this group were still due today.'
                : `${count} ${count === 1 ? 'alarm' : 'alarms'} skipped for today.`,
            );
          } catch (e) {
            reportError(e);
          }
        },
      },
    ],
  );
}

/** Asks whether to keep or delete the group's alarms. Resolves true when the group was removed. */
export function confirmDeleteGroup(group, alarmCount) {
  return new Promise((resolve) => {
    const run = async (deleteAlarms) => {
      try {
        await mutate(() => deleteGroup(group.id, deleteAlarms));
        resolve(true);
      } catch (e) {
        reportError(e);
        resolve(false);
      }
    };
    Alert.alert(
      `Delete ${group.name}?`,
      `The group has ${alarmCount} ${alarmCount === 1 ? 'alarm' : 'alarms'}.`,
      [
        { text: 'Cancel', style: 'cancel', onPress: () => resolve(false) },
        { text: 'Keep alarms', onPress: () => run(false) },
        { text: 'Delete alarms too', style: 'destructive', onPress: () => run(true) },
      ],
    );
  });
}
