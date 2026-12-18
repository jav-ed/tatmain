#!/usr/bin/env bash
set -euo pipefail
code="$(dirname "$0")"
edge="$1"
work="$2"
ndk="$3/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android26-clang++"
[[ "$(git -C "$edge" rev-parse HEAD)" == d40ca5f430ce320e8845af35f4c353c75a71461e ]] || { echo "Wrong EdgeVDB revision" >&2; exit 1; }
args=(-std=c++17 -O3 -ffunction-sections -fdata-sections -Wl,--gc-sections -I"$edge/core/src" -I"$edge/core/vendor" "$code/edge.cpp" "$edge/core/src/hnsw_index.cpp")
g++ "${args[@]}" -o "$work/Edge/edge"
"$ndk" "${args[@]}" -static-libstdc++ -llog -o "$work/Edge/android-edge"
"$ndk" -std=c++17 -O3 -static-libstdc++ -I"$work/headers" "$code/inference.cpp" \
    -L"$work/jni/arm64-v8a" -lonnxruntime -o "$work/inference"
g++ -std=c++17 -O3 -shared -fPIC -I"$edge/core/src" -I"$edge/core/vendor" \
    "$code/reference_index.cpp" "$edge/core/src/hnsw_index.cpp" "$edge/core/src/chunk_store.cpp" \
    -Wl,-z,defs -o "$work/reference_index.so"
