import { Alert } from 'react-native';
import { exportBackupFile, importBackup, pickBackupFile } from '../../../modules/nudge-native';
import { reportError } from '../alarms/actions';
import { mutate } from '../alarms/store';
import { backupFileName, parseBackup } from './backup';

/** Lets the user pick where to save a JSON backup (system file picker, no account). */
export async function runExport() {
  try {
    const saved = await exportBackupFile(backupFileName());
    if (saved)
      Alert.alert(
        'Backup saved',
        'Keep the file somewhere safe. You can import it on any phone running Nudge.',
      );
  } catch (e) {
    reportError(e, 'Could not save the backup');
  }
}

/** Pick a file, validate it, then ask whether to replace or merge before touching any data. */
export async function runImport() {
  let text;
  try {
    text = await pickBackupFile();
  } catch (e) {
    reportError(e, 'Could not open the file');
    return;
  }
  if (text == null) return;

  const parsed = parseBackup(text);
  if (!parsed.ok) {
    const shown = parsed.problems.slice(0, 5).join('\n');
    const more = parsed.problems.length > 5 ? `\n…and ${parsed.problems.length - 5} more.` : '';
    Alert.alert('Cannot import this file', `${shown}${more}\n\nNothing was changed.`);
    return;
  }

  const summary = `${parsed.alarms} ${parsed.alarms === 1 ? 'alarm' : 'alarms'} and ${parsed.groups} ${parsed.groups === 1 ? 'group' : 'groups'}`;
  const run = async (mode) => {
    try {
      const r = await mutate(() => importBackup(text, mode));
      const skipped = r.skipped ? ` ${r.skipped} already existed and were skipped.` : '';
      Alert.alert('Import finished', `Added ${r.alarms} ${r.alarms === 1 ? 'alarm' : 'alarms'}.${skipped}`);
    } catch (e) {
      reportError(e, 'Import failed');
    }
  };

  Alert.alert(
    'Import backup',
    `This file has ${summary}. Replace deletes all your current alarms and groups first. Merge keeps them and adds the new ones.`,
    [
      { text: 'Cancel', style: 'cancel' },
      { text: 'Merge', onPress: () => run('merge') },
      {
        text: 'Replace',
        style: 'destructive',
        onPress: () =>
          Alert.alert(
            'Replace everything?',
            'All current alarms and groups will be deleted. This cannot be undone.',
            [
              { text: 'Cancel', style: 'cancel' },
              { text: 'Replace', style: 'destructive', onPress: () => run('replace') },
            ],
          ),
      },
    ],
  );
}
