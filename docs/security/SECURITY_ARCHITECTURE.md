# Security architecture

The foreground Kotlin Activity owns consent and safety sampling. A session owns its device workers, time limit and, in live mode, one configured TLS connection. Any manual or lifecycle stop clears the active state and closes the channel. The UI stops on invalid sensor data and consumes consent before starting. Obscured and partially obscured touches are ignored by the Activity, and consent is cleared on pause.

The network boundary decodes one bounded UTF-8 JSON object per line. A partial frame remains buffered across a short read timeout and has its own accumulation deadline. Subscription must precede authorization and accepting jobs. A pool can describe work and report share outcomes. It cannot replace the configured endpoint, owner wallet or payout address in client settings.

JNI array copies isolate JVM ownership from native computation. Scan limits bound CPU scheduling slices and pointer operations. Android NDK defaults provide stack protection and fortification. ELF inspection covers RELRO, immediate relocations, non-executable stacks and CLI PIE. CFI and ARM branch protection were not enabled or validated as part of this candidate.

The application asks for Internet and network-state permissions. Private benchmark data can include model, SoC, Android version and measurements. The Android system picker exports a report on request. Pool requests carry the public worker address, a client version identifier and DOGE's public auxiliary address where applicable. No wallet secrets, unique device identifiers, or pool work payloads are collected in the private report.

Build only from reviewed source. Compare public source members with the checked-in list and verify signatures and SHA-256. Keep the release key and backup outside Git and CI. [Maintainer procedure](../RELEASE_CHECKLIST.md) · [Android overlay guidance](https://developer.android.com/privacy-and-security/risks/tapjacking)
