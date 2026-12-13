#!/usr/bin/env bash
# Builds the signed release APK of the pushed main and puts it, with its SHA-256, into a DRAFT GitHub release.
# A draft is seen by nobody; publishing it is a separate step on the owner's word
# (Project_Manag/Docs/Release/build_A_Release.md). Run it with the key from fnox:
#   fnox exec -c Code/Secrets/app_signing.toml -- Code/CI_CD/Steps/release_apk.sh
# or `just release-apk`. Our CI calls the same script later.
set -euo pipefail

repo_root="$(git -C "$(dirname "$0")" rev-parse --show-toplevel)"
cd "$repo_root"
# shellcheck source=../Config/env.env
source Code/CI_CD/Config/env.env

fail() { echo "release_apk: $*" >&2; exit 1; }

# The key comes only from fnox; a missing one stops here with the command that provides it.
for name in TATMAIN_KEYSTORE_B64 TATMAIN_KEYSTORE_PASSWORD TATMAIN_KEY_ALIAS; do
    [[ -n "${!name:-}" ]] || fail "$name is not set. Run: fnox exec -c Code/Secrets/app_signing.toml -- $0"
done
gh auth status >/dev/null 2>&1 || fail "gh is not signed in to GitHub."
[[ -d "$TATMAIN_ASSETS_DIR" ]] || fail "The assets folder is missing: $TATMAIN_ASSETS_DIR"
[[ -x "$TATMAIN_BUILD_TOOLS/apksigner" ]] || fail "apksigner is missing in $TATMAIN_BUILD_TOOLS"

# The release is built from what readers can see: the commit on GitHub, never the working tree with unfinished work.
git fetch --quiet origin main
commit="$(git rev-parse origin/main)"
version="$(git show "$commit:gradle.properties" | sed -n 's/^tatmain.version=//p')"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || fail "gradle.properties at $commit has no tatmain.version=major.minor.patch"
tag="v$version"
notes="Project_Manag/Docs/Release/Notes/$version.md"
git cat-file -e "$commit:$notes" 2>/dev/null || fail "No release notes for $version at $commit: write $notes, commit and push it first."
if gh release view "$tag" --repo "$TATMAIN_GITHUB_REPO" >/dev/null 2>&1; then
    fail "$tag exists already on GitHub. Raise tatmain.version in gradle.properties for a new release."
fi

work="$repo_root/Scratch/Release/$tag"
out="$repo_root/Scratch/Release/Out"
[[ ! -e "$work" ]] || fail "$work exists from an earlier run: remove it with git worktree remove --force $work"
mkdir -p "$out"
keystore="$(mktemp --suffix=.p12)"
cleanup() { rm -f "$keystore"; git -C "$repo_root" worktree remove --force "$work" 2>/dev/null || true; }
trap cleanup EXIT
printf '%s' "$TATMAIN_KEYSTORE_B64" | base64 -d >"$keystore"
chmod 600 "$keystore"

git worktree add --quiet --detach "$work" "$commit"
cp local.properties "$work/local.properties"

# The shared build lock of this machine, the same one app-skills' bounded_gradle.py takes, so no two builds overlap.
echo "Building $tag from $commit (waits up to 10 minutes for the shared build lock)."
(
    cd "$work"
    TATMAIN_KEYSTORE_FILE="$keystore" flock -w 600 /tmp/quran-gradle.lock \
        ./gradlew :androidApp:assembleRelease --console=plain \
        -Pquran.assets.dir="$TATMAIN_ASSETS_DIR" -Pquran.assets.fontBaseUrl="$TATMAIN_ASSET_ORIGIN"
)

apk_built="$work/androidApp/build/outputs/apk/release/androidApp-release.apk"
[[ -f "$apk_built" ]] || fail "The build finished without $apk_built"

uv run Code/CI_CD/Steps/check_apk_identity.py "$apk_built" --source "$work" --aapt2 "$TATMAIN_BUILD_TOOLS/aapt2"

# The APK must carry our release key and no other: compare the certificate with the public fingerprint.
signed_with="$("$TATMAIN_BUILD_TOOLS/apksigner" verify --print-certs "$apk_built" | sed -n 's/^Signer #1 certificate SHA-256 digest: //p')"
[[ "$signed_with" == "$TATMAIN_CERT_SHA256" ]] || fail "The APK is signed with $signed_with, not with our release key $TATMAIN_CERT_SHA256"

apk="$out/tatmain-$version.apk"
cp "$apk_built" "$apk"
(cd "$out" && sha256sum "$(basename "$apk")" >"$(basename "$apk").sha256")

git show "$commit:$notes" >"$out/notes-$version.md"
gh release create "$tag" --repo "$TATMAIN_GITHUB_REPO" --draft --target "$commit" \
    --title "Tatmain $version" --notes-file "$out/notes-$version.md" "$apk" "$apk.sha256"
echo "Draft release $tag is on GitHub with $(basename "$apk"). It is not public until it is published."
