# ARMine v0.2.0 release checklist

| Decision | Status | Basis |
|---|---|---|
| Software Implementation Readiness | PASS | 239 existing tests, eight security tests, strict build and Android ARM64 regression passed. |
| Security Readiness | FAIL | Maintainer APK signing, trusted certificate fingerprint and signed APK verification remain BLOCKED. |
| Production Readiness | FAIL | Physical compatibility, sustained performance and actual thermal behavior remain NOT TESTED. |
| Experimental GitHub Release Readiness | FAIL | The locally validated unsigned candidate awaits maintainer signing and signed-package regression. |

- [x] Review assets and trust boundaries, handle confirmed source issues and run host security regression.
- [x] Build the Android ARM64 offline CLI, compare CLI bytes and audit the source archive.
- [x] Rebuild both APKs and project SBOM, run strict dependency verification and its rejection test, Lint, local TLS and Android emulator regression.
- [ ] Use the maintainer certificate to sign the verified unsigned release. Validate alignment, the trusted certificate fingerprint and install/run on a separate emulator.
- [ ] Regenerate public checksums for the signed APK, CLI, exact corresponding source and SBOM. Record the trusted release certificate fingerprint.
- [ ] Obtain explicit approval for GitHub repository operations and release publishing. Hosted Actions execution is NOT TESTED.

The local `out/release-closure` directory holds the hardened unsigned APK, CLI, exact source, SBOM and pre-signature checksums. `out/v0.2.0` retains the prior baseline. Preserve version 0.2.0 and the `dev.armine` application ID. The release target is GitHub Experimental Pre-release. [Current evidence](security/SECURITY_TEST_REPORT.md) · [Full gate matrix](security/SECURITY_CONTROL_MATRIX.md)

Before signing, verify the unsigned inputs with `shasum -a 256 -c SHA256SUMS`. Any subsequent source or Gradle dependency change requires strict build verification and updated pre-signature checksums. Keep publisher-reviewed verification metadata checked in. [Gradle dependency verification](https://docs.gradle.org/current/userguide/dependency_verification.html)

## Maintainer signing

After the current build passes, reuse the existing trusted key if one exists. Check its public fingerprint against a trusted maintainer record. Run these commands in a local terminal. The tools prompt for passwords. Choose a strong unique passphrase and a secure backup outside Git and CI.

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
