#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
: "${sdk:?Set ANDROID_HOME to the Android SDK}"
tools="$sdk/build-tools/36.0.0"
ndk="$sdk/ndk/27.3.13750724/toolchains/llvm/prebuilt"
readelf=("$ndk"/*/bin/llvm-readelf)
debug=app/build/outputs/apk/debug/app-debug.apk
release=app/build/outputs/apk/release/app-release-unsigned.apk
work_dir=$(mktemp -d)
trap 'rm -f "$work_dir/libarmine.so"; rmdir "$work_dir"' EXIT

for apk in "$debug" "$release"; do
    "$tools/zipalign" -c -P 16 4 "$apk"
    metadata=$("$tools/aapt" dump badging "$apk")
    [[ "$metadata" == *"package: name='dev.armine' versionCode='3' versionName='0.2.0'"* ]]
    [[ "$metadata" == *"sdkVersion:'29'"* && "$metadata" == *"targetSdkVersion:'36'"* ]]
    [[ "$metadata" == *"native-code: 'arm64-v8a'"* ]]
    permissions=$("$tools/aapt" dump permissions "$apk" | awk -F"'" '/^uses-permission:/ {print $2}' | LC_ALL=C sort)
    [[ "$permissions" == $'android.permission.ACCESS_NETWORK_STATE\nandroid.permission.INTERNET' ]]
    manifest=$("$tools/aapt" dump xmltree "$apk" AndroidManifest.xml)
    [[ "$(awk '/E: (activity|activity-alias|service|receiver|provider) / { print $2 }' <<< "$manifest")" == activity ]]
    [[ "$manifest" == *'="dev.armine.MainActivity"'* ]]
    [[ "$manifest" == *'android:allowBackup(0x01010280)=(type 0x12)0x0'* ]]
    [[ "$manifest" == *'android:usesCleartextTraffic(0x010104ec)=(type 0x12)0x0'* ]]
    if [[ "$apk" == "$release" && "$manifest" == *'android:debuggable'* ]]; then
        [[ "$manifest" == *'android:debuggable(0x0101000f)=(type 0x12)0x0'* ]]
    fi
    [[ "$(unzip -Z1 "$apk" | awk '/^lib\//')" == 'lib/arm64-v8a/libarmine.so' ]]
    for legal in LICENSE NOTICE THIRD_PARTY_NOTICES.md licenses/*.txt; do
        unzip -p "$apk" "assets/$legal" | cmp - "$legal"
    done
    unzip -p "$apk" lib/arm64-v8a/libarmine.so > "$work_dir/libarmine.so"
    "${readelf[0]}" -h "$work_dir/libarmine.so" | awk '/Machine:/ { ok = $2 == "AArch64" } END { exit !ok }'
    "${readelf[0]}" -lW "$work_dir/libarmine.so" | awk '$1 == "LOAD" { n++; if ($NF != "0x4000") bad = 1 } END { exit !n || bad }'
    printf 'PASS %s version, ARM64, API 29/36, permissions, ZIP and ELF alignment, license assets\n' "$apk"
done
"$tools/apksigner" verify --verbose "$debug"
