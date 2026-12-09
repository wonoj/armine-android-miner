---
name: Physical smartphone benchmark
about: Submit a supervised offline ARMine v0.2.0 benchmark
title: "[Benchmark] Device / SoC / algorithm"
---

**Device** — Model and variant, SoC, Android version/API, ABI, total RAM and logical CPUs.

**Build** — ARMine version, source commit if known, and APK SHA-256.

**Run** — Coin and algorithm, Smoke or Sustained mode, duration, requested and peak active threads, average and peak H/s, and stop reason.

**Conditions** — Ambient temperature, starting and ending charge, starting and peak battery temperature and Android thermal status, charging state, case or cooling.

**Evidence** — Attach the exported JSON with personal data redacted. If measured, report wall power in watts, meter type and idle baseline.

Use an authorized device and supervise the run. Stop if the device overheats. An offline result is enough. Remove wallet addresses, pool credentials and device serial numbers. Submissions are recorded as `COMMUNITY_SUBMITTED`.
