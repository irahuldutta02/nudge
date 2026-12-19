import { DateTimePickerAndroid } from '@react-native-community/datetimepicker';
import { formatTime, dateKey, parseDateKey } from './model';

/** True when the device locale shows times without AM/PM. */
const is24Hour = () => !/am|pm/i.test(formatTime(13, 0));

/**
 * Opens the system (Material) time picker dialog.
 * @param {number} hour
 * @param {number} minute
 * @param {(hour: number, minute: number) => void} onPick
 */
export function pickTime(hour, minute, onPick) {
  DateTimePickerAndroid.open({
    mode: 'time',
    // Material 3 dialog: follows the system light/dark theme and Material You colors.
    design: 'material',
    is24Hour: is24Hour(),
    value: new Date(2000, 0, 1, hour, minute),
    onChange: (event, date) => {
      if (event.type === 'set' && date) onPick(date.getHours(), date.getMinutes());
    },
  });
}

/**
 * Opens the system (Material) date picker dialog.
 * @param {string} key Current yyyy-MM-dd
 * @param {(key: string) => void} onPick
 * @param {{ min?: Date }} [opts]
 */
export function pickDate(key, onPick, { min } = {}) {
  DateTimePickerAndroid.open({
    mode: 'date',
    design: 'material',
    value: parseDateKey(key),
    minimumDate: min,
    onChange: (event, date) => {
      if (event.type === 'set' && date) onPick(dateKey(date));
    },
  });
}
