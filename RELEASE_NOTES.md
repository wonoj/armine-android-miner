# ARMine v0.2.0 Experimental Pre-release

The signed GitHub `v0.2.0` Experimental Pre-release candidate was built from commit `6a1af4d3163f2296ea2fd91833fd6029961255f5`. The APK and SBOM carry that revision. Public posting requires maintainer authorization. [Release checklist](docs/RELEASE_CHECKLIST.md)

| Release identity | Verified value |
|---|---|
| Signing scheme and public key | Android APK Signature Scheme v3, RSA 3072 |
| Maintainer certificate SHA-256 | `efcf8369727ab840342c25d13df170442a69f78b13f47cb81630473086b640c3` |
| Signed APK SHA-256 | `93e3fa8b945e8f4d2efa0cfd9be8a99e858727349ae568ae8c40ba4e1d7a7e7f` |

- SHA-256d for BTC, BCH, BSV and XEC. Scrypt `1024,1,1` for DOGE AuxPoW through a configured Litecoin parent pool. All five profiles passed the current loopback TLS regression.
- Enforced explicit source archive membership, hardened Stratum framing and JNI boundaries, and filtered obscured touches. [Security results](docs/security/SECURITY_TEST_REPORT.md)
- Android ARM64 app with foreground consent, safety stops and offline benchmarks. The standalone Android ARM64 CLI runs offline self-tests and single-header hashes.
- Android 10 / API 29 is the APK minimum and API 36 is the build target. Android 15 / API 35 ARM64 is the tested emulator environment.
- The signed APK completed BCH and DOGE offline Smoke tests. The emulator also verified explicit consent, manual stop, simulated SEVERE thermal stop and foreground-loss stop. [Signed APK test evidence](docs/security/SECURITY_TEST_REPORT.md)
- Physical compatibility, sustained physical hashrate, live pool share acceptance, DOGE auxiliary credit and actual payouts are **NOT TESTED**. Mining can cause heat, battery degradation and financial loss.

The release assets are `armine-v0.2.0-release.apk`, `armine-v0.2.0-cli-android-arm64`, `armine-android-miner-v0.2.0-source.tar.gz`, `armine-v0.2.0.cdx.json` and `SHA256SUMS`. [Installation and requirements](README.md) · [Signing and integrity](docs/RELEASE_CHECKLIST.md) · [Attribution](THIRD_PARTY_NOTICES.md)
