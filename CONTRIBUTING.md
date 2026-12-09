# Contributing

Reproduce the issue on a device or emulator you have permission to use. Build with the versions in the README. Run the native and JVM suites in the [test report](docs/TEST_REPORT.md), and include command output, version and commit in your change description. Use bounded offline computations and loopback TLS fixtures in CI.

For physical tests, record the device and SoC, Android version, ABI, RAM, thread setting, charge and thermal state, ambient conditions and charging state. Preserve the exported JSON. Use COMMUNITY_SUBMITTED for third-party device data and provide measurement provenance. Report wall power with its idle baseline and meter if you measured it.

Use the [benchmark template](.github/ISSUE_TEMPLATE/benchmark.md) for offline device measurements, the [defect template](.github/ISSUE_TEMPLATE/bug_report.md) for bugs and [SECURITY.md](SECURITY.md) for vulnerabilities.
