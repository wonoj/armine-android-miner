# Security control matrix

The states apply to the documented build and test scope. They do not convey certification.

| Control | Status | Evidence |
|---|---|---|
| Threat model and attack surface | PASS | [STRIDE](THREAT_MODEL.md) · [Surface and trust boundaries](ATTACK_SURFACE.md) |
| Source code review and remediation | PASS | [Four revalidated findings](VULNERABILITY_REPORT.md) |
| Native memory and JNI safety | PASS | 226 vectors, host ASan/UBSan, bounded Android ARM64 native fuzz and JNI input checks |
| Sanitizer and fuzzing | PASS | Host deterministic 8,000 and Android coverage-guided 5,000. HWASan, TSan and coverage-guided Kotlin/JNI tests NOT TESTED. |
| Android platform and foreground consent | PASS | Android API 35 ARM64, explicit Start/Stop, consent guard, obscured touch, lifecycle and simulated thermal cases |
| TLS and Stratum | PASS | Five host loopback profiles, invalid certificates, hostname rejection, bounded parser and reconnect tests, Android loopback |
| Cryptographic implementation | PASS | SHA-256d and Scrypt vectors. APK certificate verification has its own gate. |
| Privacy and data handling | PASS | Private report storage and user-directed export, documented pool metadata and no telemetry |
| CPU, protocol resource limits and thermal logic | PASS | Local limits, simulated SEVERE, no automatic restart and bounded queue/framing. Physical readings and platform DNS/write blocking extremes NOT TESTED. |
| Dependency and toolchain integrity | PASS | Gradle 9.9.3, verified wrapper and 600 file digests, strict build and wrong-digest rejection, OSV and KEV review |
| Local GitHub Actions review | PASS | Immutable pins, least privilege, strict Gradle enforcement and actionlint. GitHub-hosted execution NOT TESTED. |
| Secret scanning and licensing | PASS | Explicit source manifest, extracted-source and local candidate history scan, upstream identity and notices |
| Adversarial engineering regression | PASS | Parser, JNI, source archive, mocked TLS, obscured Android consent and dependency integrity checks |
| Original functionality | PASS | 239 existing tests plus 8 added security tests |
| APK and CLI pre-signature controls | PASS | Android AArch64 APK/ELF inspection and local package validation. Signed artifact gate is separate. |
| Signing key security and signed APK verification | BLOCKED | Maintainer key and password entry required. No release certificate fingerprint is available. |
| Security documentation | PASS | Reports, policy, bilingual README and local signing procedure |
| Local AI agent or custom signing | NOT APPLICABLE | Neither is included in ARMine. |
| Physical device, live shares and payouts | NOT TESTED | Excluded from this experimental candidate's local validation. Production gate stays FAIL. |

References for selected controls include [NIST SSDF](https://doi.org/10.6028/NIST.SP.800-218), [OWASP MASVS/MASTG/MASWE](https://mas.owasp.org/), [MITRE CWE](https://cwe.mitre.org/), [Android overlay guidance](https://developer.android.com/privacy-and-security/risks/tapjacking), [Gradle dependency verification](https://docs.gradle.org/current/userguide/dependency_verification.html) and [GitHub Actions security](https://docs.github.com/en/actions/reference/security/secure-use). [Test evidence and limits](SECURITY_TEST_REPORT.md)
