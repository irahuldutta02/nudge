#!/usr/bin/env bash
# Builds Nudge in Release and packages release/nudge-preview.apk (and nudge-preview.aab).
# Signing: environment variables NUDGE_KEYSTORE, NUDGE_KEYSTORE_PASSWORD, NUDGE_KEY_ALIAS, NUDGE_KEY_PASSWORD,
#      or a gitignored keystore.properties at the repo root (storeFile, storePassword, keyAlias, keyPassword).
#      Create a local keystore once with scripts/setup-signing.sh. Keystores and passwords are never committed.
# Env: AAB=0 skips the .aab bundle (default 1),
#      ARCHS (comma list of ABIs, default "arm64-v8a"; scripts/release.sh builds "arm64-v8a,x86_64"),
#      JOBS (max parallel Gradle workers, default: half the CPU cores, so the Mac stays cool and usable),
#      JAVA_HOME / ANDROID_HOME (found automatically from Homebrew when unset).
set -euo pipefail
cd "$(dirname "$0")/.."

BUILD=build
RELEASE=release
AAB="${AAB:-1}"
# minSdk is 35, so every supported phone is 64-bit. arm64 only keeps local builds fast.
ARCHS="${ARCHS:-arm64-v8a}"
# Cap CPU use: half the cores by default, at low priority, so the build does not pin every core at 100%.
CORES=$(sysctl -n hw.ncpu 2>/dev/null || nproc 2>/dev/null || echo 4)
JOBS="${JOBS:-$(( CORES / 2 > 1 ? CORES / 2 : 1 ))}"

log() { printf '\033[1m==> %s\033[0m\n' "$*"; }
die() { printf 'error: %s\n' "$*" >&2; exit 1; }
trap 'die "build failed at line $LINENO"' ERR

# Find a JDK 17 and the Android SDK when the environment does not say where they are.
if [[ -z "${JAVA_HOME:-}" ]]; then
  for j in /opt/homebrew/opt/openjdk@17 /usr/local/opt/openjdk@17 "$(/usr/libexec/java_home -v 17 2>/dev/null || true)"; do
    [[ -n "$j" && -x "$j/bin/java" ]] && { export JAVA_HOME="$j"; break; }
  done
fi
[[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/java" ]] || die "JDK 17 not found. Install it (brew install openjdk@17) or set JAVA_HOME"
export PATH="$JAVA_HOME/bin:$PATH"
if [[ -z "${ANDROID_HOME:-}" ]]; then
  for s in "$HOME/Library/Android/sdk" /opt/homebrew/share/android-commandlinetools; do
    [[ -d "$s/platforms" ]] && { export ANDROID_HOME="$s"; break; }
  done
fi
[[ -n "${ANDROID_HOME:-}" && -d "$ANDROID_HOME/platforms" ]] || die "Android SDK not found. Install it or set ANDROID_HOME"
for tool in node npm; do command -v "$tool" >/dev/null || die "missing required tool: $tool"; done

# Signing material must exist before the long build starts.
if [[ -f keystore.properties ]]; then
  prop() { grep -E "^$1=" keystore.properties | head -1 | cut -d= -f2-; }
  STORE=$(prop storeFile)
  [[ -n "$STORE" ]] || die "keystore.properties has no storeFile"
else
  STORE="${NUDGE_KEYSTORE:-}"
  for v in NUDGE_KEYSTORE NUDGE_KEYSTORE_PASSWORD NUDGE_KEY_ALIAS NUDGE_KEY_PASSWORD; do
    [[ -n "${!v:-}" ]] || die "no signing config: set $v, or create keystore.properties (run scripts/setup-signing.sh)"
  done
fi
[[ "$STORE" == /* ]] || STORE="$PWD/$STORE"
[[ -f "$STORE" ]] || die "keystore not found at $STORE"

VERSION=$(node -p "require('./package.json').version") || die "cannot read version from package.json"
APK="$RELEASE/nudge-preview.apk"
BUNDLE="$RELEASE/nudge-preview.aab"

log "Cleaning old output"
rm -rf "$BUILD" "$APK" "$BUNDLE"
mkdir -p "$BUILD" "$RELEASE"

log "Installing dependencies"
[[ -d node_modules ]] && npm ls >/dev/null 2>&1 || npm ci

log "Generating the Android project (expo prebuild)"
npx expo prebuild --platform android --no-install --clean >/dev/null
echo "sdk.dir=$ANDROID_HOME" > android/local.properties

TASKS=(:app:assembleRelease)
[[ "$AAB" == 0 ]] || TASKS+=(:app:bundleRelease)
log "Building Nudge $VERSION (Release, $ARCHS, tasks: ${TASKS[*]})"
(cd android && nice -n 15 ./gradlew "${TASKS[@]}" -PreactNativeArchitectures="$ARCHS" \
  --max-workers="$JOBS" --no-parallel -Dorg.gradle.jvmargs="-Xmx3g -XX:+UseSerialGC" --console=plain)

OUT=android/app/build/outputs
cp "$OUT/apk/release/app-release.apk" "$APK" || die "APK not found in $OUT/apk/release"
[[ "$AAB" == 0 ]] || cp "$OUT/bundle/release/app-release.aab" "$BUNDLE" || die "AAB not found in $OUT/bundle/release"

log "Verifying the APK signature"
APKSIGNER=$(ls "$ANDROID_HOME"/build-tools/*/apksigner 2>/dev/null | sort -V | tail -1)
[[ -n "$APKSIGNER" ]] || die "apksigner not found in $ANDROID_HOME/build-tools"
CERTS=$("$APKSIGNER" verify --print-certs "$APK") || die "apksigner could not verify $APK"
grep -E 'Signer #1 certificate (DN|SHA-256)' <<<"$CERTS" | sed 's/^/  /' || true
[[ "$CERTS" != *"Android Debug"* ]] || die "the APK is signed with the debug key"

SIZE=$(du -h "$APK" | cut -f1)
log "Done: $PWD/$APK ($SIZE, version $VERSION)"
[[ "$AAB" == 0 ]] || echo "      $PWD/$BUNDLE ($(du -h "$BUNDLE" | cut -f1))"
