#!/usr/bin/env bash
# Makes the numbered draft public, only on the owner's word: just release-publish. It checks the draft before and the public files after.
# Light work, so it may run on any machine that has the paths of the tools.
set -euo pipefail
cd "$(git -C "$(dirname "$0")" rev-parse --show-toplevel)"
# shellcheck source=../Lib/release.sh
source Code/CI_CD/Lib/release.sh

version="$(sed -n 's/^tatmain.version=//p' gradle.properties)"
Code/CI_CD/Steps/verify_release.sh draft
gh release edit "v$version" --repo "$TATMAIN_GITHUB_REPO" --draft=false --prerelease=false --latest
Code/CI_CD/Steps/verify_release.sh latest
echo "Tatmain $version is public: https://github.com/$TATMAIN_GITHUB_REPO/releases/tag/v$version"
