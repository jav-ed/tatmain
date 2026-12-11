#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Compare profiling runs only after every folded-key and original-result/range fingerprint agrees."""
import argparse
import json
from pathlib import Path


def read(folder, runtime):
    path = folder / f"{runtime}.jsonl"
    rows = [json.loads(line) for line in path.read_text().splitlines() if line.startswith('{"kind":')]
    if not rows or rows[-1]["kind"] != "complete":
        raise RuntimeError(f"Incomplete profiling run: {path}")
    return rows


def fingerprints(rows):
    return {(row["kind"], row.get("name", row.get("source"))): row["sha256"] for row in rows
            if row["kind"] in ("key_fingerprint", "result_fingerprint")}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("before", type=Path)
    parser.add_argument("after", type=Path)
    parser.add_argument("--runtime", choices=["jvm", "android"], default="jvm")
    args = parser.parse_args()
    before = read(args.before, args.runtime)
    after = read(args.after, args.runtime)
    left, right = fingerprints(before), fingerprints(after)
    if not left or left != right:
        changed = [str(key) for key in left.keys() | right.keys() if left.get(key) != right.get(key)]
        raise RuntimeError(f"Search identity differs or fingerprint evidence is missing: {changed}")
    measurements = {row["name"]: row for row in before if row["kind"] == "measurement"}
    changes = []
    for row in after:
        name = row.get("name", "")
        if row["kind"] != "measurement" or name not in measurements or not name.startswith("translation."):
            continue
        old = measurements[name]
        change = {"name": name, "before_median_ms": old["median_ms"], "after_median_ms": row["median_ms"],
                  "median_speedup": old["median_ms"] / row["median_ms"], "before_allocated_bytes": old["median_allocated_bytes"],
                  "after_allocated_bytes": row["median_allocated_bytes"]}
        changes.append(change)
        print(json.dumps(change))
    result = {"runtime": args.runtime, "matching_fingerprints": len(left), "measurements": changes,
              "before_loaders": [row for row in before if row["kind"] == "loader"],
              "after_loaders": [row for row in after if row["kind"] == "loader"],
              "before_caches": [row for row in before if row["kind"] == "cache"],
              "after_caches": [row for row in after if row["kind"] == "cache"]}
    target = args.after / f"comparison-{args.runtime}.json"
    target.write_text(json.dumps(result, indent=2) + "\n")
    print(f"All {len(left)} key/result fingerprints agree; saved {target}")


if __name__ == "__main__":
    main()
