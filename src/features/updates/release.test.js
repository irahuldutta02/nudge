import { isNewer, parseChecksum, parseVersion, pickRelease } from './release';

describe('versions', () => {
  test('parses plain numeric versions with or without a v', () => {
    expect(parseVersion('v1.2.3')).toEqual([1, 2, 3]);
    expect(parseVersion('0.10.0')).toEqual([0, 10, 0]);
    expect(parseVersion('1.2')).toBeNull();
    expect(parseVersion('1.2.3-beta')).toBeNull();
  });

  test('compares numerically, not as text', () => {
    expect(isNewer('0.10.0', '0.9.0')).toBe(true);
    expect(isNewer('v1.0.0', '0.9.9')).toBe(true);
    expect(isNewer('0.1.1', '0.1.0')).toBe(true);
    expect(isNewer('0.1.0', '0.1.0')).toBe(false);
    expect(isNewer('0.0.9', '0.1.0')).toBe(false);
    expect(isNewer('garbage', '0.1.0')).toBe(false);
  });
});

describe('pickRelease', () => {
  const release = {
    tag_name: 'v0.2.0',
    body: 'New things',
    assets: [
      { name: 'Nudge-0.2.0.aab', browser_download_url: 'https://x/aab', size: 1 },
      { name: 'Nudge-0.2.0.apk', browser_download_url: 'https://x/apk', size: 34000000 },
      { name: 'Nudge-0.2.0.apk.sha256', browser_download_url: 'https://x/sha' },
    ],
  };

  test('finds the apk and its checksum file', () => {
    expect(pickRelease(release)).toEqual({
      version: '0.2.0',
      notes: 'New things',
      apkUrl: 'https://x/apk',
      sizeBytes: 34000000,
      shaUrl: 'https://x/sha',
    });
  });

  test('refuses a release without a checksum, an apk or a real version', () => {
    expect(pickRelease({ ...release, assets: release.assets.slice(0, 2) })).toBeNull();
    expect(pickRelease({ ...release, assets: [release.assets[0]] })).toBeNull();
    expect(pickRelease({ ...release, tag_name: 'nightly' })).toBeNull();
    expect(pickRelease(null)).toBeNull();
  });
});

describe('parseChecksum', () => {
  const hash = 'a'.repeat(64);
  test('reads the hash from "<hash>  <file>"', () => {
    expect(parseChecksum(`${hash.toUpperCase()}  Nudge-0.2.0.apk\n`)).toBe(hash);
  });
  test('rejects anything else', () => {
    expect(parseChecksum('<html>Not Found</html>')).toBeNull();
    expect(parseChecksum('')).toBeNull();
  });
});
