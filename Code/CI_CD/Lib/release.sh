# Shared by the scripts in Steps: the values of the release, the paths of this machine and the rule which machine builds.
# Source it from the repository root, after `set -euo pipefail`.

fail() { echo "$(basename "$0"): $*" >&2; exit 1; }

# shellcheck source=../Config/env.env
source Code/CI_CD/Config/env.env

machine="$(hostname)"
machine_file="Code/CI_CD/Config/Machines/$machine.env"
[[ -f "$machine_file" ]] || fail "This machine, '$machine', has no paths for the release tools. Add $machine_file, like the others beside it."
# shellcheck source=/dev/null
source "$machine_file"
for name in TATMAIN_ASSETS_DIR TATMAIN_BUILD_TOOLS TATMAIN_ANDROID_SDK TATMAIN_JAVA_HOME; do
    [[ -n "${!name:-}" ]] || fail "$machine_file does not set $name."
    [[ -d "${!name}" ]] || fail "$name of $machine_file is no folder: ${!name}"
done
[[ -x "$TATMAIN_BUILD_TOOLS/apksigner" ]] || fail "apksigner is missing in $TATMAIN_BUILD_TOOLS"
export JAVA_HOME="$TATMAIN_JAVA_HOME" PATH="$TATMAIN_JAVA_HOME/bin:$PATH"

# Builds run on one machine only. Checking and publishing a finished APK is light and may run anywhere.
require_build_machine() {
    [[ "$machine" == "$TATMAIN_BUILD_MACHINE" ]] ||
        fail "Tatmain is built on '$TATMAIN_BUILD_MACHINE', this is '$machine'. Nothing was started. Build there, or change TATMAIN_BUILD_MACHINE in Code/CI_CD/Config/env.env if the owner moved the builds."
}

# The key comes only from fnox; a missing one stops here with the way to get it.
require_signing_key() {
    local name
    for name in TATMAIN_KEYSTORE_B64 TATMAIN_KEYSTORE_PASSWORD TATMAIN_KEY_ALIAS; do
        [[ -n "${!name:-}" ]] || fail "$name is not set. Start it with just, which reads the key from Code/Secrets/app_signing.toml through fnox."
    done
}

# Decodes the key into a file for one build. The caller deletes it (trap) when the build is over.
write_keystore() {
    chmod 600 "$1"
    printf '%s' "$TATMAIN_KEYSTORE_B64" | base64 -d >"$1"
}

# 'published' when the numbered release is public, 'draft' or 'none' otherwise. A failed lookup stops: the three have different upgrade paths.
release_state() {
    local found
    found="$(gh api "repos/$TATMAIN_GITHUB_REPO/releases?per_page=100" --paginate --jq ".[] | select(.tag_name == \"$1\") | if .draft then \"draft\" else \"published\" end")"
    echo "${found:-none}"
}

# Sets dev_args for apk_version.py and check_apk_identity.py. The number of a test build is the number of commits up to it, so it grows by itself and
# needs no counter on a server. Once a version is public, test builds count towards the next patch.
plan_dev_build() {
    local commit="$1" version="$2"
    dev_build="$(git rev-list --count "$commit")"
    dev_args=(--dev-build "$dev_build")
    if [[ "$(release_state "v$version")" == published ]]; then dev_args+=(--after-release); fi
    preview="$(uv run Code/CI_CD/Steps/apk_version.py "$version" "${dev_args[@]}")"
}

check_signature() {
    local signers
    signers="$("$TATMAIN_BUILD_TOOLS/apksigner" verify --print-certs "$1" | sed -n 's/^Signer #[0-9]* certificate SHA-256 digest: //p')"
    [[ "$signers" == "$TATMAIN_CERT_SHA256" ]] || fail "$1 is signed with an unexpected certificate: ${signers:-none}"
}
