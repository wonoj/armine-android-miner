# ARMine v0.2.0 final verification

## Current hardened candidate

On 2026-12-10 KST, the Gradle 9.9.3 build and all 239 existing tests plus eight security tests passed. Android ARM64 runtime checks included BCH and DOGE, consent, foreground and thermal stopping, file-picker export and a test-only TLS loopback. Release signing remains BLOCKED. Physical Android behavior and live share acceptance and payouts remain NOT TESTED. [Security closure and commands](security/SECURITY_TEST_REPORT.md) · [Current readiness](RELEASE_CHECKLIST.md)

## Historical baseline evidence

2026-12-09 KST. **Software Implementation Readiness PASS. Production Readiness FAIL. Experimental GitHub Release Readiness FAIL, with maintainer APK signing BLOCKED.** Physical smartphone, live mining and payout checks are outside the experimental release gate.

## Test summary

| Check | Status | Evidence |
|---|---|---|
| SHA-256d | PASS | 194 independent hash and nonce-scanner vectors across portable, NEON and SHA2 paths. |
| Scrypt | PASS | 32 independent hash and nonce-scanner vectors, sanitizer test execution and Android ARM64 BlockMix CLI self-test. |
| JVM | PASS | 13 run, zero failures, zero skipped. Includes all five mock pool profiles, TLS issuer and hostname rejection, reconnect, protocol limits, safety policy and worker shutdown. |
| Total existing checks | **PASS** | **239 / 239**. Emulator regression, package checks and lint are additional. |
| Android native and package build | PASS | `dev.armine` versionName 0.2.0 / versionCode 3, API 29 minimum / 36 target, arm64-v8a only, 16 KiB ZIP and ELF alignment, debug signature and byte-matched legal assets. |
| Lint | PASS with warnings | 0 errors, 35 warnings. 34 `SetTextI18n` warnings and 1 Android Gradle Plugin version advisory. Gradle emitted deprecation notices. |
| APK release signing | **BLOCKED** | Disposable signing rehearsal verified APK v3 and alignment. A maintainer key was unavailable. The rehearsal key and APK were discarded. |
| Local CI validation | PASS | actionlint 1.7.12, wrapper hash, native and Gradle commands, APK and CLI checks, repack and checksum verification. Hosted execution is NOT TESTED. |
| Physical compatibility, thermal behavior and performance | NOT TESTED | Step 6 excluded. No physical-device testing or power measurement was performed. |
| Real pool authorization, accepted shares, DOGE auxiliary credit and payouts | NOT TESTED | Final pool tests used loopback TLS only. Historical public probes ended at subscription. [Pool evidence](FEASIBILITY.md) |
| KRW listings | PASS | Upbit and Bithumb each returned all five coins on 2026-12-09 14:22 KST. Deposit availability remains unverified. [API snapshot](research/korean-krw-final-2026-12-09.json) |

## Android ARM64 emulator and CLI

Apple M4 Pro host. Android Emulator 37.3.10.0, Android 15 Google APIs API 35 r9, ABI arm64-v8a, four vCPUs and 4096 MiB configured RAM. Verified installation, disabled Start before consent, Device Check, the five-coin selector, and timed 15-second offline smoke runs for BCH, BSV and DOGE. Verified explicit Stop, simulated Android SEVERE stop and renewed consent, foreground-loss stop, report arithmetic and export through the Android file picker. The emulator uses simulated battery and thermal data.

The Android CLI ran both self-tests and matched an independent Scrypt digest for an 80-byte zero header, `161d0876f3b93b1048cda1bdeaa7332ee210f7131b42013cb43913a6553a4b69`. [BCH JSON](../benchmarks/emulator-v020-bch.json) · [BSV JSON](../benchmarks/emulator-v020-bsv.json) · [DOGE JSON](../benchmarks/emulator-v020-doge.json) · [Emulator screen](armine-v020-emulator.png)

## Security and licensing

- OSV querybatch matched zero advisories for 117 resolved Maven coordinates and pinned upstream commit `a099bea0461395fc5439b68a0e4bf234686e2a83`. The Maven scan covers runtime, test and build/plugin resolution. Android system components, toolchain OS packages and future disclosures are outside that query. [OSV evidence](research/osv-final-2026-12-09.json)
- Gitleaks 8.30.1 reported zero findings in the extracted public source archive. The packager rejects symlinks and common credential file names. Generated outputs and obsolete local research were excluded from the archive.
- Reviewed app, native, CLI, build, tests and release scripts and inspected the APK manifest and binaries. The single launcher Activity requests Internet and network-state permissions. Live connections are made by the Stratum client after a consented foreground Start, using Android certificate and hostname validation. The offline benchmark and CLI have no pool connection. No developer payout route, hard-coded payout addresses, hidden/background mining or extra network destination was found within the inspected project.
- Compared the license and original PrimoLab NOTICE at the pinned commit. The imported Scrypt assembly differs by hidden symbol visibility. SHA-256 contains the original copyright and records ARMine’s modifications. All seven legal files match the APK copies. Corresponding source includes the kernels, build scripts, tests and toolchain pins. [Third-party notices](../THIRD_PARTY_NOTICES.md) · [Original PrimoLab notice](../licenses/PrimoLab-NOTICE.txt)

## Reproduction

Host was macOS 26.5.1 / Apple M4 Pro, host Apple Clang 21.0.0 and NDK Clang 18.0.4. Build used SDK 36, Build Tools 36.0.0, NDK 27.3.13750724, CMake 3.22.1, JDK 17, Gradle 9.5.1, AGP 9.3.3 and Kotlin 2.4.21. The local source stamp is `uncommitted`. Extracted corresponding source was used for a fresh rebuild and comparison of the unsigned APK, CLI and SBOM.

```sh
PYTHON_BIN=python3.12 scripts/test-native.sh
cmake -S app/src/main/cpp -B build/host-native -DCMAKE_BUILD_TYPE=Release
cmake --build build/host-native
./gradlew --offline --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug \
  :app:assembleRelease :app:inventory -ParmineHostLibrary="$PWD/build/host-native"
scripts/build-cli.sh
scripts/verify-apks.sh
python3 scripts/osv_check.py build/inventory/maven-components.json build/inventory/osv.json
python3 scripts/package-local.py
(cd out/v0.2.0 && shasum -a 256 -c SHA256SUMS)
python3 scripts/emulator_smoke.py --serial emulator-5554 --coin DOGE \
  --apk app/build/outputs/apk/debug/app-debug.apk --output out/emulator-doge
```

Incremental spend was 0 KRW. GitHub publication requires separate authorization. [Maintainer signing and publication procedure](RELEASE_CHECKLIST.md)
