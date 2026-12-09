# Decision log

| Decision | Rationale and effect |
|---|---|
| Keep the existing ARMine Activity, Kotlin TLS transport and native scanner | They already passed the BCH alpha verification. Reuse limits the changed security and lifecycle surface. |
| Pin PrimoLab v1.1.1 and import selected kernels | SHA-256 and ARM64 Scrypt code can be integrated without upstream Stratum, fee code, additional algorithms or native network dependencies. |
| Implement and run a v0.1.0 SHA-256d gate before Scrypt | Four SHA-256d profiles received local wallet and mock-pool checks before v0.2.0 changed the shared scheduler. |
| Use a single documented DOGE AuxPoW profile | Host, TLS port and public parent wallet are explicit. DOGE payout instructions are tied to a provider that documents native DOGE rewards. |
| Add Kardanpool BSV as the TLS preset | Kardanpool documents a BSV TLS endpoint and P2PKH worker format. A 2026-12-07 read-only subscription received a response. Live authorization and shares remain NOT TESTED. |
| Ship an offline CLI for diagnostics | The app can monitor thermal and battery conditions during live sessions. The CLI only runs bounded self-tests or single-header hashing. |
| Prepare a GitHub Experimental Pre-release locally | Physical verification and live payouts are excluded from this release gate. Maintainer signing is required, and GitHub publication needs separate authorization. |
| Require explicit source archive membership | Review each addition in the manifest. Reject external paths and link traversal at the file-open boundary. |
| Preserve build and signing separation | The hardened source, baseline APK and new CLI have separate validation evidence. Form a matching release set only after the current source passes Android, TLS and dependency gates. |
