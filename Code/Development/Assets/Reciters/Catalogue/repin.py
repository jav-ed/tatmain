#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Take a new verdict on lead-in tables into evidence that is already adopted, and nothing else.

adopt.py and the Gradle catalogue stop when a pinned evidence file changes, on purpose. This is the one deliberate way around that, for the surahs whose table was refused for one row too many
before the lead-in rule (2026-11-30). verify.py checks the recordings again into a folder of their own (--verified DIR); this reads that folder.

  repin.py --fresh DIR            shows per recording what would change, writes nothing
  repin.py --fresh DIR --write    writes the evidence, its hash in selection.json (the order stays) and the report

It stops when anything but the verdict differs: another source, audio hash, size, ETag, length, address or table, or another verdict on a surah that was not refused for one row too many.
The rows of those other surahs stay byte for byte as they were. Steps: Project_Manag/Docs/Assets/Reciters/timing_Lead_In_Row.md
"""
import argparse
import hashlib
import json
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
import assets_library  # noqa: F401  (puts the tools of Quran_Resources on the import path)
from Acquisition.state import write_json
from records import SELECTION, selected_records
from report import text as catalogue_report, write_document
from timing_gaps import CAUSES, cause_of

VERIFIED = Path(__file__).resolve().parents[1] / "Verified"
# The only fields that a new look at the same file and the same table may change.
VERDICT = {"timing_rejected", "timing_fit", "verified_utc"}


def merged(old, new):
    """The old evidence with the new verdicts of its lead-in surahs, and those surahs."""
    name = old["source"]["id"]
    if {key: value for key, value in old.items() if key != "surahs"} != {key: value for key, value in new.items() if key != "surahs"}:
        raise ValueError(f"{name}: source, status or retention differ from the adopted evidence")
    if set(old["surahs"]) != set(new["surahs"]):
        raise ValueError(f"{name}: the new evidence does not hold the same surahs")
    surahs, looked_at = {}, []
    for surah, before in old["surahs"].items():
        after = new["surahs"][surah]
        changed = sorted(key for key in set(before) | set(after) if key not in VERDICT and (key not in before or key not in after or before[key] != after[key]))
        if changed:
            raise ValueError(f"{name}, surah {surah}: {', '.join(changed)} differ, so this is not the recording or the table that was adopted")
        if cause_of(before["timing_rejected"]) == CAUSES[2]:
            surahs[surah] = after
            looked_at.append(surah)
        elif before["timing_rejected"] != after["timing_rejected"]:
            raise ValueError(f"{name}, surah {surah}: its verdict changed from {before['timing_rejected']!r} to {after['timing_rejected']!r}, and it has no lead-in row")
        else:
            surahs[surah] = before
    if not looked_at:
        raise ValueError(f"{name}: no surah of it was refused for one row too many, there is nothing to take in")
    return {**old, "surahs": surahs}, looked_at


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--fresh", required=True, type=Path, help="the --verified folder of the new check")
    parser.add_argument("--write", action="store_true")
    args = parser.parse_args()
    fresh = sorted(args.fresh.glob("mp3quran.*.json"))
    if not fresh:
        parser.error(f"No finished recording in {args.fresh}")
    selection = json.loads(SELECTION.read_bytes())
    pins = {row["file"]: row for row in selection["recordings"]}
    adopted = {record["source"]["id"]: record for record in selected_records(selection)}  # checks every pin before anything is read
    results = {}
    for path in fresh:
        if path.name not in pins:
            raise ValueError(f"{path.name} is not an adopted recording: adopt.py takes in new ones")
        evidence, looked_at = merged(adopted[path.stem], json.loads(path.read_bytes()))
        results[path.name] = evidence
        verdicts = {}
        for surah in looked_at:
            verdicts.setdefault(cause_of(evidence["surahs"][surah]["timing_rejected"]), []).append(int(surah))
        print(f"{path.stem} {evidence['source']['name']}: {len(looked_at)} surahs had one row too many")
        for cause, numbers in verdicts.items():
            print(f"  now {cause}: {len(numbers)}" + ("" if cause == CAUSES[0] else f" {sorted(numbers)}"))
    if not args.write:
        print("Nothing written. Run again with --write to take it in.")
        return
    for name, evidence in results.items():
        write_json(VERIFIED / name, evidence)
        pins[name]["sha256"] = hashlib.sha256((VERIFIED / name).read_bytes()).hexdigest()
    write_json(SELECTION, selection)
    write_document(catalogue_report(selection))
    print(f"Re-pinned {len(results)} recordings; the order of the voices is unchanged.")


if __name__ == "__main__":
    main()
