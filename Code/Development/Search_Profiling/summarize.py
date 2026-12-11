#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Summarize numeric profiling records and optional JFR samples; never inspects or prints imported text."""
import argparse
from collections import Counter
import json
from pathlib import Path
import subprocess


def records(path):
    return [json.loads(line) for line in path.read_text().splitlines() if line.startswith('{"kind":')]


def flight_recording(path):
    result = subprocess.run(["jfr", "print", "--json", "--events", "jdk.ObjectAllocationSample,jdk.ExecutionSample,jdk.GarbageCollection", str(path)],
                            capture_output=True, text=True, check=True)
    events = json.loads(result.stdout)["recording"]["events"]
    allocations = Counter()
    execution = Counter()
    gc_count = 0
    for event in events:
        values = event["values"]
        if event["type"] == "jdk.GarbageCollection":
            gc_count += 1
            continue
        frames = (values.get("stackTrace") or {}).get("frames", [])
        # Attribute to the nearest app frame, not just java.lang.String or a runtime allocator.
        locations = []
        for frame in frames:
            method = frame["method"]
            name = method["type"]["name"].replace('/', '.') + "." + method["name"]
            if name.startswith("com.example.quran."):
                locations.append(name)
        location = locations[0] if locations else "outside_app"
        if event["type"] == "jdk.ObjectAllocationSample":
            allocations[location] += values["weight"]
        elif event["type"] == "jdk.ExecutionSample":
            execution[location] += 1
    return {"sampled_allocation_weight_bytes": allocations.most_common(10), "execution_samples": execution.most_common(10), "gc_events": gc_count}


def summarize(output):
    summary = {}
    build = json.loads((output / "build.json").read_text())
    summary["provenance"] = {"kotlin": build["kotlin"], "source_sha256": build["sources"],
                             "baseline_ref": build.get("baseline_ref"), "input_ids": build["input_ids"],
                             "input_sha256": {line.split('\t')[0]: line.split('\t')[2] for line in (output / "corpus/inputs.tsv").read_text().splitlines()}}
    for name in ("jvm", "android"):
        path = output / f"{name}.jsonl"
        if path.exists():
            data = records(path)
            if not data or data[-1]["kind"] != "complete":
                raise RuntimeError(f"Incomplete profiling output: {path}")
            summary[name] = data
        comparison = output / f"comparison-{name}.json"
        if comparison.exists():
            summary[f"comparison_{name}"] = json.loads(comparison.read_text())
    jfr = output / "search.jfr"
    if jfr.exists():
        summary["jfr"] = flight_recording(jfr)
    target = output / "summary.json"
    target.write_text(json.dumps(summary, indent=2) + "\n")
    for runtime in ("jvm", "android"):
        for row in summary.get(runtime, []):
            if row["kind"] == "measurement":
                print(f"{runtime:7} {row['name']:51} median={row['median_ms']:9.3f} ms p95={row['p95_ms']:9.3f} ms alloc={row['median_allocated_bytes']}")
            elif row["kind"] in ("loader", "arabic_corpus", "arabic_rows", "index_size"):
                print(runtime, json.dumps(row))
    if "jfr" in summary:
        print(json.dumps(summary["jfr"], indent=2))
    print(f"Saved {target}")
    return summary


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path, nargs="+")
    parser.add_argument("--archive", type=Path, help="also preserve all supplied runs and available comparisons in one numeric evidence file")
    args = parser.parse_args()
    if len({folder.name for folder in args.output}) != len(args.output):
        parser.error("Run folder names must be distinct for an unambiguous archive")
    summaries = {folder.name: summarize(folder) for folder in args.output}
    if args.archive is not None:
        args.archive.write_text(json.dumps({"runs": summaries}, indent=2) + "\n")
        print(f"Archived {len(summaries)} runs to {args.archive}")


if __name__ == "__main__":
    main()
