# ARMine v0.2.0 Experimental Pre-release

Local candidate for the GitHub `v0.2.0` pre-release. The hardened source passed local Android/TLS and supply-chain checks. It awaits maintainer signing. A public signer fingerprint will be recorded after successful verification.

- SHA-256d for BTC, BCH, BSV and XEC. Scrypt `1024,1,1` for DOGE AuxPoW through a configured Litecoin parent pool. All five profiles passed the current loopback TLS regression.
- Enforced explicit source archive membership, hardened Stratum framing and JNI boundaries, and filtered obscured touches. [Security results](docs/security/SECURITY_TEST_REPORT.md)
- Android ARM64 app with foreground consent, safety stops and offline benchmarks. The standalone Android ARM64 CLI runs offline self-tests and single-header hashes.
- Android 10 / API 29 is the APK minimum and API 36 is the build target. Android 15 / API 35 ARM64 is the tested emulator environment.
- Physical compatibility, sustained physical hashrate, live pool share acceptance, DOGE auxiliary credit and actual payouts are **NOT TESTED**. Mining can cause heat, battery degradation and financial loss.

Publication assets are the maintainer-signed APK, Android ARM64 CLI, exact corresponding source archive, CycloneDX SBOM and SHA-256 checksums. The local debug and unsigned APKs are validation artifacts. [Installation and requirements](README.md) · [Test evidence](docs/TEST_REPORT.md) · [Signing and integrity](docs/RELEASE_CHECKLIST.md) · [Attribution](THIRD_PARTY_NOTICES.md)
