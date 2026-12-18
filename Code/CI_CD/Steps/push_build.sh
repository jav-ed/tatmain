#!/usr/bin/env bash
# What the GitHub runner on javPc runs for every push to main (.github/workflows/build_apk.yml): the signed APK of the
# pushed commit into the draft "Latest build" (Project_Manag/Docs/Release/build_A_Release.md). The key file lives
# outside git, so fnox reads it from the owner's checkout; it reaches only the release script's process.
set -euo pipefail
repo_root="$(git -C "$(dirname "$0")" rev-parse --show-toplevel)"
# shellcheck source=../Config/env.env
source "$repo_root/Code/CI_CD/Config/env.env"
[[ -f "$TATMAIN_SIGNING_CONFIG" ]] || { echo "push_build: the signing config is missing: $TATMAIN_SIGNING_CONFIG" >&2; exit 1; }
exec fnox exec -c "$TATMAIN_SIGNING_CONFIG" -- "$repo_root/Code/CI_CD/Steps/release_apk.sh" latest
