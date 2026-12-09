# ARMine v0.2.0 attack surface

| Boundary | Inputs and outputs | Checks |
|---|---|---|
| Other Android apps → launcher | Cold starts or intents reaching MainActivity | Launch can open the activity. Mining is initiated by foreground UI actions. No other declared components. Overlay touch flags gated in source, emulator retest pending. |
| Settings → session | Coin, direct endpoint, public wallet, DOGE parent wallet and worker count | Wallet checksums and network formats, TLS-only URI with bounded host/port, no userinfo, explicit consent, thread cap, fixed DOGE parent. |
| Pool → Stratum client | TLS records, subscribe/authorize results, difficulty, extranonce, job JSON and share results | Default Android trust and hostname, TLS 1.2 or 1.3, byte/depth/time limits, UTF-8 and object checks, bounded pending shares. Other message methods supply no redirect, code or path. |
| Kotlin → JNI → native | 80-byte header, 32-byte target, 17-int result, algorithm, nonce and count | Exact sizes and nonce-space bound, copy in/out, check JNI exceptions. SHA acceleration requires runtime capability. NDK build and host JNI bounds tested. |
| CLI arguments → native | Offline algorithm and one 160-digit hex header | Strict length and hex conversion. Command surface contains no sockets and no live mode. |
| Sandbox → Android file picker | Private most recent benchmark, user-selected export URI | Backup disabled, AtomicFile, explicit CREATE_DOCUMENT, no import or file-provider surface. The user controls exported destination. |
| Untrusted checkout → build/CI | Gradle scripts, wrapper, Maven packages, SDK, NDK, actions and upstream code | Version and commit pins, wrapper digest, locked runtime/test resolution and read-only CI. Full Gradle artifact verification is pending. |
| Workspace → source archive | Enumerated source, legal assets and public docs | Canonical relative paths, descriptor-relative reads, no symlinks, no multiply linked or special files, normalized metadata. |
| Local signer → GitHub release | Release key and signed APK plus CLI, source, SBOM and checksums | Key stays local. Release signature and fingerprint verification are BLOCKED. Hosted CI and public settings were not changed. |

The development environment includes the parent Git configuration. ARMine has no tracked work in that parent repository. Only key names and hooks were inspected. No credentials were accessed. [Architecture](SECURITY_ARCHITECTURE.md)
