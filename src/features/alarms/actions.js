import { Alert } from 'react-native';
import {
  deleteAlarm,
  previewAlarm as nativePreview,
  setAlarmEnabled,
  skipNext,
} from '../../../modules/nudge-native';
import { mutate } from './store';

/** Rings the alarm now so its sound, vibration and ring style can be tried. */
export async function previewAlarm(alarm) {
  try {
    await nativePreview(alarm);
  } catch (e) {
    reportError(e, 'Could not preview the alarm');
  }
}

/** Shows a native error dialog for a failed action. */
export function reportError(e, title = 'Something went wrong') {
  Alert.alert(title, e instanceof Error ? e.message : String(e));
}

export async function toggleAlarm(id, enabled) {
  try {
    await mutate(() => setAlarmEnabled(id, enabled));
  } catch (e) {
    reportError(e);
  }
}

export async function skipAlarm(id, skip) {
  try {
    await mutate(() => skipNext(id, skip));
  } catch (e) {
    reportError(e);
  }
}

/** Asks first, then deletes. Resolves true when the alarm was deleted. */
export function confirmDeleteAlarm(alarm) {
  return new Promise((resolve) => {
    Alert.alert(`Delete ${alarm.label || 'this alarm'}?`, 'This cannot be undone.', [
      { text: 'Cancel', style: 'cancel', onPress: () => resolve(false) },
      {
        text: 'Delete',
        style: 'destructive',
        onPress: async () => {
          try {
            await mutate(() => deleteAlarm(alarm.id));
            resolve(true);
          } catch (e) {
            reportError(e);
            resolve(false);
          }
        },
      },
    ]);
  });
}
