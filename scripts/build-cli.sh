#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
: "${sdk:?Set ANDROID_HOME to the Android SDK}"
ndk="$sdk/ndk/27.3.13750724"
cmake="$sdk/cmake/3.22.1/bin/cmake"
strip=("$ndk"/*/llvm/prebuilt/*/bin/llvm-strip)
"$cmake" -S app/src/main/cpp -B build/cli -G Ninja \
    -DCMAKE_MAKE_PROGRAM="$sdk/cmake/3.22.1/bin/ninja" \
    -DCMAKE_BUILD_TYPE=RelWithDebInfo -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-29
"$cmake" --build build/cli --target armine-cli
"${strip[0]}" --strip-unneeded -o build/cli/armine-cli-android-arm64 build/cli/armine-cli
