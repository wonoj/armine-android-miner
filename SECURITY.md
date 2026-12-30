# Security

Report vulnerabilities affecting ARMine v0.2.0 through GitHub private vulnerability reporting when the maintainer enables it. Otherwise contact the maintainer privately. Keep credentials, wallet identifiers, signing material and raw pool payloads out of public issues.

Include the source revision or APK SHA-256, Android/API version, affected behavior and minimal reproduction evidence. For network findings use a loopback TLS fixture and synthetic data. The app requires foreground consent and validated TLS. Signing keys belong in maintainer-controlled storage outside the repository and source archive.

The maintainer triages private reports, confirms scope with bounded regression tests, and coordinates disclosure after remediation. v0.2.0 remains the final feature scope. Security and correctness patches require a fresh provenance review, builds, regression checks, signing with the same maintainer identity, and updated checksums and security notes. Review upstream advisories, OSV, CISA KEV and GitHub alerts before publishing any patched artifacts. [Security control matrix](docs/security/SECURITY_CONTROL_MATRIX.md)

The Android APK uses APK Signature Scheme v3 with the maintainer's RSA 3072 key. Its certificate SHA-256 is `efcf8369727ab840342c25d13df170442a69f78b13f47cb81630473086b640c3`. Verify the certificate digest and the release asset checksums before installation. [Release identity](RELEASE_NOTES.md) · [Verification procedure](docs/RELEASE_CHECKLIST.md)
