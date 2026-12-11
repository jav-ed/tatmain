#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Inspect pinned reciter metadata and choose one explicit intake phase, without loading Quran text or NumPy."""
import argparse
import hashlib
import json
from pathlib import Path
from urllib.parse import urlparse

# Native ayah voices and held Raad already represent these people; preserve their existing identities.
# Maher Al-Muaiqly (102) left this set on 2026-12-02: his voice moves to MP3Quran's set 102, whose files QUD times (owner, 2026-12-01).
REPRESENTED = {123, 118, 54, 31, 5, 74, 4, 221}
PRIORITY = [112, 30, 62, 92, 53, 109, 86, 245, 258, 250]
ALL_SURAHS = ",".join(map(str, range(1, 115)))


def snapshot_records(snapshot):
    index = json.loads((snapshot / "sources.json").read_bytes())
    if index["purpose"] != "reciter-source-review":
        raise ValueError(f"Expected the explicit reciter-source snapshot: {snapshot}")
    seen = set()
    for entry in index["sources"]:
        name = entry["file"]
        if Path(name).name != name or name in seen:
            raise ValueError(f"Unsafe or duplicate source-inventory filename: {name!r}")
        seen.add(name)
        path = snapshot / name
        if path.is_symlink() or not path.is_file():
            raise ValueError(f"Source inventory needs a regular retained response: {path}")
        with path.open("rb") as source:
            digest = hashlib.file_digest(source, "sha256").hexdigest()
        if path.stat().st_size != entry["bytes"] or digest != entry["sha256"]:
            raise ValueError(f"Source inventory differs from its receipt: {path}")
    if not {"mp3quran.json", "timing_reads.json"} <= seen:
        raise ValueError(f"Snapshot lacks checked reciter/timing responses: {snapshot}")
    people = json.loads((snapshot / "mp3quran.json").read_bytes())["reciters"]
    reads = json.loads((snapshot / "timing_reads.json").read_bytes())
    timed = {row["folder_url"]: row for row in reads}
    if len(timed) != len(reads):
        raise ValueError("Timing inventory repeats a folder URL; review source identity")
    return people, timed


def complete(recording):
    return recording["rewaya_id"] == 1 and recording["surah_list"] == ALL_SURAHS


def candidates(snapshot, timing_mode="matched"):
    if timing_mode not in {"matched", "absent"}:
        raise ValueError(f"Unsupported explicit timing mode: {timing_mode!r}")
    people, timed = snapshot_records(snapshot)
    # Phase two adds people without any complete timed set; alternate sets must not inflate voice counts.
    timed_people = {person["id"] for person in people for recording in person["moshaf"]
                    if complete(recording) and recording["server"] in timed}
    result, identities = [], set()
    for person in people:
        if person["id"] in REPRESENTED or timing_mode == "absent" and person["id"] in timed_people:
            continue
        for recording in person["moshaf"]:
            if not complete(recording):
                continue
            timing = timed.get(recording["server"])
            if (timing is not None) != (timing_mode == "matched"):
                continue
            url = urlparse(recording["server"])
            if url.scheme != "https" or not url.hostname or not url.hostname.endswith(".mp3quran.net") or not url.path.endswith("/") or url.username or url.password or url.query or url.fragment:
                raise ValueError(f"Unexpected source server: {recording['server']}")
            if person["id"] in identities:
                raise ValueError(f"Several eligible complete Hafs sets for person {person['id']}; select their identities explicitly")
            identities.add(person["id"])
            result.append({"person_id": person["id"], "id": f"mp3quran.{recording['id']}",
                           "name": person["name"], "moshaf_id": recording["id"], "style": recording["name"],
                           "server": recording["server"], "timing_id": timing["id"] if timing is not None else None,
                           "folder": f"mp3quran-{recording['id']}"})
    return sorted(result, key=lambda row: (PRIORITY.index(row["person_id"]) if row["person_id"] in PRIORITY else len(PRIORITY), row["name"]))


def check_job(job, selected):
    if not job.is_dir() or job.is_symlink():
        raise ValueError(f"Expected an explicit existing intake job: {job}")
    expected = {row["id"]: row for row in selected}
    paths = list(job.glob("mp3quran.*.json"))
    for path in paths:
        if path.is_symlink():
            raise ValueError(f"A source checkpoint must be regular retained evidence: {path}")
        source = json.loads(path.read_bytes())["source"]
        if source != expected.get(source["id"]):
            raise ValueError(f"Checkpoint source differs from this snapshot/phase: {path}")
    return len(paths)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--snapshot", required=True, type=Path)
    parser.add_argument("--timing-mode", choices=["matched", "absent"], default="matched")
    parser.add_argument("--check-job", type=Path, help="verify existing complete/partial/rejected source identities without resuming transfers")
    parser.add_argument("--list", action="store_true", help="list eligible identities, without selecting app voices")
    args = parser.parse_args()
    selected = candidates(args.snapshot, args.timing_mode)
    print(f"Pinned {args.timing_mode} phase: {len(selected)} complete Hafs candidates after person deduplication.")
    if args.check_job is not None:
        print(f"Unchanged checkpoint identities: {check_job(args.check_job, selected)}")
    if args.list:
        for row in selected:
            print(f"{row['id']} · person={row['person_id']} · {row['name']} · timing_id={row['timing_id']}")


if __name__ == "__main__":
    main()
