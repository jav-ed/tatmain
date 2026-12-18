#!/usr/bin/env bash
# Builds the signed release APK of the pushed main and puts it, with its SHA-256, into a DRAFT GitHub release.
# A draft is seen by nobody; publishing it is a separate step on the owner's word
# (Project_Manag/Docs/Release/build_A_Release.md). Run it with the key from fnox:
#   fnox exec -c Code/Secrets/app_signing.toml -- Code/CI_CD/Steps/release_apk.sh
# or `just release-apk`.
# `release_apk.sh latest` is what a push runs (push_build.sh, the GitHub runner on javPc): it replaces the public
# pre-release "Latest build" with this commit's APK (owner, 2026-12-18), and adds the numbered draft only when the
# version is new and its notes exist.
set -euo pipefail

mode="${1:-release}"
[[ "$mode" == release || "$mode" == latest ]] || { echo "release_apk: unknown mode '$mode' (release or latest)" >&2; exit 1; }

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
[[ -d "$TATMAIN_ANDROID_SDK" ]] || fail "The Android SDK is missing: $TATMAIN_ANDROID_SDK"

# The release is built from what readers can see: the commit on GitHub, never the working tree with unfinished work.
git fetch --quiet origin main
commit="$(git rev-parse origin/main)"
version="$(git show "$commit:gradle.properties" | sed -n 's/^tatmain.version=//p')"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || fail "gradle.properties at $commit has no tatmain.version=major.minor.patch"
tag="v$version"
notes="Project_Manag/Docs/Release/Notes/$version.md"
has_notes=false; git cat-file -e "$commit:$notes" 2>/dev/null && has_notes=true
has_release=false; gh release view "$tag" --repo "$TATMAIN_GITHUB_REPO" >/dev/null 2>&1 && has_release=true
if [[ "$mode" == release ]]; then
    $has_notes || fail "No release notes for $version at $commit: write $notes, commit and push it first."
    ! $has_release || fail "$tag exists already on GitHub. Raise tatmain.version in gradle.properties for a new release."
fi

work="$repo_root/Scratch/Release/$tag-${commit:0:7}"
out="$repo_root/Scratch/Release/Out"
[[ ! -e "$work" ]] || fail "$work exists from an earlier run: remove it with git worktree remove --force $work"
mkdir -p "$out"
keystore="$(mktemp --suffix=.p12)"
cleanup() { rm -f "$keystore"; git -C "$repo_root" worktree remove --force "$work" 2>/dev/null || true; }
trap cleanup EXIT
printf '%s' "$TATMAIN_KEYSTORE_B64" | base64 -d >"$keystore"
chmod 600 "$keystore"

git worktree add --quiet --detach "$work" "$commit"
# The SDK path from env.env, not a copy of local.properties: the runner's checkout has none.
printf 'sdk.dir=%s\n' "$TATMAIN_ANDROID_SDK" >"$work/local.properties"

# The shared build lock of this machine, the same one app-skills' bounded_gradle.py takes, so no two builds overlap.
# A push build runs unattended beside the sessions' builds, so it waits longer than a release started by hand.
lock_wait=600; [[ "$mode" == latest ]] && lock_wait=2700
echo "Building $tag from $commit (waits up to $((lock_wait / 60)) minutes for the shared build lock)."
exec 9>/tmp/quran-gradle.lock
flock -w "$lock_wait" 9 || fail "The shared build lock (/tmp/quran-gradle.lock) stayed taken for $((lock_wait / 60)) minutes: another build is running. Run the job again once it is done."
(
    cd "$work"
    TATMAIN_KEYSTORE_FILE="$keystore" \
        ./gradlew :androidApp:assembleRelease --console=plain \
        -Pquran.assets.dir="$TATMAIN_ASSETS_DIR" -Pquran.assets.fontBaseUrl="$TATMAIN_ASSET_ORIGIN" 9>&-
)
# Released at once: the checks and the upload need no lock. Gradle got no copy of it (9>&- above), so its daemon cannot keep it.
exec 9>&-

apk_built="$work/androidApp/build/outputs/apk/release/androidApp-release.apk"
[[ -f "$apk_built" ]] || fail "The build finished without $apk_built"

uv run Code/CI_CD/Steps/check_apk_identity.py "$apk_built" --source "$work" --aapt2 "$TATMAIN_BUILD_TOOLS/aapt2"

# The APK must carry our release key and no other: compare the certificate with the public fingerprint.
signed_with="$("$TATMAIN_BUILD_TOOLS/apksigner" verify --print-certs "$apk_built" | sed -n 's/^Signer #1 certificate SHA-256 digest: //p')"
[[ "$signed_with" == "$TATMAIN_CERT_SHA256" ]] || fail "The APK is signed with $signed_with, not with our release key $TATMAIN_CERT_SHA256"

apk="$out/tatmain-$version.apk"
cp "$apk_built" "$apk"
(cd "$out" && sha256sum "$(basename "$apk")" >"$(basename "$apk").sha256")

if [[ "$mode" == latest ]]; then
    # One public pre-release that every push replaces, so the newest APK is always in the same place on Releases (owner, 2026-12-18).
    latest="$out/tatmain-$version-${commit:0:7}.apk"
    cp "$apk_built" "$latest"
    (cd "$out" && sha256sum "$(basename "$latest")" >"$(basename "$latest").sha256")
    printf 'A test build of Tatmain, made when %s was pushed: %s\n\nThe app is still in development. This build is replaced by the next push; numbered versions follow.\n' \
        "$commit" "$(git log -1 --format=%s "$commit")" >"$out/notes-latest.md"
    # Only a pre-release (or the draft of before) is replaced: a full release under this tag would be someone's real version.
    if previous="$(gh release view "$TATMAIN_LATEST_TAG" --repo "$TATMAIN_GITHUB_REPO" --json isDraft,isPrerelease --jq '.isDraft or .isPrerelease' 2>/dev/null)"; then
        [[ "$previous" == true ]] || fail "$TATMAIN_LATEST_TAG is a full release; only a pre-release is replaced, so it is left alone."
        gh release delete "$TATMAIN_LATEST_TAG" --repo "$TATMAIN_GITHUB_REPO" --yes
    fi
    # A published pre-release leaves its tag on the old commit (a draft has none), and a kept tag would pin the new
    # release there, so it goes too. `--cleanup-tag` fails on a draft with no tag, hence this check.
    if gh api "repos/$TATMAIN_GITHUB_REPO/git/ref/tags/$TATMAIN_LATEST_TAG" >/dev/null 2>&1; then
        gh api -X DELETE "repos/$TATMAIN_GITHUB_REPO/git/refs/tags/$TATMAIN_LATEST_TAG"
    fi
    gh release create "$TATMAIN_LATEST_TAG" --repo "$TATMAIN_GITHUB_REPO" --prerelease --latest=false --target "$commit" \
        --title "Tatmain $version, latest build (${commit:0:7})" --notes-file "$out/notes-latest.md" "$latest" "$latest.sha256"
    echo "Pre-release $TATMAIN_LATEST_TAG now holds $(basename "$latest")."
    if $has_release; then echo "$tag has its release already; raise tatmain.version for a new numbered draft."; exit 0; fi
    if ! $has_notes; then echo "$tag is new but $notes is missing at $commit: write it for the numbered draft."; exit 0; fi
fi

git show "$commit:$notes" >"$out/notes-$version.md"
gh release create "$tag" --repo "$TATMAIN_GITHUB_REPO" --draft --target "$commit" \
    --title "Tatmain $version" --notes-file "$out/notes-$version.md" "$apk" "$apk.sha256"
echo "Draft release $tag is on GitHub with $(basename "$apk"). It is not public until it is published."
