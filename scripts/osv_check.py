#!/usr/bin/env python3
"""Query OSV for resolved public Maven coordinates and pinned upstream hash."""
import argparse
import datetime as dt
import json
from pathlib import Path
from urllib.request import Request, urlopen

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("inventory", type=Path)
parser.add_argument("output", type=Path)
args = parser.parse_args()
inventory = json.loads(args.inventory.read_text())
packages = sorted(set().union(*inventory.values()))
queries = [{"package": {"purl": purl}} for purl in packages]
upstream = "a099bea0461395fc5439b68a0e4bf234686e2a83"
labels = [*packages, upstream]
queries.append({"commit": upstream})
url = "https://api.osv.dev/v1/querybatch"
findings = {}

while queries:
    request = Request(url, json.dumps({"queries": queries}).encode(), {"Content-Type": "application/json"})
    with urlopen(request, timeout=40) as response:
        results = json.load(response)["results"]
    if len(results) != len(queries):
        raise RuntimeError("Incomplete OSV response")
    next_queries, next_labels = [], []
    for label, query, result in zip(labels, queries, results):
        vulnerabilities = [entry["id"] for entry in result.get("vulns", [])]
        if vulnerabilities:
            findings.setdefault(label, []).extend(vulnerabilities)
        if result.get("next_page_token"):
            next_queries.append({**query, "page_token": result["next_page_token"]})
            next_labels.append(label)
    queries, labels = next_queries, next_labels

report = {"retrieved_at_utc": dt.datetime.now(dt.timezone.utc).isoformat(), "source": url,
          "maven_coordinates": len(packages), "upstream_commit": upstream, "findings": findings}
args.output.write_text(json.dumps(report, indent=2) + "\n")
print(f"OSV: {len(packages)} Maven coordinates, {len(findings)} affected entries")
if findings:
    raise SystemExit(1)
