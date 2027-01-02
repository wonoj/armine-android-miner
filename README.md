# ARMine v0.2.0

> Experimental software. Tested in an Android ARM64 emulator only. Physical smartphone compatibility, sustained hashrate, live mining share acceptance, and actual payouts have not been verified. Cryptocurrency mining may cause excessive heat, battery degradation, and financial loss.

[한국어](README.ko.md) · [Mobile user guide](docs/USER_GUIDE.md) · [Release notes](RELEASE_NOTES.md) · [Test report](docs/TEST_REPORT.md) · [Release checklist](docs/RELEASE_CHECKLIST.md)

ARMine is a rootless Android ARM64 CPU miner with an offline diagnostic CLI. Version `v0.2.0` is the final feature version and is available on GitHub as an Experimental Pre-release.

The signed release APK from commit `6a1af4d3163f2296ea2fd91833fd6029961255f5` passed Android ARM64 emulator and local security checks. The source archive preserves that build snapshot. [Release identity and verification](RELEASE_NOTES.md)

## Device requirements

| Component | Minimum target | Recommended test device |
|---|---|---|
| Android | Android 10 / API 29, 64-bit userspace | Android 12 / API 31 or later |
| CPU | ARMv8-A `arm64-v8a`, 4 logical CPUs | 8 logical CPUs and ARMv8 SHA2 instructions |
| RAM | 4 GB class, at least 3.5 GB decimal reported total | 6 GB or more |
| Free storage | 32 MiB | 64 MiB or more |
| Sensors | Android thermal status, battery temperature and charge | Same sensors |

The APK targets API 36 and has been exercised on Android 15 / API 35 ARM64 emulator. SHA-256d selects portable, NEON (Advanced SIMD) or ARM SHA2 with NEON at runtime. Scrypt uses an ARM64 NEON BlockMix kernel and a portable reference path. The app’s **Device Check** can report `COMPATIBLE_UNTESTED`, `UNKNOWN` or `UNSUPPORTED`. Physical compatibility and actual ARMine hashrate for **every smartphone model are NOT TESTED**.

## Coins and verification

All five profiles are implemented. PASS below covers synthetic loopback TLS authorization, jobs, share requests and response handling. [Test evidence](docs/TEST_REPORT.md)

| Coin | Engine | Public mainnet wallet format | Mock pool | Live accepted share | Actual payout |
|---|---|---|---|---|---|
| BTC | SHA-256d | Base58Check / mainnet SegWit | PASS | NOT TESTED | NOT TESTED |
| BCH | SHA-256d | BCH CashAddr | PASS | NOT TESTED | NOT TESTED |
| BSV | SHA-256d | BSV Base58Check | PASS | NOT TESTED | NOT TESTED |
| XEC | SHA-256d | eCash CashAddr | PASS | NOT TESTED | NOT TESTED |
| DOGE | Scrypt 1024,1,1 | DOGE + LTC Base58Check | PASS | NOT TESTED | NOT TESTED |

DOGE uses the Scrypt proof of a Litecoin parent job for Dogecoin AuxPoW. DOGE auxiliary credit is NOT TESTED.

### Korean exchange listings

Upbit and Bithumb official market APIs returned the following markets on **2026-12-09 14:22 KST**. Deposit networks and account eligibility were not tested. [Exchange snapshot](docs/research/korean-krw-final-2026-12-09.json)

| Coin | Upbit | Bithumb |
|---|---|---|
| BTC | `KRW-BTC` | `KRW-BTC` |
| BCH | `KRW-BCH` | `KRW-BCH` |
| BSV | `KRW-BSV` | `KRW-BSV` |
| XEC | `KRW-XEC` | `KRW-XEC` |
| DOGE | `KRW-DOGE` | `KRW-DOGE` |

## Install and run

Download `armine-v0.2.0-release.apk` and `SHA256SUMS` from the **Assets** section of the [ARMine v0.2.0 Experimental Pre-release](https://github.com/wonoj/armine-android-miner/releases/tag/v0.2.0). Verify the APK checksum and signer before opening it on Android. For ADB installation, use your authorized ARM64 emulator serial in place of `emulator-5554`. [Signing and checksums](docs/RELEASE_CHECKLIST.md)

```sh
awk '$2 == "armine-v0.2.0-release.apk"' SHA256SUMS | shasum -a 256 -c -
apksigner verify --min-sdk-version 29 --print-certs armine-v0.2.0-release.apk
```

After the checksum passes and the certificate matches the fingerprint below, install and open the APK.

```sh
adb -s emulator-5554 install -r armine-v0.2.0-release.apk
adb -s emulator-5554 shell am start -n dev.armine/.MainActivity
```

Open **Device Check**, select a coin under **Settings**, grant consent and select **Benchmark → Smoke**. Offline benchmarks work with blank wallet fields. **Stop** ends a run and **Export JSON** saves its report through the Android file picker.

### Configure a pool

In **Settings**, choose the coin, check the direct TLS endpoint, enter an owned public wallet and set worker count. Use **Save**, grant consent and choose **Start** to connect. These are the built-in endpoints. Provider rules and eligibility may change. [Pool protocol and historical endpoint checks](docs/FEASIBILITY.md)

| Coin | Preset TLS endpoint |
|---|---|
| BTC | `stratum+ssl://btc.solopool.eu:3338` |
| BCH | `stratum+ssl://eu.powerhash.org:13337` |
| BSV | `stratum+ssl://pool.kardanpool.com:5334` |
| XEC | `stratum+ssl://xec.solopool.eu:3340` |
| DOGE | `stratum+ssl://ltc.solopool.eu:3348` |

The BSV preset provider specifies P2PKH. DOGE uses the fixed Litecoin parent TLS endpoint, a DOGE wallet and a separate LTC parent wallet. ARMine sends the LTC worker and the pool’s `doge=ADDRESS,d=1` parameter. Use an owned wallet for rewards. Pool charges follow the provider’s rules.

### Offline Android ARM64 CLI

The CLI runs bounded self-tests and hashes one 80-byte header supplied as 160 hex digits. The algorithms are `sha256d` and `scrypt`. The command prints digest bytes in hex order.

```sh
adb -s emulator-5554 push armine-v0.2.0-cli-android-arm64 /data/local/tmp/armine-cli
adb -s emulator-5554 shell chmod 755 /data/local/tmp/armine-cli
adb -s emulator-5554 shell /data/local/tmp/armine-cli --self-test
header=$(python3 -c 'print("00"*80)')
adb -s emulator-5554 shell /data/local/tmp/armine-cli --hash scrypt "$header"
```

## Benchmarks

On 2026-12-30 KST the maintainer-signed APK averaged **24.922 MH/s** for BCH and **7.987 kH/s** for DOGE in 15-second offline Smoke runs on Android 15 / API 35 ARM64. The emulator had four vCPUs and 4096 MiB RAM on the Apple M4 Pro host. [Signed APK test evidence](docs/security/SECURITY_TEST_REPORT.md)

ARMine offline Smoke measurements on 2026-12-09 KST ran in Android 15 / API 35 ARM64 Emulator hosted on Apple M4 Pro, with four vCPUs, 4096 MiB configured RAM, one active worker and simulated sensors. Wall power and sustained physical hashrate are NOT TESTED. [Raw JSON and provenance](benchmarks/) · [Emulator screenshot](docs/armine-v020-emulator.png)

| Profile | Algorithm | Mean | Peak | Duration |
|---|---|---:|---:|---:|
| BCH | SHA-256d | 25.535 MH/s | 26.761 MH/s | 15.000 s |
| BSV | SHA-256d | 25.990 MH/s | 26.709 MH/s | 15.000 s |
| DOGE | Scrypt | 7.874 kH/s | 8.137 kH/s | 15.001 s |

### External smartphone reference

The table is published by **Primo ARM Miner v1.1.1 (EXTERNAL_REFERENCE)**. Its offline tests ran on 2026-11-24, with every core active, phones plugged in and a sustained clock limit. The source reports each median from three five-minute runs after warm-up. Actual ARMine hashrate for each listed model is **NOT TESTED**. [PrimoLab’s pinned performance report](https://github.com/PrimoLab/primo-arm-miner/blob/a099bea0461395fc5439b68a0e4bf234686e2a83/docs/PERFORMANCE.md)

| Smartphone | SoC | Primo SHA-256d | Primo Scrypt |
|---|---|---:|---:|
| Galaxy S9+ | Exynos 9810 | 87.1 MH/s | 20.7 kH/s |
| Galaxy S9 | Snapdragon 845 | ≈64 MH/s | 15.2 kH/s |
| Galaxy S8 | Exynos 8895 | 78.0 MH/s | 19.2 kH/s |
| Galaxy S10+ | Exynos 9820 | 70.5 MH/s | 17.3 kH/s |
| Galaxy A21s | Exynos 850 | 64.3 MH/s | 13.9 kH/s |

## Thermal, battery and financial risk

One worker is the default. The cap is half of the reported logical CPUs, up to four workers. Android MODERATE or a battery reading of 39 °C limits work to one worker below the stop thresholds. Android SEVERE, 42 °C battery, charge below 20%, battery saver or missing or invalid sensor readings stops work. Losing foreground or focus stops the session. Live sessions have a ten-minute limit. Each start requires fresh consent.

Sensor readings can lag local heating. CPU use can increase heat, battery wear and electricity cost. Reward probability and payout depend on difficulty, the pool and accepted work. ARMine has no measured physical energy cost or revenue estimate. [Feasibility](docs/FEASIBILITY.md)

## Build and test

Use JDK 17, Android SDK 36, Build Tools 36.0.0, NDK 27.3.13750724, CMake 3.22.1 and the wrapper-pinned Gradle 9.9.3 distribution. Set `ANDROID_HOME` and `JAVA_HOME`, put `sdkmanager` on your path and use CPython 3.12 with `hashlib.scrypt`. The host JNI test requires a C++ compiler and CMake. The checked-in Gradle verification metadata pins publisher-verified SHA-256 checksums.

```sh
sdkmanager 'platforms;android-36' 'build-tools;36.0.0' 'ndk;27.3.13750724' 'cmake;3.22.1'
scripts/test-native.sh
cmake -S app/src/main/cpp -B build/host-native -DCMAKE_BUILD_TYPE=Release
cmake --build build/host-native
./gradlew --dependency-verification strict :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease \
  :app:inventory -ParmineHostLibrary="$PWD/build/host-native"
scripts/build-cli.sh
scripts/verify-apks.sh
python3 scripts/package-local.py
(cd out/v0.2.0 && shasum -a 256 -c SHA256SUMS)
```

[Architecture](docs/ARCHITECTURE.md) · [Security](SECURITY.md) · [Contributing and physical benchmark submissions](CONTRIBUTING.md)

## Security and privacy

Foreground consent, touch obscuration checks, bounded Stratum frames and JNI inputs, conservative sensor handling, and a source allowlist limit exposure. Live traffic goes to the selected direct TLS pool. It receives the public worker and connection metadata, and DOGE also supplies its public reward address. The app retains the latest report in private storage and only exports it through the Android picker on request. Reports contain device model and performance details.

The maintainer certificate SHA-256 is `efcf8369727ab840342c25d13df170442a69f78b13f47cb81630473086b640c3`. Compare it with the certificate digest reported by `apksigner` before installing. With all release files in the same directory, run `shasum -a 256 -c SHA256SUMS` to verify the full set. [Signing and verification](docs/RELEASE_CHECKLIST.md) · [Vulnerability reporting](SECURITY.md)

## License and upstream

ARMine is GPL-3.0-or-later and uses portions of **Primo ARM Miner by PrimoLab (primolab.dev)** at commit `a099bea0461395fc5439b68a0e4bf234686e2a83`. ARMine preserves original copyright and GPL §7 terms. Distribute the exact corresponding source with release binaries. [License](LICENSE) · [NOTICE](NOTICE) · [Third-party notices](THIRD_PARTY_NOTICES.md)
