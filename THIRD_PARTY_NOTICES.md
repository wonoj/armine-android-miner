# Third-party notices

ARMine is distributed under GPL-3.0-or-later. Its SHA-256 compression and ARM64 Scrypt BlockMix code are a modified subset of **Primo ARM Miner by PrimoLab (primolab.dev)**, copyright © 2026 PrimoLab, under GPL-3.0-or-later with additional terms under section 7. ARMine is a separate modified work and has no affiliation or endorsement from PrimoLab.

- [Pinned upstream source](https://github.com/PrimoLab/primo-arm-miner/blob/a099bea0461395fc5439b68a0e4bf234686e2a83/src/algorithm/sha256_neon.c). The scalar and Crypto Extensions transforms were extracted. ARMine adds independent dispatch, NEON word loading, header midstate scanning, and JNI.
- [Pinned ARM64 Scrypt BlockMix source](https://github.com/PrimoLab/primo-arm-miner/blob/a099bea0461395fc5439b68a0e4bf234686e2a83/src/algorithm/scrypt_blockmix_asm.S). ARMine hides the assembly symbol and pairs the routine with a fixed-parameter RFC 7914 implementation using its existing SHA-256 code. The original author and GPL §7 notices remain in the file.
- See [PrimoLab-NOTICE.txt](licenses/PrimoLab-NOTICE.txt). Upstream credits Jeffrey Walton's public-domain SHA-Intrinsics and acknowledges Colin Percival's BSD-2-Clause scrypt as a reference. The full upstream notice describes upstream components, including components absent from this APK.
- Kotlin Standard Library 2.4.21 and JetBrains Annotations 13.0, JetBrains and contributors, use Apache-2.0. [License](licenses/Apache-2.0.txt)
- NDK compiler runtime components from the LLVM Project use Apache-2.0 with LLVM exception. [License](licenses/Apache-2.0-WITH-LLVM-exception.txt)
- JUnit 4.13.2 and JSON-java 20260814 are host test dependencies. Android supplies the runtime JSON, TLS, and UI APIs.
- Binary distributions must accompany the exact corresponding source and build scripts for their build.
- Security hardening affects ARMine's Android, JNI and packaging boundaries. The pinned PrimoLab cryptographic routines and their notices retain the provenance recorded above.
