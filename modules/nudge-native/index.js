import { requireOptionalNativeModule } from 'expo-modules-core';

/** The native module is Android-only and absent in Expo Go. */
const native = requireOptionalNativeModule('NudgeNative');

export const isNativeAvailable = native != null;

function required() {
  if (!native) {
    throw new Error('NudgeNative is not available. Run a development build, not Expo Go.');
  }
  return native;
}

// ---- Permissions -------------------------------------------------------------------------------

/** @returns {{ notifications: boolean, exactAlarms: boolean, fullScreenIntent: boolean, batteryOptimization: boolean }} */
export function getPermissionStatus() {
  return required().getPermissionStatus();
}

/** @param {string} key */
export function openPermissionSettings(key) {
  required().openPermissionSettings(key);
}

// ---- Theme / device / settings ------------------------------------------------------------------

/** Material You tonal shades of the current wallpaper, e.g. { accent1_600: '#3A5BA9', ... }. */
export function getSystemPalette() {
  return required().getSystemPalette();
}

/** @returns {{ manufacturer: string, model: string }} */
export function getDeviceInfo() {
  return required().getDeviceInfo();
}

/** @param {string} key */
export function getFlag(key) {
  return required().getFlag(key);
}

/** @param {string} key @param {boolean} value */
export function setFlag(key, value) {
  required().setFlag(key, value);
}

/** @param {string} key @param {number} fallback */
export function getIntSetting(key, fallback) {
  return required().getIntSetting(key, fallback);
}

/** @param {string} key @param {number} value */
export function setIntSetting(key, value) {
  required().setIntSetting(key, value);
}

// ---- Alarms and groups ---------------------------------------------------------------------------

/**
 * @typedef {Object} Alarm
 * @property {number} id
 * @property {number|null} groupId
 * @property {string} label
 * @property {number} hour
 * @property {number} minute
 * @property {number} days Bitmask, Monday = 1 ... Sunday = 64. 0 with no dates means one-time.
 * @property {string[]} dates Explicit yyyy-MM-dd dates; override `days` when not empty.
 * @property {''|'daily'|'monthly'|'yearly'} freq '' = weekly `days` (or one-time when no days)
 * @property {number} interval Repeat every N days/weeks/months/years (1 to 99)
 * @property {string} anchor yyyy-MM-dd the repeat starts on; fixes the day of month/year and every-N phase
 * @property {string} endDate yyyy-MM-dd of the last ring, '' = never ends
 * @property {boolean} enabled
 * @property {0|1|2} ringStyle 0 full screen, 1 notification, 2 silent
 * @property {string|null} soundUri null = default alarm sound
 * @property {boolean} vibrate
 * @property {number} snoozeMinutes 0 = snooze off
 * @property {string|null} skipDate yyyy-MM-dd of a skipped occurrence
 * @property {number} snoozedUntil
 * @property {number} createdAt
 * @property {number|null} [next] Next ring (epoch ms), computed natively on list.
 */

/**
 * @typedef {Object} AlarmGroup
 * @property {number} id
 * @property {string} name
 * @property {boolean} enabled
 * @property {number} createdAt
 */

/** @returns {Promise<{ alarms: Alarm[], groups: AlarmGroup[] }>} */
export async function listAll() {
  return JSON.parse(await required().listAll());
}

/** @param {Partial<Alarm>} alarm @returns {Promise<number>} the alarm id */
export function saveAlarm(alarm) {
  return required().saveAlarm(JSON.stringify(alarm));
}

/** @param {number} id */
export function deleteAlarm(id) {
  return required().deleteAlarm(id);
}

/** @param {number} id @param {boolean} enabled */
export function setAlarmEnabled(id, enabled) {
  return required().setAlarmEnabled(id, enabled);
}

/** @param {number} id @param {boolean} skip */
export function skipNext(id, skip) {
  return required().skipNext(id, skip);
}

/** @param {Partial<AlarmGroup>} group @returns {Promise<number>} */
export function saveGroup(group) {
  return required().saveGroup(JSON.stringify(group));
}

/** @param {Partial<AlarmGroup>} group @param {Partial<Alarm>[]} alarms @returns {Promise<number>} the group id */
export function createGroupWithAlarms(group, alarms) {
  return required().createGroupWithAlarms(JSON.stringify(group), JSON.stringify(alarms));
}

/** @param {number} id @param {boolean} deleteAlarms */
export function deleteGroup(id, deleteAlarms) {
  return required().deleteGroup(id, deleteAlarms);
}

/** @param {number} id @param {boolean} enabled */
export function setGroupEnabled(id, enabled) {
  return required().setGroupEnabled(id, enabled);
}

/** @param {number[]} alarmIds @param {number|null} groupId null removes the alarms from their group */
export function assignToGroup(alarmIds, groupId) {
  return required().assignToGroup(JSON.stringify(alarmIds), groupId ?? -1);
}

/** @param {number} id @returns {Promise<number>} how many alarms were skipped for today */
export function dismissGroupToday(id) {
  return required().dismissGroupToday(id);
}

/** @param {number} id @returns {Promise<number>} how many alarms were restored */
export function undoGroupToday(id) {
  return required().undoGroupToday(id);
}

export function rescheduleAll() {
  return required().rescheduleAll();
}

/**
 * Rings an alarm (saved or an unsaved draft) right now with its own sound, vibration and ring style.
 * Nothing is saved or scheduled, and snooze is off.
 * @param {Partial<Alarm>} alarm
 */
export function previewAlarm(alarm) {
  const { next: _next, repeatMode: _mode, ...rest } = /** @type {any} */ (alarm);
  return required().previewAlarm(JSON.stringify(rest));
}

/** @param {number} seconds */
export function scheduleTestAlarm(seconds) {
  return required().scheduleTestAlarm(seconds);
}

// ---- Sound ---------------------------------------------------------------------------------------

/**
 * Opens the system alarm-sound picker.
 * @param {string|null} current
 * @returns {Promise<{ cancelled: boolean, uri: string|null }>} uri null means the default sound
 */
export async function pickSound(current) {
  const result = await required().pickSound(current ?? null);
  if (result === 'cancelled' || result == null) return { cancelled: true, uri: null };
  return { cancelled: false, uri: result === '' ? null : result };
}

/** @param {string|null} uri @returns {string|null} */
export function getSoundTitle(uri) {
  return required().getSoundTitle(uri ?? null);
}

// ---- Backup --------------------------------------------------------------------------------------

/** @param {string} fileName @returns {Promise<boolean>} true when the user saved the file */
export function exportBackupFile(fileName) {
  return required().exportBackupFile(fileName);
}

/** @returns {Promise<string|null>} the chosen file's text, or null when cancelled */
export function pickBackupFile() {
  return required().pickBackupFile();
}

/** @param {string} json validated backup text @param {'replace'|'merge'} mode */
export async function importBackup(json, mode) {
  return JSON.parse(await required().importBackup(json, mode));
}

// ---- Updates -------------------------------------------------------------------------------------

/**
 * Downloads a release APK (only from this app's GitHub releases) and checks its SHA-256.
 * @param {string} url @param {string} sha256 hex @returns {Promise<string>} the file path
 */
export function downloadUpdate(url, sha256) {
  return required().downloadUpdate(url, sha256);
}

/** @returns {[number, number]} bytes downloaded and total bytes (0 when unknown) */
export function getDownloadProgress() {
  return required().getDownloadProgress();
}

/** @returns {boolean} whether Android lets Nudge install packages ("Install unknown apps") */
export function canInstallUpdates() {
  return required().canInstallUpdates();
}

export function openInstallSettings() {
  required().openInstallSettings();
}

/** Hands the downloaded APK to Android's installer, which asks the user to confirm. */
export function installUpdate() {
  return required().installUpdate();
}

/** @returns {string|null} why the last install failed, once */
export function takeUpdateError() {
  return required().takeUpdateError();
}
