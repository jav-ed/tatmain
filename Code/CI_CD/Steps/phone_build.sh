#!/usr/bin/env bash
# Builds a signed APK of the working tree, committed or not, for the owner's own phone: a change is installed and
# looked at there before it is pushed (owner, 2026-12-22). It publishes nothing and talks to no server of ours.
#   fnox exec -c Code/Secrets/app_signing.toml -- Code/CI_CD/Steps/phone_build.sh BUILD
# BUILD is the number of the last APK workflow run, so the next build of main still installs over this one.
# The key is handled as in release_apk.sh: decoded for this one build and deleted with it (Project_Manag/Docs/Release/signing.md).
set -euo pipefail

fail() { echo "phone_build: $*" >&2; exit 1; }
[[ "${1:-}" =~ ^[1-9][0-9]{0,3}$ ]] || fail "Give the number of the last APK workflow run: gh run list --workflow build_apk.yml --limit 1 --json number"
build="$1"

cd "$(git -C "$(dirname "$0")" rev-parse --show-toplevel)"
# shellcheck source=../Config/env.env
source Code/CI_CD/Config/env.env
for name in TATMAIN_KEYSTORE_B64 TATMAIN_KEYSTORE_PASSWORD TATMAIN_KEY_ALIAS; do
    [[ -n "${!name:-}" ]] || fail "$name is not set. Run: fnox exec -c Code/Secrets/app_signing.toml -- $0 $build"
done

# Once a version is public, previews count towards the next patch, as in release_apk.sh.
version="$(sed -n 's/^tatmain.version=//p' gradle.properties)"
version_args=(--dev-build "$build")
published="$(gh release view "v$version" --repo "$TATMAIN_GITHUB_REPO" --json isDraft --jq '.isDraft | not' 2>/dev/null || echo false)"
[[ "$published" == true ]] && version_args+=(--after-release)
preview="$(uv run Code/CI_CD/Steps/apk_version.py "$version" "${version_args[@]}")"

out=Scratch/Release/Phone
mkdir -p "$out"
keystore="$(mktemp --suffix=.p12)"
trap 'rm -f "$keystore"' EXIT
chmod 600 "$keystore"
printf '%s' "$TATMAIN_KEYSTORE_B64" | base64 -d >"$keystore"

exec 9>/tmp/quran-gradle.lock
flock -w 600 9 || fail "The shared build lock (/tmp/quran-gradle.lock) stayed taken for 10 minutes: another build is running."
# No configuration cache and no daemon: neither may keep the key's password after this build.
TATMAIN_KEYSTORE_FILE="$keystore" ./gradlew :androidApp:assembleRelease --console=plain --no-configuration-cache --no-daemon \
    "-Ptatmain.version=${preview%-dev.*}" "-Ptatmain.devBuild=$build" \
    -Pquran.assets.dir="$TATMAIN_ASSETS_DIR" -Pquran.assets.fontBaseUrl="$TATMAIN_ASSET_ORIGIN" 9>&-
exec 9>&-

built=androidApp/build/outputs/apk/release/androidApp-release.apk
[[ -f "$built" ]] || fail "The build finished without $built"
signed_with="$("$TATMAIN_BUILD_TOOLS/apksigner" verify --print-certs "$built" | sed -n 's/^Signer #[0-9]* certificate SHA-256 digest: //p')"
[[ "$signed_with" == "$TATMAIN_CERT_SHA256" ]] || fail "Unexpected signing certificate(s): $signed_with"
cp "$built" "$out/tatmain-$preview-phone.apk"
echo "$out/tatmain-$preview-phone.apk is signed. Install it with build_and_run.py --no-build --apk (app-skills), it keeps the reader's data."
