# ARMine v0.2.0 threat model

## Assets and adversaries

The assets are user consent, device CPU and thermal safety, the payout configuration, APK signing identity, the repository and its build inputs, and release artifacts. Public wallet addresses can identify activity when combined with pool logs. The signing keystore is a maintainer asset outside the runtime.

Treat a selected pool and its JSON, another Android app, a supply-chain contributor, and downloaded inputs as untrusted. An adversary can use an AI agent to inspect public source and correlate known weaknesses. ARMine has no application agent, model, or MCP interface. Repository text and reports are data during maintenance.

## STRIDE

| Threat | Path and impact | Control and verification status |
|---|---|---|
| Spoofing | Pool impersonation, or a counterfeit APK | TLS issuer and hostname checks and no plaintext scheme. Release signer verification is BLOCKED. |
| Tampering | Malformed jobs, substituted DOGE address, or modified binaries | Bound incoming data, separate LTC and DOGE inputs, use settings-derived worker and payout values, verify APK signatures and hashes. Accepting jobs still trusts the pool's chain advertisement. |
| Repudiation | False share credit claims or unsigned maintainer activity | Keep bounded local session counters as diagnostics. A pool response is the provider's assertion. A verified release signature binds the APK to a certificate once signed. |
| Information disclosure | Address, device metadata, source paths or signing files | User-selected TLS, no telemetry, private benchmark storage, explicit export and enumerated release paths. The pool sees the public worker and IP-level connection information. |
| Denial of service | Large or slow frames, excessive work, DNS failure, device thermal stress | Frame byte, depth and age budgets, bounded jobs and queues, backoff, stop on unsafe readings and a time-limited session. Android TLS write and DNS deadlines remain platform-dependent and unverified in this run. |
| Elevation of privilege | Introduced app components, JNI errors, CI or maintainer credential misuse | Launcher-only manifest, no elevated OS privileges, bounded JNI copies, unprivileged CI token, immutable Actions pins and separate offline signing. Android overlay behavior is pending emulator validation. |

Key compromise, a rooted/compromised operating system and dishonest pool credit are residual trust risks. Physical thermal protection and live acceptance or payout remain NOT TESTED. [Surface](ATTACK_SURFACE.md) · [Controls and gates](SECURITY_CONTROL_MATRIX.md)
