#!/usr/bin/env bash
# Check the numbered APK against its reviewed checkout without a device or signing key.
set -euo pipefail

root="$(git -C "$(dirname "$0")" rev-parse --show-toplevel)"
cd "$root"
# shellcheck source=../Config/env.env
source Code/CI_CD/Config/env.env

fail() { echo "verify_release: $*" >&2; exit 1; }
version="$(sed -n 's/^tatmain.version=//p' gradle.properties)"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || fail "Invalid tatmain.version in gradle.properties: $version"
tag="v$version"
apk="tatmain-$version.apk"
repo="$TATMAIN_GITHUB_REPO"
commit="$(git rev-parse HEAD)"
git diff --quiet HEAD -- gradle.properties Project_Manag/Docs/Setup/App_Skills/app_skills.toml Code/CI_CD || fail "Release inputs differ from $commit."

case "${1:-}" in
    draft)
        target="$(gh release view "$tag" -R "$repo" --json isDraft,isPrerelease,targetCommitish --jq 'select(.isDraft and (.isPrerelease | not)) | .targetCommitish')"
        [[ "$target" == "$commit" ]] || fail "Expected a numbered draft for $commit, found target '$target' for $tag."
        ;;
    latest)
        latest="$(gh api "repos/$repo/releases/latest" --jq '.tag_name')"
        [[ "$latest" == "$tag" ]] || fail "GitHub Latest is $latest, expected $tag."
        target="$(gh api "repos/$repo/commits/$tag" --jq '.sha')"
        [[ "$target" == "$commit" ]] || fail "$tag points to $target, expected $commit."
        ;;
    *) fail "Use draft before publication or latest after publication." ;;
esac

dir="$(mktemp -d)"
trap 'rm -r -- "$dir"' EXIT
gh release download "$tag" -R "$repo" --pattern "$apk" --pattern "$apk.sha256" --dir "$dir"
digest="$(sha256sum "$dir/$apk" | cut -d' ' -f1)"
cmp <(printf '%s  %s\n' "$digest" "$apk") "$dir/$apk.sha256" || fail "Checksum or filename mismatch for $apk."
signers="$("$TATMAIN_BUILD_TOOLS/apksigner" verify --print-certs "$dir/$apk" | sed -n 's/^Signer #[0-9]* certificate SHA-256 digest: //p')"
[[ "$signers" == "$TATMAIN_CERT_SHA256" ]] || fail "$apk has unexpected signing certificate(s): $signers"
uv run Code/CI_CD/Steps/check_apk_identity.py "$dir/$apk" --source "$root" --aapt2 "$TATMAIN_BUILD_TOOLS/aapt2"
printf 'Verified %s for %s (%s)\n' "$apk" "$commit" "$digest"
