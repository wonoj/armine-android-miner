# ARMine v0.2.0 release checklist

| Decision | Status | Basis |
|---|---|---|
| Software Implementation Readiness | PASS | 239 existing tests, eight security tests, strict build and Android ARM64 regression passed. |
| Security Readiness | PASS | Verified maintainer signature, certificate identity, signed runtime, dependency review, secret scans and final artifact checksums. |
| Production Readiness | FAIL | Physical compatibility, sustained performance and actual thermal behavior remain NOT TESTED. |
| Experimental GitHub Release Readiness | PASS | Signed APK, runtime checks and all five release assets passed local verification. Publishing awaits authorization. |

- [x] Review assets and trust boundaries, handle confirmed source issues and run host security regression.
- [x] Build the Android ARM64 offline CLI, compare CLI bytes and audit the source archive.
- [x] Rebuild both APKs and project SBOM, run strict dependency verification and its rejection test, Lint, local TLS and Android emulator regression.
- [x] Recheck the frozen Git tree, corresponding source, unsigned APK and pre-signature SHA-256 manifest. Review the newly published Gradle advisories against the frozen build configuration.
- [x] Boot a separate Android 15 ARM64 emulator for signed-APK verification.
- [x] Verify the maintainer-signed APK, debug-certificate separation, exact APK ZIP payload, 16 KiB alignment and separate ARM64 emulator execution.
- [x] Generate and verify public checksums for the signed APK, CLI, exact corresponding source and SBOM. Record the maintainer certificate SHA-256 in the release notes.
- [x] Scan the final local publication history and release assets for secrets. Review current CVE, OSV, KEV and upstream advisories against the frozen build.
- [ ] Obtain explicit approval for GitHub repository operations and release publishing. Hosted Actions execution is NOT TESTED.

The local `out/release-assets-v0.2.0` directory contains the five verified release assets. Verify the set in that directory with `shasum -a 256 -c SHA256SUMS`. The corresponding source archive preserves build commit `6a1af4d3163f2296ea2fd91833fd6029961255f5`. The local publication history adds release documentation to that commit. [Current evidence](security/SECURITY_TEST_REPORT.md) · [Full gate matrix](security/SECURITY_CONTROL_MATRIX.md)

```sh
cd out/release-assets-v0.2.0
shasum -a 256 -c SHA256SUMS
apksigner verify --min-sdk-version 29 --verbose --print-certs armine-v0.2.0-release.apk
```

The maintainer certificate SHA-256 is `efcf8369727ab840342c25d13df170442a69f78b13f47cb81630473086b640c3`. GitHub-hosted Actions execution remains NOT TESTED.

## Maintainer signing for a future rebuild

Keep publisher-reviewed Gradle verification metadata checked in. After strict build verification, verify the pre-signature checksums and use the existing trusted key in a local terminal. The tools prompt for passwords. [Gradle dependency verification](https://docs.gradle.org/current/userguide/dependency_verification.html)

For a first signing key only, choose an existing private directory outside the repository. The check prevents writing over an existing key or symlink at the chosen path.

```sh
umask 077
keystore=/absolute/path/outside-repository/armine-release.p12
if [ ! -e "$keystore" ] && [ ! -L "$keystore" ]; then
  keytool -genkeypair -storetype PKCS12 -keystore "$keystore" \
    -alias armine-release -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=ARMine Release'
  chmod 600 "$keystore"
fi
```

Sign the freshly verified unsigned APK with Build Tools 36.0.0. Use the alias for the trusted key.

```sh
cd out/release-closure
tools="${ANDROID_HOME:?Set ANDROID_HOME}/build-tools/36.0.0"
keystore=/absolute/path/outside-repository/armine-release.p12
shasum -a 256 -c SHA256SUMS
"$tools/zipalign" -c -P 16 4 armine-v0.2.0-release-unsigned.apk
"$tools/apksigner" sign --ks "$keystore" --ks-key-alias armine-release \
  --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true \
  --v4-signing-enabled false \
  --out armine-v0.2.0-release.apk armine-v0.2.0-release-unsigned.apk
"$tools/apksigner" verify --min-sdk-version 29 --verbose --print-certs armine-v0.2.0-release.apk
"$tools/zipalign" -c -P 16 4 armine-v0.2.0-release.apk
```

Compare the printed SHA-256 fingerprint with the trusted certificate, confirm package/ABI/API/version with `aapt dump badging`, and run an isolated emulator install with fresh app data. Preserve user app data. Record the verified public fingerprint in the release notes. The APK changes bytes at signing, so generate a distinct public checksum manifest.

```sh
stage=$(mktemp -d)
cp armine-v0.2.0-release.apk armine-v0.2.0-cli-android-arm64 \
  armine-android-miner-v0.2.0-source.tar.gz armine-v0.2.0.cdx.json "$stage/"
(
  cd "$stage"
  shasum -a 256 armine-v0.2.0-release.apk armine-v0.2.0-cli-android-arm64 \
    armine-android-miner-v0.2.0-source.tar.gz armine-v0.2.0.cdx.json > SHA256SUMS
  shasum -a 256 -c SHA256SUMS
)
```

## Repository settings after authorization

Verify the account's 2FA or passkey and restrict writes and workflow changes with branch protection or rulesets. For a public repository, review available Dependabot alerts, Secret Scanning, a Code Scanning workflow, private vulnerability reporting and security advisories. Availability depends on owner policy and repository settings. Maintain security patches on the same feature scope with tests, a reproducible build, the same signing identity and updated checksums. [Android apksigner](https://developer.android.com/tools/apksigner) · [GitHub security features](https://docs.github.com/en/code-security/getting-started/github-security-features)
