# Architecture

```text
MainActivity ── consent + safety + start/stop ── MiningSession
                          │                          │
            Android PowerManager and battery       NativeMiner (JNI)
                                                     ├─ SHA-256d
                                                     └─ Scrypt BlockMix and PBKDF2
StratumClient (TLS) ── MiningJob, difficulty, nonce allocation
       ▲                       │
       └──── share queue ◀─────┘
Local report ── Storage Access Framework ── JSON
```

- Kotlin owns coin and wallet validation, Stratum V1 job assembly, bounded protocol frames and reconnects, timestamps and share accounting. TLS verifies the hostname and system-trusted issuer. The pool controls claims about the selected chain. The app rejects the other built-in coin endpoints and confines the DOGE AuxPoW authorization format to its documented provider.
- Mining starts after explicit user consent. Work waits for authorization, valid difficulty and a job. Workers reserve disjoint nonces. A new job supersedes prior work. The hasher and TLS sender share no mutable header buffers.
- C++ executes only two proof algorithms through fixed-size JNI. It selects ARM SHA2/NEON from capabilities and has a scalar fallback. Scrypt allocates 128 KiB of ROMix scratch per active native call and limits batches to 16 in the app.
- Android battery/thermal thresholds are enforced in the visible Activity session. Stop or loss of foreground/focus closes the network and ends CPU work at a batch boundary. Missing sensor input fails closed.
- The standalone Android ARM64 CLI links the same engine and offers one header digest or a bounded self-test. Live work stays in the application, which has sensor and lifecycle controls.
- `app/src/main/java/dev/armine` contains the client and UI, `app/src/main/cpp` the engine and CLI, `app/src/test` and `tests` the checks, `scripts` the tooling, `benchmarks` the records, and `.github` the local-first CI definitions.
