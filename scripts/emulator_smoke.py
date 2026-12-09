#!/usr/bin/env python3
"""Exercise the debug APK on a dedicated ARM64 Android emulator."""
import argparse
import json
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--adb", default="adb")
parser.add_argument("--port", default="5037")
parser.add_argument("--serial", required=True)
parser.add_argument("--apk", type=Path, required=True)
parser.add_argument("--output", type=Path, required=True)
parser.add_argument("--coin", choices=["BCH", "BSV", "DOGE"], default="BCH")
parser.add_argument("--smoke-only", action="store_true")
parser.add_argument("--export", action="store_true", help="verify Android file-picker export")
args = parser.parse_args()
if not re.fullmatch(r"emulator-\d+", args.serial):
    parser.error("This script requires a dedicated emulator")


def adb(*parts):
    return subprocess.check_output(
        [args.adb, "-P", args.port, "-s", args.serial, *map(str, parts)], timeout=45
    )


def shell(*parts):
    return adb("shell", *parts).decode().strip()


def screen():
    for _ in range(3):
        try:
            result = shell("uiautomator", "dump", "/data/local/tmp/armine-smoke.xml")
            if "dumped to" in result:
                xml = adb("exec-out", "cat", "/data/local/tmp/armine-smoke.xml")
                return list(ET.fromstring(xml).iter("node"))
        except (subprocess.CalledProcessError, ET.ParseError):
            time.sleep(0.5)
    raise AssertionError("Could not read the emulator UI hierarchy")


def find(text, attempts=5, enabled=False, exact=False):
    key = text.casefold()
    for _ in range(attempts):
        matches = [node for node in screen()
                   if (node.get("text", "").casefold() == key if exact else key in node.get("text", "").casefold())
                   and (not enabled or node.get("enabled") == "true")]
        if matches:
            return next((node for node in matches if node.get("text", "").casefold() == text.casefold()), matches[0])
        time.sleep(0.25)
    raise AssertionError(f"Missing UI text: {text}")


def tap(text, exact=True):
    node = find(text, enabled=True, exact=exact)
    tap_at(node.get("bounds"))


def tap_at(bounds):
    left, top, right, bottom = (int(n) for n in re.findall(r"\d+", bounds))
    shell("input", "tap", (left + right) // 2, (top + bottom) // 2)


def open_armine():
    shell("am", "start", "-W", "-n", "dev.armine/.MainActivity")


def select_coin():
    if args.coin != "BCH":
        name = {"BSV": "Bitcoin SV", "DOGE": "Dogecoin"}[args.coin]
        tap("Settings")
        tap("BCH · Bitcoin Cash")
        choices = screen()
        for coin in ("BTC", "BCH", "BSV", "XEC", "DOGE"):
            assert any(node.get("text", "").startswith(coin + " · ") for node in choices)
        tap(f"{args.coin} · {name}")
        tap("Save")
        find(f"{name} ({args.coin})")


def start_smoke():
    tap("I have permission", exact=False)
    tap("Benchmark")
    tap("Smoke · 15 seconds")
    # Frequent hashrate updates prevent uiautomator's idle wait during the run.
    time.sleep(1)


assert shell("getprop", "ro.boot.qemu") == "1", "Emulator boot property missing"
assert shell("getprop", "ro.product.cpu.abi") == "arm64-v8a", "ARM64 emulator required"
print(adb("install", "-r", args.apk).decode().strip(), flush=True)
args.output.mkdir(parents=True, exist_ok=True)
shell("am", "force-stop", "dev.armine")
open_armine()
select_coin()
assert find("Start").get("enabled") == "false", "Consent gate failed"
tap("Device Check")
find("COMPATIBLE_UNTESTED")
find("Native engine self-test: true")
tap("Done")
layout = screen()
stop_button = next(node.get("bounds") for node in layout if node.get("text") == "Stop")
(args.output / "armine-emulator.png").write_bytes(adb("exec-out", "screencap", "-p"))

start_smoke()
time.sleep(15)
find("Time limit reached")
result = json.loads(adb("exec-out", "run-as", "dev.armine", "cat", "files/latest-benchmark.json"))
assert result["outcome"] == "Time limit reached"
assert result["mode"] == "SMOKE" and result["hashes"] > 0
assert result["coin"] == args.coin and result["peak_active_threads"] == 1
assert 15 <= result["duration_seconds"] < 17, result["duration_seconds"]
assert abs(result["hashes"] / result["duration_seconds"] - result["average_hashrate"]) < 0.1
result["test_environment"] = f"Android Emulator API {shell('getprop', 'ro.build.version.sdk')}, arm64-v8a"
result["physical_device_provenance"] = "EMULATOR"
(args.output / "emulator-smoke.json").write_text(json.dumps(result, indent=2) + "\n")
print("PASS foreground ARM64 APK launch, consent gate, native self-test, smoke timer and JSON arithmetic", flush=True)

if args.export:
    tap("Export JSON")
    tap("Save")
    find("Benchmark JSON exported")
    print("PASS export through Android Storage Access Framework", flush=True)

if args.smoke_only:
    raise SystemExit(0)

start_smoke()
tap_at(stop_button)
find("Stopped by user")
print("PASS explicit Stop", flush=True)

start_smoke()
try:
    shell("cmd", "thermalservice", "override-status", "3")
    find("Safety stop")
    assert find("Start").get("enabled") == "false", "Fresh consent is required after a safety stop"
finally:
    shell("cmd", "thermalservice", "reset")
print("PASS emulator-injected SEVERE event, no automatic restart", flush=True)

shell("am", "force-stop", "dev.armine")
open_armine()
select_coin()
tap("I have permission", exact=False)
tap("Benchmark")
tap("Smoke · 15 seconds")
time.sleep(1)
shell("input", "keyevent", "KEYCODE_HOME")
open_armine()
stopped = [node.get("text", "") for node in screen()]
assert any("App lost window focus" in value or "App left the foreground" in value for value in stopped)
print("PASS home navigation stops the session", flush=True)
