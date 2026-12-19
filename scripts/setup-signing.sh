#!/usr/bin/env bash
# Creates a local release keystore (nudge-release.keystore) and keystore.properties at the repo root.
# Both are gitignored. build.sh signs with them, so every build keeps the same app identity and can
# update the previous install. Back the keystore up: losing it means you can never update the app.
set -euo pipefail
cd "$(dirname "$0")/.."

die() { printf 'error: %s\n' "$*" >&2; exit 1; }
if [[ -z "${JAVA_HOME:-}" && -x /opt/homebrew/opt/openjdk@17/bin/keytool ]]; then export JAVA_HOME=/opt/homebrew/opt/openjdk@17; fi
KEYTOOL="${JAVA_HOME:+$JAVA_HOME/bin/}keytool"
command -v "$KEYTOOL" >/dev/null || die "keytool not found. Install JDK 17 or set JAVA_HOME"

STORE=nudge-release.keystore
ALIAS=nudge
[[ ! -f keystore.properties && ! -f "$STORE" ]] || { echo "Signing is already set up ($STORE, keystore.properties)."; exit 0; }

PASS=$(openssl rand -hex 16)
"$KEYTOOL" -genkeypair -v -keystore "$STORE" -alias "$ALIAS" -keyalg RSA -keysize 4096 -validity 10000 \
  -storepass "$PASS" -keypass "$PASS" -dname "CN=Nudge, O=Nudge" >/dev/null 2>&1
umask 077
cat > keystore.properties <<PROPS
storeFile=$STORE
storePassword=$PASS
keyAlias=$ALIAS
keyPassword=$PASS
PROPS
echo "Created $STORE and keystore.properties (both gitignored). Back them up somewhere safe."
