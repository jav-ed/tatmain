#!/usr/bin/env bash
# Builds a signed APK of the working tree, committed or not, for the owner's own phone: a change is installed and
# looked at there before it is pushed (owner, 2026-12-22). It publishes nothing and talks to no server of ours.
#   just phone-apk
# The key is handled as in release_apk.sh: decoded for this one build and deleted with it (Project_Manag/Docs/Release/signing.md).
set -euo pipefail
cd "$(git -C "$(dirname "$0")" rev-parse --show-toplevel)"
# shellcheck source=../Lib/release.sh
source Code/CI_CD/Lib/release.sh
require_build_machine
require_signing_key

version="$(sed -n 's/^tatmain.version=//p' gradle.properties)"
# The number of commits so far, so the next test build of main still installs over this one.
plan_dev_build HEAD "$version"

out=Scratch/Release/Phone
mkdir -p "$out"
keystore="$(mktemp --suffix=.p12)"
trap 'rm -f "$keystore"' EXIT
write_keystore "$keystore"

exec 9>/tmp/quran-gradle.lock
flock -w 600 9 || fail "The shared build lock (/tmp/quran-gradle.lock) stayed taken for 10 minutes: another build is running."
# No configuration cache and no daemon: neither may keep the key's password after this build.
TATMAIN_KEYSTORE_FILE="$keystore" ./gradlew :androidApp:assembleRelease --console=plain --no-configuration-cache --no-daemon \
    "-Ptatmain.version=${preview%-dev.*}" "-Ptatmain.devBuild=$dev_build" \
    -Pquran.assets.dir="$TATMAIN_ASSETS_DIR" -Pquran.assets.fontBaseUrl="$TATMAIN_ASSET_ORIGIN" 9>&-
exec 9>&-

built=androidApp/build/outputs/apk/release/androidApp-release.apk
[[ -f "$built" ]] || fail "The build finished without $built"
check_signature "$built"
cp "$built" "$out/tatmain-$preview-phone.apk"
echo "$out/tatmain-$preview-phone.apk is signed. Install it with build_and_run.py --no-build --apk (app-skills), it keeps the reader's data."
