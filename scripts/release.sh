#!/usr/bin/env bash
# Builds Nudge and prepares (optionally publishes) a GitHub release.
#
#   scripts/release.sh patch|minor|major|X.Y.Z  [--notes "text" | --notes-file FILE]
#                                               [--dry-run] [--no-publish] [--allow-dirty]
#   Nothing is committed, tagged, pushed or uploaded without a typed yes at a terminal prompt.
#   Without --notes/--notes-file it asks: automatic (from the git commits) or modifiable (opens your editor).
#
# What it does, in order:
#   1. works out the new version and checks it is newer than the current one
#   2. writes it into package.json and app.json (version, and android.versionCode + 1)
#   3. runs scripts/build.sh and names the results release/Nudge-<version>.apk and .aab
#   4. writes a .sha256 file next to each of them
#   5. asks, then commits the version change and tags v<version>
#   6. unless --no-publish: asks again, then pushes the commit and tag and creates the GitHub release
#      with the files (uses `gh` if installed, otherwise the GITHUB_TOKEN environment variable,
#      otherwise it tells you exactly what to click)
#
# --dry-run changes nothing: it only prints what would happen.
# Always sign with the same keystore (scripts/setup-signing.sh), or Android will refuse to update the app.
set -euo pipefail
cd "$(dirname "$0")/.."

REPO=irahuldutta02/nudge
FILES=(package.json package-lock.json app.json)

log() { printf '\033[1m==> %s\033[0m\n' "$*"; }
die() { printf 'error: %s\n' "$*" >&2; exit 1; }

BUMP="" NOTES="" NOTES_FILE="" DRY=0 PUBLISH=1 DIRTY=0
while [[ $# -gt 0 ]]; do
  case "$1" in
    --notes) NOTES="${2:?--notes needs text}"; shift 2 ;;
    --notes-file) NOTES_FILE="${2:?--notes-file needs a path}"; shift 2 ;;
    --dry-run) DRY=1; shift ;;
    --no-publish) PUBLISH=0; shift ;;
    --allow-dirty) DIRTY=1; shift ;;
    -h|--help) sed -n '2,23p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
    -*) die "unknown option $1" ;;
    *) [[ -z "$BUMP" ]] || die "give one version"; BUMP="$1"; shift ;;
  esac
done
[[ -n "$BUMP" ]] || die "usage: scripts/release.sh patch|minor|major|X.Y.Z [options]"
command -v node >/dev/null || die "missing required tool: node"

CURRENT=$(node -p "require('./package.json').version")
CODE=$(node -p "require('./app.json').expo.android.versionCode")
IFS=. read -r MA MI PA <<<"$CURRENT"; MA=${MA:-0}; MI=${MI:-0}; PA=${PA:-0}
case "$BUMP" in
  patch) VERSION="$MA.$MI.$((PA + 1))" ;;
  minor) VERSION="$MA.$((MI + 1)).0" ;;
  major) VERSION="$((MA + 1)).0.0" ;;
  *) [[ "$BUMP" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || die "version must look like 1.2.3 (got '$BUMP')"; VERSION="$BUMP" ;;
esac
# Newer than the current one?
newest=$(printf '%s\n%s\n' "$CURRENT" "$VERSION" | sort -t. -k1,1n -k2,2n -k3,3n | tail -1)
[[ "$VERSION" != "$CURRENT" && "$newest" == "$VERSION" ]] || die "$VERSION is not newer than the current version $CURRENT"
TAG="v$VERSION"
APK="release/Nudge-$VERSION.apk"
AAB="release/Nudge-$VERSION.aab"

if [[ $DRY == 0 ]]; then
  git rev-parse -q --verify "refs/tags/$TAG" >/dev/null && die "tag $TAG already exists"
  if [[ $DIRTY == 0 && -n "$(git status --porcelain --untracked-files=no -- . ':!release')" ]]; then
    die "there are uncommitted changes. Commit them first (a release should be built from committed code), or pass --allow-dirty."
  fi
fi

# Release notes: given text, a file, or the commit subjects since the previous tag. With none of
# those given, and a terminal to ask on, you choose between the automatic notes and writing your own.
auto_notes() {
  local prev range notes
  prev=$(git describe --tags --abbrev=0 --match 'v*' 2>/dev/null || true)
  range=${prev:+$prev..HEAD}
  notes=$(git log ${range:-} --no-merges --pretty='- %s' -n 30 2>/dev/null || true)
  [[ -n "$notes" ]] && echo "$notes" || echo "First release."
}
if [[ -n "$NOTES_FILE" ]]; then NOTES=$(cat "$NOTES_FILE")
elif [[ -z "$NOTES" ]]; then
  NOTES=$(auto_notes)
  if [[ -t 0 && -t 1 ]]; then
    echo "Release notes from the git commits:"; echo "$NOTES" | sed 's/^/  /'; echo
    echo "How should the release notes be written?"
    echo "  1) Automatic: use the commit messages above"
    echo "  2) Modifiable: edit them (or write your own)"
    while true; do
      read -r -p "Choose 1 or 2 [1]: " CHOICE
      case "${CHOICE:-1}" in
        1|a|A) break ;;
        2|m|M)
          TMP=$(mktemp -t nudge-notes)
          printf '%s\n' "$NOTES" > "$TMP"
          echo "Opening ${VISUAL:-${EDITOR:-nano}}: edit the notes, save and close it."
          ${VISUAL:-${EDITOR:-nano}} "$TMP" || true
          EDITED=$(cat "$TMP"); rm -f "$TMP"
          if [[ -n "${EDITED//[[:space:]]/}" ]]; then NOTES="$EDITED"; else echo "The notes were empty, so the automatic ones are used."; fi
          break ;;
        *) echo "Please type 1 or 2." ;;
      esac
    done
  fi
fi

log "Nudge $CURRENT -> $VERSION (tag $TAG, repo $REPO)"
echo "Release notes:"; echo "$NOTES" | sed 's/^/  /'
if [[ $DRY == 1 ]]; then
  log "Dry run: nothing was changed. Would build $APK and $AAB, write their .sha256 files, ask before committing and tagging, and $([[ $PUBLISH == 1 ]] && echo 'ask before publishing' || echo 'stop before publishing')."
  exit 0
fi

log "Setting version $VERSION (versionCode $((CODE + 1)))"
NEW_VERSION="$VERSION" NEW_CODE=$((CODE + 1)) node -e '
  const fs = require("fs");
  const edit = (f, fn) => { const j = JSON.parse(fs.readFileSync(f, "utf8")); fn(j); fs.writeFileSync(f, JSON.stringify(j, null, 2) + "\n"); };
  const v = process.env.NEW_VERSION;
  edit("package.json", (j) => { j.version = v; });
  if (fs.existsSync("package-lock.json")) edit("package-lock.json", (j) => { j.version = v; if (j.packages && j.packages[""]) j.packages[""].version = v; });
  edit("app.json", (j) => { j.expo.version = v; j.expo.android.versionCode = Number(process.env.NEW_CODE); });
'
undo_version() { git checkout HEAD -- "${FILES[@]}" 2>/dev/null || true; }
trap 'undo_version; die "release failed; the version change was reverted"' ERR

log "Building"
ARCHS="${ARCHS:-arm64-v8a,x86_64}" AAB=1 scripts/build.sh  # the x86_64 build also runs on emulators
rm -f "$APK" "$AAB" "$APK.sha256" "$AAB.sha256"
mv release/nudge-preview.apk "$APK"
mv release/nudge-preview.aab "$AAB"
for f in "$APK" "$AAB"; do
  HASH=$(shasum -a 256 "$f" | cut -d' ' -f1)
  echo "$HASH  $(basename "$f")" > "$f.sha256"
  log "Checksum $HASH ($(basename "$f"))"
done
trap - ERR

if [[ ! -t 0 || ! -t 1 ]]; then
  undo_version
  log "Built, but nothing was committed or tagged: there is no terminal to ask for confirmation. Files are in release/."
  echo "To finish by hand: set version $VERSION in package.json and app.json, commit, then git tag -a $TAG -m \"Nudge $VERSION\"."
  exit 0
fi

echo
echo "Built Nudge $VERSION:"; ls -lh "$APK" "$AAB" | awk '{print "  " $5 "  " $9}'
read -r -p "Commit the version change and create tag $TAG locally? [y/N]: " OK
if [[ ! "$OK" =~ ^[Yy]([Ee][Ss])?$ ]]; then
  undo_version
  log "Nothing committed or tagged; the version change was reverted. The files are kept in release/."
  exit 0
fi
log "Committing and tagging $TAG"
git add "${FILES[@]}"
git commit -m "release: v$VERSION"
git tag -a "$TAG" -m "Nudge $VERSION"

if [[ $PUBLISH == 0 ]]; then
  log "Stopped before publishing. To publish: git push origin HEAD $TAG, then create the release for $TAG and attach the files in release/."
  exit 0
fi

echo
echo "Ready to publish Nudge $VERSION:"
echo "  - push the commit and tag $TAG to $REPO"
echo "  - create the GitHub release with $APK, $AAB and their .sha256 files"
echo "Release notes:"; echo "$NOTES" | sed 's/^/  /'
read -r -p "Push and publish now? [y/N]: " OK
[[ "$OK" =~ ^[Yy]([Ee][Ss])?$ ]] || {
  log "Not published. The build, commit and tag are kept locally. To publish later: git push origin HEAD $TAG, then create the release for $TAG and attach the files in release/."
  exit 0
}

ASSETS=("$APK" "$APK.sha256" "$AAB" "$AAB.sha256")
log "Pushing"
git push origin HEAD "$TAG"

log "Creating the GitHub release"
if command -v gh >/dev/null 2>&1; then
  gh release create "$TAG" "${ASSETS[@]}" --repo "$REPO" --title "Nudge $VERSION" --notes "$NOTES"
elif [[ -n "${GITHUB_TOKEN:-}" ]]; then
  api() { curl -fsS -H "Authorization: Bearer $GITHUB_TOKEN" -H "Accept: application/vnd.github+json" "$@"; }
  BODY=$(python3 -c 'import json,sys; print(json.dumps({"tag_name":sys.argv[1],"name":sys.argv[2],"body":sys.argv[3]}))' "$TAG" "Nudge $VERSION" "$NOTES")
  ID=$(api -X POST "https://api.github.com/repos/$REPO/releases" -d "$BODY" | python3 -c 'import json,sys; print(json.load(sys.stdin)["id"])')
  for f in "${ASSETS[@]}"; do
    api -X POST -H "Content-Type: application/octet-stream" --data-binary @"$f" \
      "https://uploads.github.com/repos/$REPO/releases/$ID/assets?name=$(basename "$f")" >/dev/null
  done
else
  echo "Neither 'gh' nor GITHUB_TOKEN is available, so finish this on GitHub:"
  echo "  1. open https://github.com/$REPO/releases/new?tag=$TAG"
  echo "  2. title: Nudge $VERSION, paste the notes above"
  echo "  3. attach the files in release/"
  echo "  4. press Publish release"
  exit 0
fi
log "Published: https://github.com/$REPO/releases/tag/$TAG"
