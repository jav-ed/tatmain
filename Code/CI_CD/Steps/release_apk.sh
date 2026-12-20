#!/usr/bin/env bash
# Builds the signed release APK of the pushed main and puts it, with its SHA-256, into a DRAFT GitHub release.
# A draft is seen by nobody; publishing it is a separate step on the owner's word
# (Project_Manag/Docs/Release/build_A_Release.md). Run it with the key from fnox:
#   fnox exec -c Code/Secrets/app_signing.toml -- Code/CI_CD/Steps/release_apk.sh
# or `just release-apk`.
# `release_apk.sh latest` runs through push_build.sh on javPc. It replaces the public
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

# A queued run must build the commit that triggered it, even if main has moved.
if [[ "$mode" == latest ]]; then
    [[ "${GITHUB_REF:-}" == refs/heads/main ]] || fail "Development APKs require a main workflow run."
    commit="$(git rev-parse HEAD)"
    [[ "$commit" == "${GITHUB_SHA:-}" ]] || fail "Workflow commit ${GITHUB_SHA:-missing} differs from checkout $commit."
else
    git fetch --quiet origin main
    commit="$(git rev-parse origin/main)"
fi
version="$(git show "$commit:gradle.properties" | sed -n 's/^tatmain.version=//p')"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || fail "gradle.properties at $commit has no tatmain.version=major.minor.patch"
tag="v$version"
notes="Project_Manag/Docs/Release/Notes/$version.md"
has_notes=false; git cat-file -e "$commit:$notes" 2>/dev/null && has_notes=true
# A failed lookup must stop the build. Missing, private and public versions have different upgrade paths.
releases="$(gh api "repos/$TATMAIN_GITHUB_REPO/releases?per_page=100" --paginate \
    --jq '.[] | [.tag_name,.draft,.prerelease,.name] | @tsv')"
has_release=false
published=false
while IFS=$'\t' read -r existing draft prerelease title; do
    if [[ "$existing" == "$tag" ]]; then
        has_release=true
        [[ "$draft" == true ]] || published=true
    elif [[ "$mode" == latest && "$existing" == "$TATMAIN_LATEST_TAG" ]]; then
        [[ "$draft" == true || "$prerelease" == true ]] || fail "$existing is a full release. Leaving it alone."
        if [[ "$title" =~ -dev\.([0-9]+) ]]; then
            previous_build="${BASH_REMATCH[1]}"
        fi
    fi
done <<<"$releases"
if [[ "$mode" == latest ]]; then
    preview_args=(--dev-build "${GITHUB_RUN_NUMBER:?Missing APK workflow run number}")
    if $published; then preview_args+=(--after-release); fi
    preview="$(uv run Code/CI_CD/Steps/apk_version.py "$version" "${preview_args[@]}")"
    (( GITHUB_RUN_NUMBER >= ${previous_build:-0} )) || fail "Run $GITHUB_RUN_NUMBER cannot replace newer build $previous_build."
fi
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
build_apk() {
    local destination="$1"
    shift
    local gradle_args=()
    if (( $# )); then
        gradle_args=("-Ptatmain.version=${preview%-dev.*}" "-Ptatmain.devBuild=$GITHUB_RUN_NUMBER")
    fi
    (
        cd "$work"
        TATMAIN_KEYSTORE_FILE="$keystore" \
            ./gradlew :androidApp:assembleRelease --console=plain "${gradle_args[@]}" \
            -Pquran.assets.dir="$TATMAIN_ASSETS_DIR" -Pquran.assets.fontBaseUrl="$TATMAIN_ASSET_ORIGIN" 9>&-
    )
    local built="$work/androidApp/build/outputs/apk/release/androidApp-release.apk"
    [[ -f "$built" ]] || fail "The build finished without $built"
    uv run Code/CI_CD/Steps/check_apk_identity.py "$built" --source "$work" --aapt2 "$TATMAIN_BUILD_TOOLS/aapt2" "$@"

    local signed_with
    signed_with="$("$TATMAIN_BUILD_TOOLS/apksigner" verify --print-certs "$built" | sed -n 's/^Signer #[0-9]* certificate SHA-256 digest: //p')"
    [[ "$signed_with" == "$TATMAIN_CERT_SHA256" ]] || fail "Unexpected signing certificate(s) for $destination: $signed_with"
    cp "$built" "$out/$destination"
    (cd "$out" && sha256sum "$destination" >"$destination.sha256")
}

# Preserve the preview before the numbered build writes to the same Gradle output.
if [[ "$mode" == latest ]]; then
    latest="$out/tatmain-$preview-${commit:0:7}.apk"
    build_apk "${latest##*/}" "${preview_args[@]}"
fi
apk="$out/tatmain-$version.apk"
if ! $has_release && $has_notes; then build_apk "${apk##*/}"; fi
exec 9>&-

if [[ "$mode" == latest ]]; then
    printf 'Development build %s from %s.\n\n%s\n\nThe next successful development build replaces this download.\n' \
        "$preview" "$commit" "$(git log -1 --format=%s "$commit")" >"$out/notes-latest.md"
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
        --title "Tatmain $preview, latest build (${commit:0:7})" --notes-file "$out/notes-latest.md" "$latest" "$latest.sha256"
    echo "Pre-release $TATMAIN_LATEST_TAG now holds $(basename "$latest")."
    if $has_release; then echo "$tag has its release already; raise tatmain.version for a new numbered draft."; exit 0; fi
    if ! $has_notes; then echo "$tag is new but $notes is missing at $commit: write it for the numbered draft."; exit 0; fi
fi

git show "$commit:$notes" >"$out/notes-$version.md"
gh release create "$tag" --repo "$TATMAIN_GITHUB_REPO" --draft --target "$commit" \
    --title "Tatmain $version" --notes-file "$out/notes-$version.md" "$apk" "$apk.sha256"
echo "Draft release $tag is on GitHub with $(basename "$apk"). It is not public until it is published."
