#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Report stable catalogue size and current verification checkpoints without printing Quran or translation text."""
import argparse
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent


def describe(record, label):
    entries = list(record["surahs"].values())
    print(f"{label} {record['source']['id']} · {record['source']['name']} · {sum(entry['bytes'] for entry in entries)} bytes · {sum(entry['timing_rejected'] is None for entry in entries)}/114 timing lists accepted")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--job", type=Path)
    parser.add_argument("--summary", action="store_true", help="omit adopted voices and show only the first line of each rejection; exact evidence paths remain")
    parser.add_argument("--ready", action="store_true", help="also list complete source records not yet selected for the app")
    parser.add_argument("--rejected", action="store_true", help="show exact source rejection reasons from --job")
    args = parser.parse_args()
    if args.rejected and args.job is None:
        parser.error("--rejected requires the explicit --job directory")
    selected = json.loads((ROOT / "Catalogue" / "selection.json").read_bytes())["recordings"]
    if not args.summary:
        for row in selected:
            record = json.loads((ROOT / "Verified" / row["file"]).read_bytes())
            describe(record, "ADOPTED")
    completed = list((ROOT / "Verified").glob("*.json"))
    if args.ready:
        known = {row["file"] for row in selected}
        for path in sorted(completed):
            if path.name not in known:
                describe(json.loads(path.read_bytes()), "READY FOR ADOPTION")
    print(f"Additional app voices: {len(selected)}; complete verification records: {len(completed)}")
    if args.job is not None:
        rejected = list(args.job.glob("*.rejected.json"))
        states = [path for path in args.job.glob("mp3quran.*.json") if not path.name.endswith(".rejected.json")]
        if states:
            latest = json.loads(max(states, key=lambda path: path.stat().st_mtime_ns).read_bytes())
            print(f"LATEST CHECKPOINT {latest['source']['id']} · {latest['source']['name']} · {len(latest['surahs'])}/114 files verified")
        print(f"Explicit rejected candidates: {len(rejected)}")
        if args.rejected:
            for path in sorted(rejected):
                record = json.loads(path.read_bytes())
                if record["status"] != "rejected" or not record["reason"].strip():
                    raise ValueError(f"Expected an explicit source rejection and reason: {path}")
                print(f"REJECTED {record['source']['id']} · {record['source']['name']} · evidence={path}")
                reason = record["reason"].rstrip()
                print(reason.splitlines()[0] if args.summary else reason)


if __name__ == "__main__":
    main()
