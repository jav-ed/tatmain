#!/bin/bash
set -eu
cd "$(dirname "$0")"
exec ../../../../gradlew -p "$PWD" --max-workers=4 -Dorg.gradle.jvmargs=-Xmx4g --console=plain "$@"
