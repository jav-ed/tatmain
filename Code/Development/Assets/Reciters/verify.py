#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = ["numpy"]
# ///
"""Verify complete remote Hafs recordings, retaining hashes instead of a large binary mirror.

Resumes completed surahs from an atomic job record and interrupted audio only with a strong validator.
The disposable cache is bounded to one audio file (512 MiB). It is never the held-original asset tree.
Only a fully verified 114-surah recording enters --verified; a failed recording stays explicitly rejected.
See Quran_Resources: Project_Manag/Docs/Internal/Categories/audio.md. This job imports no Quran text or translations.
"""
import argparse
from datetime import datetime, timezone
import fcntl
import json
from pathlib import Path
import sys
import time
import urllib.error
import urllib.request

from candidates import candidates, check_job
from inspect_audio import inspect
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import assets_library  # noqa: F401  (puts the tools of Quran_Resources on the import path)
from Acquisition.state import write_json
from Acquisition.transfer import download, discard_verified_cache
from assets_manifest import DEFAULT_ASSETS, load, sha256_file
from fetch_audio import ayah_counts

TIMING = "https://www.mp3quran.net/api/v3/ayat_timing?surah={surah}&read={read}"


def transfer_with_retry(url, audio):
    for attempt in range(3):
        try:
            return download(url, audio)
        except (urllib.error.URLError, TimeoutError, ConnectionError) as error:
            if attempt == 2:
                raise
            print(f"  Transfer interrupted ({type(error).__name__}); retry {attempt + 1}/2 with the same source identity", flush=True)
            time.sleep(3 * (attempt + 1))


def metadata(url):
    request = urllib.request.Request(url, headers={"User-Agent": "Tatmain-recording-verification/1.0"})
    with urllib.request.urlopen(request, timeout=90) as response:
        raw = response.read(4_000_001)
    if len(raw) > 4_000_000:
        raise ValueError(f"Timing response exceeds 4 MB: {url}")
    json.loads(raw)
    return raw


def previous_rejection(recording, job):
    path = job / f"{recording['id']}.rejected.json"
    if not path.exists():
        return None
    rejection = json.loads(path.read_bytes())
    if rejection["source"] != recording or rejection["status"] != "rejected" or not rejection["reason"]:
        raise ValueError(f"Rejected-source checkpoint contradicts this intake: {path}")
    return rejection


def verify_one(recording, counts, job, cache, verified):
    path = job / f"{recording['id']}.json"
    state = json.loads(path.read_bytes()) if path.exists() else {"source": recording, "surahs": {}}
    if state["source"] != recording:
        raise ValueError(f"Source identity changed during verification: {recording['id']}")
    # Recover the small crash window after recording evidence but before discarding its temporary bytes.
    audio = cache / "current.mp3"
    response = audio.with_suffix(".mp3.response.json")
    if audio.is_file() and response.is_file():
        receipt = json.loads(response.read_bytes())
        known = next((row for row in state["surahs"].values() if row["audio_url"] == receipt["url"]), None)
        if known is not None:
            if audio.stat().st_size != known["bytes"] or sha256_file(audio) != known["sha256"]:
                raise ValueError("Completed verification cache differs from its checkpoint; inspect before continuing")
            discard_verified_cache(audio)
    for surah in range(1, 115):
        if str(surah) in state["surahs"]:
            continue
        print(f"{recording['id']} · {recording['name']} · surah {surah}/114", flush=True)
        audio_url = f"{recording['server']}{surah:03d}.mp3"
        # Absence is declared by this snapshot's explicit phase; a failed timing request never becomes absence.
        timing_url = TIMING.format(surah=surah, read=recording["timing_id"]) if recording["timing_id"] is not None else None
        raw = metadata(timing_url) if timing_url is not None else None
        receipt = transfer_with_retry(audio_url, audio)
        evidence = inspect(audio, receipt, raw, surah, counts[surah - 1])
        evidence.update({"audio_url": audio_url, "timing_url": timing_url, "verified_utc": datetime.now(timezone.utc).isoformat()})
        state["surahs"][str(surah)] = evidence
        write_json(path, state)
        discard_verified_cache(audio)
        print(f"  verified {evidence['bytes']} bytes; timing={'accepted' if evidence['timing_rejected'] is None else evidence['timing_rejected']}", flush=True)
        time.sleep(0.5)
    state["status"] = "complete-remote-verification"
    state["retention"] = "Full audio decoded and hashed in disposable cache; originals not held or mirrored."
    destination = verified / path.name
    if destination.exists() and json.loads(destination.read_bytes()) != state:
        raise ValueError(f"Verified source manifest already exists with different evidence: {destination}")
    write_json(destination, state)
    print(f"COMPLETE {recording['id']} · {recording['name']} · all 114 original audio files verified", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--snapshot", required=True, type=Path)
    parser.add_argument("--job", required=True, type=Path)
    parser.add_argument("--verified", required=True, type=Path)
    parser.add_argument("--assets", type=Path, default=DEFAULT_ASSETS)
    parser.add_argument("--timing-mode", choices=["matched", "absent"], default="matched", help="explicit pinned-source phase; absent has whole-surah playback only")
    parser.add_argument("--only", action="append", help="explicit recording ID for a source-specific fresh job; repeat to select several")
    args = parser.parse_args()
    if args.job.resolve().is_relative_to(args.assets.resolve()):
        parser.error("The disposable verification cache must be outside the held-original asset tree")
    metadata_path = args.assets / "Text/Tanzil/quran-data.xml"
    expected = load()["files"]["Text/Tanzil/quran-data.xml"]
    if sha256_file(metadata_path) != expected["sha256"]:
        raise ValueError("Surah-count metadata differs from its verified source")
    counts = ayah_counts(args.assets)
    phase = candidates(args.snapshot, args.timing_mode)
    selected = phase
    if args.only:
        unknown = set(args.only) - {row["id"] for row in selected}
        if unknown:
            parser.error(f"Requested recordings are outside the verified source inventory: {sorted(unknown)}")
        selected = [row for row in selected if row["id"] in args.only]
    print(f"Verifying {len(selected)} candidate recordings; existing people are deduplicated. Full-file cache bound: 512 MiB.", flush=True)
    args.job.mkdir(parents=True, exist_ok=True)
    failures = []
    with (args.job / ".lock").open("w") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        check_job(args.job, phase)  # Refuse a different phase before inspecting or discarding its one-file cache.
        for recording in selected:
            if previous_rejection(recording, args.job) is not None:
                # Do not retry an earlier rejected source against a later source's retained prefix. Review it in an explicit fresh --only job.
                failures.append(recording["id"])
                print(f"SKIP previously rejected {recording['id']}; reason retained in its checkpoint", flush=True)
                continue
            try:
                verify_one(recording, counts, args.job, args.job / "Cache", args.verified)
            except (ValueError, urllib.error.HTTPError) as error:
                if isinstance(error, urllib.error.HTTPError) and error.code not in {404, 410}:
                    raise RuntimeError(f"Source HTTP service stopped; preserve and resume this same job/cache: recording={recording['id']}, status={error.code}, reason={error}") from error
                # A rejected source never enters the app. Independent candidates can still be verified.
                rejection = {"source": recording, "status": "rejected", "reason": str(error), "utc": datetime.now(timezone.utc).isoformat()}
                write_json(args.job / f"{recording['id']}.rejected.json", rejection)
                failures.append(recording["id"])
                print(f"REJECTED {recording['id']}: {error}", flush=True)
                for name in ("current.mp3", "current.mp3.part", "current.mp3.response.json"):
                    path = args.job / "Cache" / name
                    if path.is_symlink():
                        raise ValueError(f"Refusing to clean a linked verification cache: {path}")
                    path.unlink(missing_ok=True)
            except (urllib.error.URLError, TimeoutError, ConnectionError) as error:
                raise RuntimeError(f"Source transport stopped; resume this same job/cache after connectivity recovers: recording={recording['id']}, reason={error}") from error
    if failures:
        raise SystemExit(f"Verification finished with rejected recordings (not adopted): {', '.join(failures)}")
    print("Source verification finished.", flush=True)


if __name__ == "__main__":
    main()
