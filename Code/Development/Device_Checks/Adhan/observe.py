#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Retain native MediaPlayer/audio/service snapshots and bounded adhan diagnostics; never start playback.

Enable detailed release positions explicitly with: adb shell setprop log.tag.AdhanPlayback DEBUG
This observer records evidence, not an audible-quality or scheduled-delivery verdict.
"""
import argparse
import json
import math
from pathlib import Path
import sys
import time

# The generic phone tools stay in the app-skills skill; this check is the app's own.
SKILL_CODE = Path(__file__).resolve().parents[4] / ".agents/skills/app-skills/Code"
sys.path.extend([str(SKILL_CODE), str(SKILL_CODE / "Device")])
from adb_tools import adb
from machine import app


def summarize(path):
    record = json.loads(path.read_text())
    if record["schema"] != 1 or not record["snapshots"]:
        raise ValueError(f"Expected a schema-1 native adhan observation: {path}")
    snapshots, previous = [], -1
    for index, row in enumerate(record["snapshots"]):
        if not math.isfinite(row["elapsed"]) or row["elapsed"] < previous or not row["service"].startswith("ACTIVITY MANAGER SERVICES"):
            raise ValueError(f"Invalid/nonmonotonic native service snapshot {index}: {path}")
        snapshots.append({"elapsed": row["elapsed"], "service_present": "ServiceRecord{" in row["service"]})
        previous = row["elapsed"]
    log = path.with_suffix(".log").read_text()
    return {"device": record["device"], "snapshots": snapshots,
            "events": [line for line in log.splitlines() if "AdhanPlayback:" in line]}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("out", type=Path, help="new JSON file, with an adjacent .log")
    parser.add_argument("--device")
    parser.add_argument("--summarize", action="store_true", help="read retained service snapshots/log offline; never declares audible quality")
    parser.add_argument("--seconds", type=float, default=8)
    parser.add_argument("--interval", type=float, default=2)
    args = parser.parse_args()
    if args.summarize:
        if args.device:
            parser.error("Offline --summarize must not select a device")
        print(json.dumps(summarize(args.out), indent=2))
        return
    if not args.device:
        parser.error("A native observation requires an explicit --device")
    if args.out.exists() or args.out.with_suffix(".log").exists() or args.out.is_symlink():
        parser.error(f"Observer output must be new: {args.out}")
    if any(not math.isfinite(value) or value <= 0 or value > 60 for value in (args.seconds, args.interval)):
        parser.error("Seconds and interval must be finite, positive and at most sixty")
    started, rows = time.monotonic(), []
    while True:
        elapsed = time.monotonic() - started
        rows.append({"elapsed": round(elapsed, 3), "media_player": adb(args.device, "shell", "dumpsys", "media.player"),
                     "audio": adb(args.device, "shell", "dumpsys", "audio"),
                     "service": adb(args.device, "shell", "dumpsys", "activity", "services", f'{app("android", "package")}/com.example.quran.adhan.AdhanPlaybackService')})
        if elapsed >= args.seconds:
            break
        time.sleep(min(args.interval, max(0, args.seconds - (time.monotonic() - started))))
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps({"schema": 1, "device": args.device, "snapshots": rows}, indent=2) + "\n")
    # Filter by tag before retaining the last lines; logcat -t would discard older app events amid unrelated system traffic.
    log = adb(args.device, "logcat", "-d", "-v", "threadtime", "-s", "AdhanPlayback")
    args.out.with_suffix(".log").write_text("\n".join(log.splitlines()[-300:]) + "\n")
    print(f"Retained {len(rows)} native snapshots: {args.out}, {args.out.with_suffix('.log')}")


if __name__ == "__main__":
    main()
