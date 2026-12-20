import { Alert } from 'react-native';
import {
  deleteGroup,
  dismissGroupToday,
  setGroupEnabled,
  undoGroupToday,
} from '../../../modules/nudge-native';
import { reportError } from '../alarms/actions';
import { mutate } from '../alarms/store';

export async function toggleGroup(id, enabled) {
  try {
    await mutate(() => setGroupEnabled(id, enabled));
  } catch (e) {
    reportError(e);
  }
}

/** Skips every remaining ring of the group for today. */
export async function skipGroupToday(group) {
  try {
    await mutate(() => dismissGroupToday(group.id));
  } catch (e) {
    reportError(e);
  }
}

/** Brings back the rings that skipGroupToday skipped. */
export async function undoGroupSkip(group) {
  try {
    await mutate(() => undoGroupToday(group.id));
  } catch (e) {
    reportError(e);
  }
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
