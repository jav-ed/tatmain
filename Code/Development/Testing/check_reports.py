#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = []
# ///
"""Check fast/UI reports are disjoint and cover every current source test; print counts only."""

import argparse
from collections import Counter
import json
from pathlib import Path
import re
import xml.etree.ElementTree as ET


def report(root, task):
    cases = set()
    counts = Counter()
    skipped = 0
    reports = list((root / "shared/build/test-results" / task).glob("TEST-*.xml"))
    if not reports:
        raise SystemExit(f"No XML reports for {task}. Run its command first.")
    for path in reports:
        suite = ET.parse(path).getroot()
        for case in suite.findall("testcase"):
            if not {"classname", "name"}.issubset(case.attrib):
                raise SystemExit(f"Test case lacks its class or method name: {path}")
            key = (case.attrib["classname"], case.attrib["name"])
            if key in cases:
                raise SystemExit(f"Duplicate reported test: {key}")
            cases.add(key)
            counts[key[0]] += 1
            skipped += int(case.find("skipped") is not None)
            if case.find("failure") is not None or case.find("error") is not None:
                raise SystemExit(f"Failing {task} test: {key}. See the report; assertion details are not printed.")
    if skipped:
        raise SystemExit(f"{task} has {skipped} skipped tests; this does not prove complete group execution.")
    return cases, counts


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.parse_args()
    root = Path(__file__).resolve().parents[3]
    expected = Counter()
    for source_set in ("commonTest", "jvmTest"):
        for path in (root / "shared/src" / source_set).rglob("*.kt"):
            body = path.read_text()
            tests = len(re.findall(r"^\s*@Test\b", body, re.M))
            if not tests:
                continue
            package = re.search(r"^package\s+(\S+)", body, re.M)
            if not package or not re.search(rf"\bclass\s+{re.escape(path.stem)}\b", body):
                raise SystemExit(f"Test declaration layout needs an explicit inventory update: {path}")
            expected[f"{package.group(1)}.{path.stem}"] += tests
    fast, fast_counts = report(root, "jvmFastTest")
    ui, ui_counts = report(root, "jvmUiTest")
    if fast & ui:
        raise SystemExit(f"Fast/UI reports overlap: {sorted(fast & ui)}")
    actual = fast_counts + ui_counts
    if actual != expected:
        raise SystemExit(f"Reports differ from current sources. Missing: {dict(expected - actual)}; extra: {dict(actual - expected)}")
    print(json.dumps({"fast": len(fast), "ui": len(ui), "total": len(fast | ui),
                      "classes": len(actual), "overlap": 0, "source_coverage": "complete"}, indent=2))


if __name__ == "__main__":
    main()
