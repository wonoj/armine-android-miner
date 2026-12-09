# Changelog

## v0.2.0 · Experimental Pre-release candidate

- Hardened input framing and session consent, added JNI result checks, and rejected links and unreviewed entries during source packaging. Ran bounded host security tests. Final APK and hosted checks are tracked in the security report.
- Verified the patched Gradle 9.9.3 distribution and Wrapper JAR, applied independently reviewed Gradle dependency digests, and passed strict build and test regression. Maintainer release signing is pending.

- Added BTC, BSV and XEC SHA-256d profiles alongside BCH, and DOGE Scrypt AuxPoW via a documented Litecoin parent pool.
- Added coin-specific mainnet wallet checks, a connection state indicator, and an ARM64 Android offline CLI.
- Added independent Scrypt vectors, a mock TLS suite for all five profiles and reconnect failure coverage.
- Reran 239 existing checks and refreshed Android ARM64 emulator, exchange, dependency and license evidence.
- Excluded local and historical development material from public source packaging, rejected credential-file and symlink inputs, and reused the packager in CI.
- Added build and signing guidance, release notes and a supervised offline smartphone benchmark submission template. Maintainer APK signing is pending.

## v0.1.0 · local SHA-256d gate

- Built the four SHA-256d profiles and ran their mock TLS regression tests before adding Scrypt. The build was local.

## v0.1.0-alpha.1 · local candidate

- Added a foreground Android BCH SHA-256d miner with ARM64 native dispatch and Stratum V1 over TLS.
- Added explicit user consent, thermal and battery controls, an offline benchmark and local JSON export.
- Added native known-answer and equivalence tests, host JNI and mock TLS tests, and local APK verification and SBOM tooling.
- Recorded Bithumb market research, upstream licensing and the remaining physical, mainnet and release gates.
