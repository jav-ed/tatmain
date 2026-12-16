#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""What the phone says about the speed of the app: the frames it has drawn since the counters were last reset, its memory, and how its code was compiled. It only reads (and `--reset` clears the frame counters).

  phone_frames.py                 the frames since the last reset: how many were janky, the time of the median, the 90th, 95th and 99th, the causes the system names; the memory; the compile state
  phone_frames.py --reset         clears the frame counters, so the next snapshot holds only what was done after it (reset, do the thing with a finger, snapshot)
  phone_frames.py --device R3CX50CRV2Y --package com.javedab.tatmain

How to read it (2026-11-06, a Samsung S24 with a debug build): a frame is janky when it took longer than its budget (16.6 ms at 60 Hz, 8.3 ms at 120 Hz); the percentiles are the time from the start of the frame to its end on
the phone, the GPU's included. A debug build is slower than the release one (no R8, checks of the runtime) and its code is compiled by the first use and not before (`status=run-from-apk`), so the first seconds of every use are
interpreted: a number from a debug build is a ceiling, and for a promise a `releaseCheck` build on the phone is measured (Project_Manag/Docs/Investigation/Performance/linker_Performance.md). The counters hold the frames of the
whole life of the process, whatever the user did: reset first when one gesture is the question. Nothing here touches the screen, so it needs no awake phone for the counters that are already there.
"""
import argparse
import re
import sys
from pathlib import Path

# The generic phone tools stay in the app-skills skill; this check is the app's own.
SKILL_CODE = Path(__file__).resolve().parents[4] / ".agents/skills/app-skills/Code"
sys.path.extend([str(SKILL_CODE), str(SKILL_CODE / "Device")])
from adb_tools import adb, pick_serial  # noqa: E402
from machine import app  # noqa: E402

FRAME_LINES = (
    ("Total frames rendered", "frames"),
    ("Janky frames", "janky"),
    ("50th percentile", "p50"),
    ("90th percentile", "p90"),
    ("95th percentile", "p95"),
    ("99th percentile", "p99"),
    ("Number Missed Vsync", "missed vsync"),
    ("Number High input latency", "high input latency"),
    ("Number Slow UI thread", "slow UI thread"),
    ("Number Slow bitmap uploads", "slow bitmap uploads"),
    ("Number Slow issue draw commands", "slow issue draw commands"),
    ("Number Frame deadline missed", "deadline missed"),
    ("50th gpu percentile", "gpu p50"),
    ("90th gpu percentile", "gpu p90"),
    ("95th gpu percentile", "gpu p95"),
    ("99th gpu percentile", "gpu p99"),
)


def frames(serial, package):
    dump = adb(serial, "shell", "dumpsys", "gfxinfo", package)
    if "Total frames rendered" not in dump:
        sys.exit(f"The system has no frame counters for {package}: the app is not running. Open it first.\n{dump[:300]}")
    print("Frames (dumpsys gfxinfo):")
    # Android reports the last histogram bucket as its percentile when the window was completely still.
    if re.search(r"^Total frames rendered:\s+0$", dump, re.MULTILINE):
        print("  frames                     0")
        return
    for text, label in FRAME_LINES:
        match = re.search(rf"^\s*{re.escape(text)}:\s*(.+)$", dump, re.MULTILINE)
        if match:
            print(f"  {label:26} {match.group(1).strip()}")


def memory(serial, package):
    dump = adb(serial, "shell", "dumpsys", "meminfo", package)
    print("Memory (dumpsys meminfo, kB):")
    for text in ("Java Heap:", "Native Heap:", "Graphics:", "Code:", "TOTAL PSS:", "TOTAL RSS:"):
        match = re.search(rf"^\s*{re.escape(text)}\s+(\d+)", dump, re.MULTILINE)
        if match:
            print(f"  {text.rstrip(':'):26} {int(match.group(1)):,}")


def compiled(serial, package):
    dump = adb(serial, "shell", "dumpsys", "package", package)
    states = re.findall(r"\[status=([^\]]+)\] \[reason=([^\]]+)\]", dump)
    debuggable = "DEBUGGABLE" in dump
    print(f"Code (dumpsys package): {'; '.join(f'status={status}, reason={reason}' for status, reason in states) or 'no dexopt state found'}; {'a debug build' if debuggable else 'not debuggable'}")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--reset", action="store_true", help="clear the frame counters and stop")
    parser.add_argument("--device", help="the serial of the phone or emulator (default: the only one connected)")
    parser.add_argument("--package", default=app("android", "package"))
    args = parser.parse_args()
    serial = pick_serial(args.device)
    if args.reset:
        adb(serial, "shell", "dumpsys", "gfxinfo", args.package, "reset")
        print(f"Frame counters of {args.package} cleared on {serial}.")
        return
    print(f"{args.package} on {serial}")
    frames(serial, args.package)
    memory(serial, args.package)
    compiled(serial, args.package)


if __name__ == "__main__":
    main()
