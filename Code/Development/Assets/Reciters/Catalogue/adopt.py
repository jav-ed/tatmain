#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Append fully verified recordings to the stable app catalogue; never publish an in-progress source job.

The ordered selection pins each evidence file's hash, so background intake cannot change a running build's choices.
Re-running verifies every previously selected byte before appending further complete records.
"""
import argparse
import hashlib
import json
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
import assets_library  # noqa: F401  (puts the tools of Quran_Resources on the import path)
from Acquisition.state import write_json
from report import text as catalogue_report, write_document

ROOT = Path(__file__).resolve().parents[1]
SELECTION = Path(__file__).with_name("selection.json")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    # Complete records the owner left out stay in Verified/ (catalogue_Verification.md, scope stop of 2026-10-27): name the one to adopt.
    parser.add_argument("--only", action="append", help="adopt only this evidence file, for example mp3quran.102.json; repeat for several")
    args = parser.parse_args()
    value = json.loads(SELECTION.read_bytes())
    if value["schema"] != 1 or value["purpose"] != "verified-reciter-catalogue":
        raise ValueError("Unsupported reciter selection")
    known = {row["file"]: row for row in value["recordings"]}
    for name, row in known.items():
        if hashlib.sha256((ROOT / "Verified" / name).read_bytes()).hexdigest() != row["sha256"]:
            raise ValueError(f"Previously adopted source evidence changed: {name}")
    complete = []
    for path in (ROOT / "Verified").glob("*.json"):
        raw = path.read_bytes()
        record = json.loads(raw)
        if record["status"] != "complete-remote-verification" or set(record["surahs"]) != set(map(str, range(1, 115))):
            raise ValueError(f"Incomplete evidence in Verified/: {path}")
        if path.name not in known and (args.only is None or path.name in args.only):
            complete.append((record["surahs"]["114"]["verified_utc"], {"file": path.name, "sha256": hashlib.sha256(raw).hexdigest()}))
    missing = set(args.only or ()) - {row["file"] for _, row in complete}
    if missing:
        raise ValueError(f"Not complete in Verified/ or already adopted: {sorted(missing)}")
    for _, row in sorted(complete):
        value["recordings"].append(row)
        print(f"Added verified recording: {row['file']}")
    # Validate the updated report before publishing selection, then refresh the single documented count/timing list.
    rendered = catalogue_report(value)
    write_json(SELECTION, value)
    write_document(rendered)
    print(f"Stable catalogue selection: {len(value['recordings'])} added recordings; existing nine voices retain their IDs/order.")


if __name__ == "__main__":
    main()
