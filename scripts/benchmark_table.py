#!/usr/bin/env python3
"""Render exported ARMine benchmark JSON as a Markdown table."""
import argparse
import json
from pathlib import Path

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("reports", type=Path, nargs="+")
args = parser.parse_args()
print("| Device | Android | Mode | Threads requested | Duration (s) | Average H/s | Peak H/s | Source | Environment |")
print("|---|---|---|---:|---:|---:|---:|---|---|")


def cell(value):
    return str(value if value is not None else "N/A").replace("|", "\\|").replace("\r", " ").replace("\n", " ")


for report in args.reports:
    row = json.loads(report.read_text())
    fields = (
        "device_model", "android_version", "mode", "requested_threads", "duration_seconds",
        "average_hashrate", "peak_hashrate", "data_source", "test_environment",
    )
    values = [row.get(key) for key in fields]
    print("| " + " | ".join(cell(f"{value:.2f}" if isinstance(value, float) else value) for value in values) + " |")
