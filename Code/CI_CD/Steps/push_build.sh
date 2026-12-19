#!/usr/bin/env bash
# The GitHub runner on javPc replaces the public latest-build pre-release on each successful main build.
# Numbered releases stay in draft until published. See Project_Manag/Docs/Release/build_A_Release.md.
# fnox reads the signing key outside git and passes it only to the release script.
set -euo pipefail
repo_root="$(git -C "$(dirname "$0")" rev-parse --show-toplevel)"
# shellcheck source=../Config/env.env
source "$repo_root/Code/CI_CD/Config/env.env"
[[ -f "$TATMAIN_SIGNING_CONFIG" ]] || { echo "push_build: the signing config is missing: $TATMAIN_SIGNING_CONFIG" >&2; exit 1; }
exec fnox exec -c "$TATMAIN_SIGNING_CONFIG" -- "$repo_root/Code/CI_CD/Steps/release_apk.sh" latest
