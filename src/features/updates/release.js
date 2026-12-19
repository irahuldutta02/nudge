/** GitHub releases endpoint for this app. Only queried when the user taps "Check for updates". */
export const LATEST_RELEASE_URL = 'https://api.github.com/repos/irahuldutta02/nudge/releases/latest';

/** "v1.2.3" or "1.2.3" -> [1, 2, 3], or null when it is not a plain numeric version. */
export function parseVersion(text) {
  const m = /^v?(\d+)\.(\d+)\.(\d+)$/.exec(String(text ?? '').trim());
  return m ? [Number(m[1]), Number(m[2]), Number(m[3])] : null;
}

/** True when `latest` is a higher version than `current`. Unparseable versions never count as newer. */
export function isNewer(latest, current) {
  const a = parseVersion(latest);
  const b = parseVersion(current);
  if (!a || !b) return false;
  for (let i = 0; i < 3; i++) {
    if (a[i] !== b[i]) return a[i] > b[i];
  }
  return false;
}

/**
 * Picks what to install from a GitHub release payload: the release APK and its checksum file
 * (scripts/release.sh publishes Nudge-<version>.apk and Nudge-<version>.apk.sha256).
 * @returns {{ version: string, notes: string, apkUrl: string, sizeBytes: number, shaUrl: string } | null}
 */
export function pickRelease(release) {
  const version = String(release?.tag_name ?? '').replace(/^v/, '');
  const assets = Array.isArray(release?.assets) ? release.assets : [];
  const apk = assets.find((a) => /^Nudge-.*\.apk$/.test(a.name));
  const sha = apk ? assets.find((a) => a.name === `${apk.name}.sha256`) : null;
  if (!parseVersion(version) || !apk || !sha) return null;
  return {
    version,
    notes: String(release.body ?? '').trim(),
    apkUrl: apk.browser_download_url,
    sizeBytes: apk.size ?? 0,
    shaUrl: sha.browser_download_url,
  };
}

/** The checksum file holds "<hash>  <file name>"; returns the hash, or null if it is not one. */
export function parseChecksum(text) {
  const hash = String(text ?? '')
    .trim()
    .split(/\s+/)[0];
  return /^[0-9a-fA-F]{64}$/.test(hash) ? hash.toLowerCase() : null;
}
