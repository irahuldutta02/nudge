import { useCallback, useEffect, useState } from 'react';
import { AppState, PermissionsAndroid } from 'react-native';
import { getPermissionStatus, openPermissionSettings } from '../../../modules/nudge-native';

function readStatus() {
  try {
    return { status: getPermissionStatus(), error: null };
  } catch (e) {
    return { status: null, error: e instanceof Error ? e.message : String(e) };
  }
}

/**
 * Live permission status. Re-checks on mount and every time the app returns to the
 * foreground, so revoking something in system settings is noticed immediately.
 */
export function usePermissions() {
  const [state, setState] = useState(readStatus);

  const refresh = useCallback(() => setState(readStatus()), []);

  useEffect(() => {
    const sub = AppState.addEventListener('change', (next) => {
      if (next === 'active') refresh();
    });
    return () => sub.remove();
  }, [refresh]);

  /** Asks for, or sends the user to the page that grants, one permission. */
  const grant = useCallback(
    async (key) => {
      if (key === 'notifications') {
        const result = await PermissionsAndroid.request(PermissionsAndroid.PERMISSIONS.POST_NOTIFICATIONS);
        // Once denied twice Android stops showing the dialog, so go to the settings page.
        if (result !== PermissionsAndroid.RESULTS.GRANTED) openPermissionSettings(key);
      } else {
        openPermissionSettings(key);
      }
      refresh();
    },
    [refresh],
  );

  return { status: state.status, error: state.error, refresh, grant };
}
