# Security remediation closure test report

2026-12-10 KST. Build validation ran on macOS 26.5.1 arm64, Apple M4 Pro, Homebrew JDK 17.0.19, Gradle 9.9.3, AGP 9.3.3, Kotlin 2.4.21, Android SDK/Build Tools 36, NDK 27.3.13750724 and CMake 3.22.1. The 9.5.1 build was not rerun.

## Previous execution blockers

| Operation | Previous result and classification | Resolution |
|---|---|---|
| Gradle distribution download | `./gradlew --version`, `UnknownHostException: services.gradle.org`. Network restriction. | Downloaded the official 9.9.3 ZIP in a scoped command. Verified its publisher SHA-256 and seeded a clean project-only wrapper cache. `./gradlew --version` succeeded with the matching verified JAR. |
| JVM loopback and mock TLS | `java.net.SocketException: Operation not permitted` at `ServerSocket.bind`. Sandbox restriction. | Scoped local build/test command permitted loopback. All five mock pools and TLS issuer/hostname and reconnect tests passed. |
| Android APK build | `FileLockContentionHandler` failed to initialize because a socket could not open. Sandbox restriction, upstream build blocked. | A scoped Gradle run used clean caches. Subsequent offline strict build assembled debug and unsigned release APKs. |
| Emulator/ADB | `adb start-server` could not install its listener, `Operation not permitted`. Sandbox restriction. | Scoped local ADB port 5044 and separate Android API 35 ARM64 AVD. No physical devices used. |
| OSV and KEV | DNS failures for the OSV endpoint. Network restriction. Vendor advisory pages remained separately readable. | Scoped fetch for public package coordinates and KEV. OSV reported 117 Maven coordinates plus the upstream commit and zero matches. KEV snapshot 2026.12.08 contained 1,815 entries. The reviewed Gradle example advisories had no assigned CVE and no Gradle product matched the catalog. This is scoped to the checked identifiers and vendor records. |

## Regression and security evidence

| Check | Result |
|---|---|
| Existing 239 | 194 SHA-256d vectors, 32 Scrypt vectors and 13 JVM cases passed. JVM includes five local synthetic TLS integrations, rejection of wrong host and untrusted issuer, and reconnect. |
| Added eight | Four JVM security tests and four Python packaging tests passed. Coverage includes JNI null/size/nonce bounds, strict UTF-8 and deadline, 2,000 seeded parser cases, the allowlist and file link checks. |
| Host sanitizers | ASan/UBSan on 226 native correctness vectors and 8,000 deterministic boundary cases, seed 2402 and 0–113 bytes. No failures were observed. |
| Coverage-guided fuzzing | NDK libFuzzer and UBSan ran 5,000 iterations in 1 second on Android ARM64, seed 2402 and eight fixed 1–113 byte starting samples. The run ended at `cov: 74` and `ft: 192`, with no sanitizer failure. These are libFuzzer instrumentation counters. Coverage-guided testing of the Kotlin parser and JNI boundary was NOT TESTED. |
| Android functional | Android 15 / API 35 ARM64 ran offline BCH and DOGE bench profiles. Lifecycle, timing, output arithmetic and file-picker export were exercised with debug test APKs. Initial DOGE UI lookup failed before a benchmark result, then the harness used exact enabled controls from a fresh hierarchy. |
| Android instrumented security | Rejected a start without consent and synthetic full and partial obscuration flags. Checked invalid JNI header size and nonce range, plus one valid Scrypt boundary. The Android TLS client subscribed, authorized, received work and submitted a synthetic share through an isolated loopback fixture. |
| Native and APK properties | NDK library and CLI are AArch64. Checked ABI, `dev.armine`, version 0.2.0/3, min 29 and target 36, permissions and merged manifest, release non-debuggability and 16 KiB ZIP/ELF alignment. Debug signatures apply to test builds. |
| Dependency verification | 600 artifacts, including host-specific AAPT2 classifiers, verified before installing metadata. Publisher SHA-256 matched 239 artifacts. Another 361 matched a separately retrieved artifact from its publisher over TLS. Strict verification rejected an intentionally wrong Kotlin stdlib digest in a separate copy. |
| Supply chain | [OSV evidence](../research/osv-security-closure.json), [CISA KEV](https://github.com/cisagov/kev-data), pinned PrimoLab source, original notices, matching Gradle JAR/ZIP hashes and immutable GitHub Actions pins. Hosted Actions run NOT TESTED. |
| Signing | BLOCKED pending maintainer key and direct password entry in a local terminal. Debug and synthetic instrumentation identities were isolated. No release certificate fingerprint was generated. |

## Reproduction commands

```sh
PYTHON_BIN=python3.12 scripts/test-native.sh
python3.12 -m unittest discover -s tests -p test_release_packaging.py
./gradlew --version
cmake -S app/src/main/cpp -B build/host-native -DCMAKE_BUILD_TYPE=Release
cmake --build build/host-native
./gradlew --offline --no-daemon --dependency-verification strict \
  :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease :app:inventory \
  -ParmineHostLibrary="$PWD/build/host-native"
scripts/build-cli.sh
scripts/verify-apks.sh
python3.12 scripts/emulator_smoke.py --serial emulator-5554 --coin DOGE --export \
  --apk app/build/outputs/apk/debug/app-debug.apk --output out/emulator-doge
python3.12 scripts/package-local.py
```

Use the approved Maven repositories to populate an empty Gradle home before using `--offline`. Keep the checked-in verification metadata and strict mode. The Android native security harness is `tests/native_fuzz.cpp` and was built with NDK Clang `-fsanitize=fuzzer,undefined -fno-sanitize-coverage=stack-depth`. The deterministic host driver uses `-DARMINE_STANDALONE_FUZZ -fsanitize=address,undefined`. No published or live mining pool was used. Physical thermal behavior, live shares, actual payouts and sustained smartphone performance remain NOT TESTED.

[Closure status](VULNERABILITY_REPORT.md) · [Control matrix](SECURITY_CONTROL_MATRIX.md) · [Maintainer signing](../RELEASE_CHECKLIST.md)
