#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Capture public reciter metadata for source review, without fetching Quran text, recordings or portraits.

Writes a new research snapshot only. Source permission, complete audio hashes and timing validation still gate adoption.
Owner: Quran_Resources: Project_Manag/Docs/Internal/Categories/audio.md.
"""
import argparse
from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path
import time
import urllib.request

SOURCES = {
    "mp3quran": "https://www.mp3quran.net/api/v3/reciters?language=eng",
    "timing_reads": "https://www.mp3quran.net/api/v3/ayat_timing/reads",
    "alquran": "https://api.alquran.cloud/v1/edition?format=audio&language=ar&type=versebyverse",
}
MAX_METADATA_BYTES = 8_000_000


def report(snapshot):
    reciters = json.loads((snapshot / "mp3quran.json").read_bytes())["reciters"]
    reads = json.loads((snapshot / "timing_reads.json").read_bytes())
    timed = {row["folder_url"]: row for row in reads}
    if len(timed) != len(reads):
        raise ValueError("Timing reads repeat a folder URL; source identities need review")
    eligible = []
    for person in reciters:
        for recording in person["moshaf"]:
            if recording["rewaya_id"] != 1 or recording["surah_list"] != ",".join(map(str, range(1, 115))):
                continue
            if recording["server"] in timed:
                timing = timed[recording["server"]]
                eligible.append({"person_id": person["id"], "name": person["name"], "moshaf_id": recording["id"],
                                 "style": recording["name"], "server": recording["server"], "timing_id": timing["id"]})
    result = {"people_at_source": len(reciters), "timing_reads": len(reads), "complete_hafs_with_timing": len(eligible), "recordings": eligible}
    print(json.dumps(result, indent=2, ensure_ascii=False))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--into", type=Path, help="new research snapshot directory, normally under Scratch/Audit")
    mode.add_argument("--read", type=Path, help="report complete Hafs sources with an exact timing-folder identity; not automatic adoption")
    args = parser.parse_args()
    if args.read is not None:
        report(args.read)
        return
    args.into.mkdir(parents=True, exist_ok=False)
    records = []
    for name, url in SOURCES.items():
        print(f"Reading public reciter metadata: {name}", flush=True)
        request = urllib.request.Request(url, headers={"User-Agent": "Tatmain-source-review/1.0 (public metadata only)"})
        with urllib.request.urlopen(request, timeout=60) as response:
            raw = response.read(MAX_METADATA_BYTES + 1)
        if len(raw) > MAX_METADATA_BYTES:
            raise ValueError(f"Metadata exceeds its bound: {name}, more than {MAX_METADATA_BYTES} bytes")
        parsed = json.loads(raw)
        if not isinstance(parsed, (dict, list)):
            raise ValueError(f"Unexpected {name} JSON root: {type(parsed).__name__}")
        target = args.into / f"{name}.json"
        target.write_bytes(raw)
        target.chmod(0o444)
        records.append({"source": name, "url": url, "file": target.name, "bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest()})
        sizes = {key: len(value) for key, value in parsed.items() if isinstance(value, list)} if isinstance(parsed, dict) else {"root": len(parsed)}
        print(f"Recorded {name}: {len(raw)} bytes, list counts={sizes}", flush=True)
        time.sleep(0.5)
    index = {"purpose": "reciter-source-review", "retrieved_utc": datetime.now(timezone.utc).isoformat(), "sources": records}
    (args.into / "sources.json").write_text(json.dumps(index, indent=2) + "\n")
    print(f"Snapshot complete: {args.into.resolve()}")


if __name__ == "__main__":
    main()
