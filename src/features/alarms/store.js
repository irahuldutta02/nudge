import { useEffect, useSyncExternalStore } from 'react';
import { AppState } from 'react-native';
import { listAll } from '../../../modules/nudge-native';

/**
 * Tiny external store for alarms and groups. The database lives in Kotlin (so receivers can use it
 * with the app closed); this mirrors it for the UI and reloads after every change and whenever the
 * app returns to the foreground (alarms may have rung, snoozed or switched themselves off meanwhile).
 *
 * @typedef {{ status: 'loading'|'ready'|'error', alarms: import('../../../modules/nudge-native').Alarm[],
 *   groups: import('../../../modules/nudge-native').AlarmGroup[], error: string|null }} StoreState
 */

/** @type {StoreState} */
let state = { status: 'loading', alarms: [], groups: [], error: null };
const listeners = new Set();
let started = false;

function setState(patch) {
  state = { ...state, ...patch };
  listeners.forEach((l) => l());
}

export async function refresh() {
  try {
    const { alarms, groups } = await listAll();
    setState({ status: 'ready', alarms, groups, error: null });
  } catch (e) {
    setState({ status: 'error', error: e instanceof Error ? e.message : String(e) });
  }
}

/** Runs a native mutation, then reloads. Errors propagate so screens can show them. */
export async function mutate(action) {
  try {
    return await action();
  } finally {
    await refresh();
  }
}

function subscribe(listener) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

function start() {
  if (started) return;
  started = true;
  refresh();
  AppState.addEventListener('change', (s) => {
    if (s === 'active') refresh();
  });
}

/** @returns {StoreState & { refresh: () => Promise<void> }} */
export function useAlarms() {
  const snapshot = useSyncExternalStore(subscribe, () => state);
  useEffect(start, []);
  return { ...snapshot, refresh };
}

/** Earliest upcoming ring among the given alarms, or null. */
export function earliestNext(alarms) {
  let best = null;
  for (const a of alarms) {
    if (a.enabled && a.next != null && (best == null || a.next < best)) best = a.next;
  }
  return best;
}
