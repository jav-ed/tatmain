#!/usr/bin/env bash
set -euo pipefail
ll=$1
work=$2
ndk=$3
[[ "$(git -C "$ll" rev-parse HEAD)" == 0f8f3d7b93ffb4db5b0ab5b159fe94b13d6593c9 ]] || { echo "Wrong llama.cpp revision" >&2; exit 1; }
cmake -G Ninja -S "$ll" -B "$work/arm" -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-28 -DANDROID_STL=c++_static -DCMAKE_BUILD_TYPE=Release \
    -DBUILD_SHARED_LIBS=OFF -DGGML_NATIVE=OFF -DGGML_OPENMP=OFF -DGGML_LLAMAFILE=OFF \
    -DGGML_CPU_ARM_ARCH=armv8.2-a+dotprod -DLLAMA_BUILD_COMMON=OFF -DLLAMA_BUILD_TOOLS=OFF \
    -DLLAMA_BUILD_TESTS=OFF -DLLAMA_BUILD_EXAMPLES=OFF -DLLAMA_BUILD_SERVER=OFF
cmake --build "$work/arm" --target llama -j 5
"$ndk/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android28-clang++" -std=c++17 -O3 -static-libstdc++ -s \
    -I"$ll/include" -I"$ll/ggml/include" "$(dirname "$0")/terms.cpp" -Wl,--start-group \
    "$work/arm/src/libllama.a" "$work/arm/ggml/src/"libggml*.a -Wl,--end-group -llog -ldl -o "$work/terms"
