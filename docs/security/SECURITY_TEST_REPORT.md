# Security remediation closure test report

## Final post-signing validation

On 2026-12-30 KST, the signed APK DEX, CycloneDX SBOM and all 82 corresponding source entries matched build commit `6a1af4d3163f2296ea2fd91833fd6029961255f5`. The APK ZIP entries, including executable code, native objects, Manifest and resources, matched the verified unsigned input byte for byte. Android Build Tools 36.0.0 verified APK Signature Scheme v3 for min API 29. AAPT verified `dev.armine`, version `0.2.0`, code `3`, target API 36, ARM64 ABI and release Manifest controls. ZIP alignment and all three AArch64 ELF LOAD segments met 16 KiB alignment.

The RSA 3072 release certificate SHA-256 is `efcf8369727ab840342c25d13df170442a69f78b13f47cb81630473086b640c3`. It differs from the previous ARMine debug certificate. The emulator verified APK SHA-256 `93e3fa8b945e8f4d2efa0cfd9be8a99e858727349ae568ae8c40ba4e1d7a7e7f`, which matches the staged release APK. Gitleaks 8.30.1 reported zero findings in the extracted corresponding source, local publication Git history and release asset set. All four payload checksums in the public `SHA256SUMS` passed. The 600 published dependency digests and CycloneDX runtime entries matched the established evidence.

The signed APK installed and opened on a separate Android 15 / API 35 ARM64 AVD with four vCPUs and 4096 MiB RAM on an Apple M4 Pro. The UI disabled Start before consent and showed positive hashrates on the completed 15-second offline Smoke profiles.

| Signed APK profile | Algorithm | Mean |
|---|---|---:|
| BCH | SHA-256d | 24,922,078 H/s |
| DOGE | Scrypt | 7,987 H/s |

Manual Stop, simulated Android SEVERE thermal stop, fresh consent after a stop and Home navigation stop passed. A transient BCH UI idle warning recovered during the test. The application version and build sources were unchanged, so the earlier 239 functional and eight security tests remain applicable. GitHub-hosted CI, physical performance and safety, live accepted shares and payouts remain NOT TESTED.

On 2026-12-30 UTC, OSV returned zero matches for the 117 audited Maven coordinates and the pinned PrimoLab commit. The CISA KEV snapshot 2026.12.29 contained 1,874 entries, with no match among the CVE IDs reviewed. PrimoLab's advisory page listed no published advisories. Bouncy Castle 1.87 is outside the published affected versions for CVE-2026-8763. [CISA KEV](https://github.com/cisagov/kev-data) · [PrimoLab advisories](https://github.com/PrimoLab/primo-arm-miner/security/advisories) · [Bouncy Castle release notes](https://www.bouncycastle.org/download/bouncy-castle-java/)

Gradle 9.9.3 remains in the affected version ranges for GHSA-586q-8676-p43g and GHSA-882j-w269-vr32. ARMine uses Groovy build scripts and has neither precompiled Kotlin DSL script plugins nor `includeModule` filters. Gradle 9.9.4 also replaces vulnerable bundled Commons Codec, MINA SSHD and dd-plist versions. The publisher-verified 9.9.3 ZIP contained those legacy build-tool libraries. The reviewed build uses HTTPS artifact repositories and has no SSH/SFTP server, Xcode generation tasks or Commons Codec BLAKE3 use. The signed APK contains Kotlin runtime and the ARMine AArch64 native library. These build-tool exposures remain relevant if the distribution is used for other workflows. The audited ARMine release scope had no newly identified publication blocker. [Kotlin DSL advisory](https://github.com/gradle/gradle/security/advisories/GHSA-586q-8676-p43g) · [Repository filter advisory](https://github.com/gradle/gradle/security/advisories/GHSA-882j-w269-vr32) · [Bundled dependency fixes](https://docs.gradle.org/9.9.4/release-notes.html)

## Established build validation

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
| Signing | PASS. Maintainer APK Signature Scheme v3, RSA 3072, exact signed payload, separate emulator execution and release asset checksum validation. |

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
