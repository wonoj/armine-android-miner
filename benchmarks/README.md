# Benchmark provenance

| Source | Evidence |
|---|---|
| ARMINE_MEASURED | 2026-12-09 KST Android 15 ARM64 emulator records for [BCH](emulator-v020-bch.json), [BSV](emulator-v020-bsv.json) and [DOGE](emulator-v020-doge.json). Apple M4 Pro host, four vCPUs, 4096 MiB configured RAM, one active worker and simulated sensors. |
| COMMUNITY_SUBMITTED | No reviewed community submissions. [Submission template](../.github/ISSUE_TEMPLATE/benchmark.md) |
| EXTERNAL_REFERENCE | [Structured reference data](external-references.json) includes Primo ARM Miner smartphone measurements and BITMAIN manufacturer specifications. |
| NOT TESTED | [Physical smartphone result inventory](smartphones.json) is empty. ARMine physical-device compatibility, hashrate and wall power remain unmeasured. |

Primo ARM Miner v1.1.1 tested plugged-in phones on 2026-11-24 with all cores active and a sustained clock limit. Its published phone measurements are medians of three five-minute offline runs after warm-up. [Pinned upstream performance report](https://github.com/PrimoLab/primo-arm-miner/blob/a099bea0461395fc5439b68a0e4bf234686e2a83/docs/PERFORMANCE.md)
