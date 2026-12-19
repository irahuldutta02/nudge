const { withAppBuildGradle } = require('expo/config-plugins');

/**
 * Makes the release build sign with a real keystore instead of the debug one.
 * Reads keystore.properties (gitignored, repo root) or NUDGE_KEYSTORE* environment variables.
 * With neither present the release build fails fast rather than shipping a debug-signed APK;
 * scripts/build.sh checks this first and prints a clearer message.
 */
const BLOCK = `
def nudgeSigning = new Properties()
def nudgeSigningFile = rootProject.file('../keystore.properties')
if (nudgeSigningFile.exists()) { nudgeSigningFile.withInputStream { nudgeSigning.load(it) } }
def nudgeSigningValue = { String prop, String env -> nudgeSigning.getProperty(prop) ?: System.getenv(env) }
`;

const RELEASE_CONFIG = `
        release {
            def storePath = nudgeSigningValue('storeFile', 'NUDGE_KEYSTORE')
            if (storePath) {
                storeFile file(storePath.startsWith('/') ? storePath : "../../" + storePath)
                storePassword nudgeSigningValue('storePassword', 'NUDGE_KEYSTORE_PASSWORD')
                keyAlias nudgeSigningValue('keyAlias', 'NUDGE_KEY_ALIAS')
                keyPassword nudgeSigningValue('keyPassword', 'NUDGE_KEY_PASSWORD')
            }
        }`;

module.exports = function withReleaseSigning(config) {
  return withAppBuildGradle(config, (cfg) => {
    let src = cfg.modResults.contents;
    if (src.includes('nudgeSigningValue')) return cfg;
    src = src.replace(/\nandroid \{/, `${BLOCK}\nandroid {`);
    src = src.replace(/(signingConfigs \{\n\s*debug \{[^}]*\})/, `$1${RELEASE_CONFIG}`);
    src = src.replace(
      /(release \{\n\s*\/\/ Caution![^\n]*\n\s*\/\/ see[^\n]*\n\s*)signingConfig signingConfigs\.debug/,
      '$1signingConfig signingConfigs.release',
    );
    cfg.modResults.contents = src;
    return cfg;
  });
};
