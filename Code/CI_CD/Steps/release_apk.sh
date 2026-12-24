#!/usr/bin/env bash
# Builds one signed APK of the pushed main and puts it, with its SHA-256, on GitHub (Project_Manag/Docs/Release/build_A_Release.md):
#   just release-apk   the numbered version as a DRAFT that nobody sees; publishing is a step of its own
#   just test-apk      the public pre-release "Latest build" for testers, replaced each time
# Nothing starts it by itself, and it runs on the building machine only (Lib/release.sh; owner, 2026-12-24).
set -euo pipefail
cd "$(git -C "$(dirname "$0")" rev-parse --show-toplevel)"
repo_root="$PWD"
# shellcheck source=../Lib/release.sh
source Code/CI_CD/Lib/release.sh

mode="${1:-}"
[[ "$mode" == release || "$mode" == test ]] || fail "Say what to build: release or test, not '$mode'."
require_build_machine
require_signing_key
gh auth status >/dev/null 2>&1 || fail "gh is not signed in to GitHub."

# Always main as GitHub has it, never the working tree, so a release is always the public code.
git fetch --quiet origin main
commit="$(git rev-parse origin/main)"
version="$(git show "$commit:gradle.properties" | sed -n 's/^tatmain.version=//p')"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || fail "gradle.properties at $commit has no tatmain.version=major.minor.patch"

gradle_args=()
dev_args=()
if [[ "$mode" == release ]]; then
    tag="v$version"
    title="Tatmain $version"
    apk="tatmain-$version.apk"
    notes="Project_Manag/Docs/Release/Notes/$version.md"
    git cat-file -e "$commit:$notes" 2>/dev/null || fail "No release notes for $version at $commit: write $notes, commit and push it first."
    state="$(release_state "$tag")"
    [[ "$state" == none ]] || fail "$tag exists already on GitHub ($state). Raise tatmain.version in gradle.properties for a new release."
else
    plan_dev_build "$commit" "$version"
    tag="$TATMAIN_LATEST_TAG"
    title="Tatmain $preview, latest build (${commit:0:7})"
    apk="tatmain-$preview-${commit:0:7}.apk"
    gradle_args=("-Ptatmain.version=${preview%-dev.*}" "-Ptatmain.devBuild=$dev_build")
    # A full release under this tag would be someone's real version, so only a pre-release (or its draft) is replaced.
    previous="$(gh api "repos/$TATMAIN_GITHUB_REPO/releases?per_page=100" --paginate \
        --jq ".[] | select(.tag_name == \"$tag\") | if .draft or .prerelease then \"replaceable\" else \"full\" end")"
    [[ "$previous" != full ]] || fail "$tag is a full release. It is left alone."
fi

work="$repo_root/Scratch/Release/$mode-$version-${commit:0:7}"
out="$repo_root/Scratch/Release/Out"
[[ ! -e "$work" ]] || fail "$work exists from an earlier run: remove it with git worktree remove --force $work"
mkdir -p "$out"
keystore="$(mktemp --suffix=.p12)"
cleanup() { rm -f "$keystore"; git -C "$repo_root" worktree remove --force "$work" 2>/dev/null || true; }
trap cleanup EXIT
write_keystore "$keystore"

git worktree add --quiet --detach "$work" "$commit"
printf 'sdk.dir=%s\n' "$TATMAIN_ANDROID_SDK" >"$work/local.properties"

# The shared build lock of this machine, the same one app-skills' bounded_gradle.py takes, so no two builds overlap.
echo "Building $title from $commit on $machine (waits up to 10 minutes for the shared build lock)."
exec 9>/tmp/quran-gradle.lock
flock -w 600 9 || fail "The shared build lock (/tmp/quran-gradle.lock) stayed taken for 10 minutes: another build is running. Try again once it is done."
# No daemon and no configuration cache: neither may keep the password of the key after this build.
(
    cd "$work"
    TATMAIN_KEYSTORE_FILE="$keystore" ./gradlew :androidApp:assembleRelease --console=plain --no-daemon --no-configuration-cache "${gradle_args[@]}" \
        -Pquran.assets.dir="$TATMAIN_ASSETS_DIR" -Pquran.assets.fontBaseUrl="$TATMAIN_ASSET_ORIGIN" 9>&-
)
exec 9>&-

built="$work/androidApp/build/outputs/apk/release/androidApp-release.apk"
[[ -f "$built" ]] || fail "The build finished without $built"
uv run Code/CI_CD/Steps/check_apk_identity.py "$built" --source "$work" --aapt2 "$TATMAIN_BUILD_TOOLS/aapt2" "${dev_args[@]}"
check_signature "$built"
cp "$built" "$out/$apk"
(cd "$out" && sha256sum "$apk" >"$apk.sha256")

if [[ "$mode" == release ]]; then
    git show "$commit:$notes" >"$out/notes.md"
    gh release create "$tag" --repo "$TATMAIN_GITHUB_REPO" --draft --target "$commit" --title "$title" --notes-file "$out/notes.md" "$out/$apk" "$out/$apk.sha256"
    echo "Draft release $tag is on GitHub with $apk. Nobody sees it until: just release-publish"
    exit 0
fi

printf 'Development build %s from %s.\n\n%s\n\nThe next development build replaces this download.\n' "$preview" "$commit" "$(git log -1 --format=%s "$commit")" >"$out/notes.md"
[[ -z "$previous" ]] || gh release delete "$tag" --repo "$TATMAIN_GITHUB_REPO" --yes
# A published pre-release leaves its tag on the old commit, and a kept tag would pin the new one there.
if gh api "repos/$TATMAIN_GITHUB_REPO/git/ref/tags/$tag" >/dev/null 2>&1; then gh api -X DELETE "repos/$TATMAIN_GITHUB_REPO/git/refs/tags/$tag"; fi
gh release create "$tag" --repo "$TATMAIN_GITHUB_REPO" --prerelease --latest=false --target "$commit" --title "$title" --notes-file "$out/notes.md" "$out/$apk" "$out/$apk.sha256"
echo "The public test version $tag now holds $apk."
