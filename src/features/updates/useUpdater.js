import { useCallback, useEffect, useRef, useState } from 'react';
import { Alert, AppState } from 'react-native';
import Constants from 'expo-constants';
import {
  canInstallUpdates,
  downloadUpdate,
  getDownloadProgress,
  installUpdate,
  openInstallSettings,
  takeUpdateError,
} from '../../../modules/nudge-native';
import { LATEST_RELEASE_URL, isNewer, parseChecksum, pickRelease } from './release';

export const CURRENT_VERSION = Constants.expoConfig?.version ?? '0.0.0';

/** fetch that gives up instead of hanging on a bad connection. */
async function fetchWithTimeout(url, ms = 15000) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), ms);
  try {
    return await fetch(url, {
      signal: controller.signal,
      headers: { Accept: 'application/vnd.github+json' },
    });
  } finally {
    clearTimeout(timer);
  }
}

const describe = (e) =>
  e?.name === 'AbortError' ? 'The connection timed out.' : e instanceof Error ? e.message : String(e);

/**
 * Update flow, only ever started by the user: check GitHub for a newer release, download it with a
 * checksum check, then hand it to Android's installer.
 *
 * status: 'idle' | 'checking' | 'uptodate' | 'none' | 'available' | 'downloading' | 'ready' | 'error'
 */
export function useUpdater() {
  const [status, setStatus] = useState('idle');
  const [release, setRelease] = useState(null);
  const [progress, setProgress] = useState([0, 0]);
  const [error, setError] = useState(null);
  const poll = useRef(null);

  // An install that Android rejected after we handed it over reports back here.
  useEffect(() => {
    const look = () => {
      try {
        const message = takeUpdateError();
        if (message) {
          setError(message);
          setStatus('error');
        }
      } catch {
        // Module unavailable (Expo Go); nothing to report.
      }
    };
    look();
    const sub = AppState.addEventListener('change', (s) => s === 'active' && look());
    return () => {
      sub.remove();
      clearInterval(poll.current);
    };
  }, []);

  const fail = (e) => {
    setError(describe(e));
    setStatus('error');
  };

  const check = useCallback(async () => {
    setStatus('checking');
    setError(null);
    try {
      const res = await fetchWithTimeout(LATEST_RELEASE_URL);
      if (res.status === 404) return setStatus('none');
      if (!res.ok) throw new Error(`GitHub answered with an error (${res.status}).`);
      const latest = await res.json();
      const picked = pickRelease(latest);
      if (!picked) throw new Error('The latest release has no installable file.');
      if (!isNewer(picked.version, CURRENT_VERSION)) return setStatus('uptodate');
      setRelease(picked);
      setStatus('available');
    } catch (e) {
      fail(e);
    }
  }, []);

  const install = useCallback(async () => {
    if (!canInstallUpdates()) {
      Alert.alert(
        'Allow installing updates',
        'Android needs your permission before Nudge can install an update. Turn on "Allow from this source", then come back and tap Install again.',
        [
          { text: 'Cancel', style: 'cancel' },
          { text: 'Open settings', onPress: openInstallSettings },
        ],
      );
      return;
    }
    try {
      await installUpdate();
    } catch (e) {
      fail(e);
    }
  }, []);

  const download = useCallback(async () => {
    if (!release) return;
    setStatus('downloading');
    setError(null);
    setProgress([0, release.sizeBytes]);
    poll.current = setInterval(() => setProgress(getDownloadProgress()), 400);
    try {
      const shaRes = await fetchWithTimeout(release.shaUrl);
      const sha = shaRes.ok ? parseChecksum(await shaRes.text()) : null;
      if (!sha) throw new Error('Could not read the checksum for this release.');
      await downloadUpdate(release.apkUrl, sha);
      setStatus('ready');
      await install();
    } catch (e) {
      fail(e);
    } finally {
      clearInterval(poll.current);
    }
  }, [release, install]);

  return { status, release, progress, error, check, download, install };
}
