#!/usr/bin/env -S uv run --script
"""Read debug app load during a download, without touching the screen, resetting counters or listing files."""
import argparse
import re
import sys
import time

from phone_frames import adb, app, pick_serial


def counter(output, label):
    match = re.search(rf"^{re.escape(label)}:\s*(\d+)", output, re.MULTILINE)
    if not match:
        sys.exit(f"Missing {label} for the running app. Check run-as access and whether a frame has been rendered.")
    return int(match[1])


def main_ticks(stat):
    # /proc/PID/task/PID/stat fields 14 and 15, after the parenthesised thread name.
    fields = stat.rsplit(") ", 1)[-1].split()
    if len(fields) < 13 or not all(n.isdigit() for n in fields[11:13]):
        sys.exit("Cannot read main-thread CPU ticks. Check the debug package is still running and allows run-as.")
    return int(fields[11]) + int(fields[12])


def sample(serial, package, pid):
    root = f"/sdcard/Android/data/{package}/files/Downloads"
    output = adb(serial, "shell", f"""
        run-as {package} cat /proc/{pid}/task/{pid}/stat /proc/{pid}/io &&
        run-as {package} wc -l {root}/queue.txt &&
        dumpsys gfxinfo {package}
    """)
    queued = re.search(rf"^\s*(\d+)\s+{re.escape(root)}/queue.txt$", output, re.MULTILINE)
    if not queued:
        sys.exit(f"Cannot read the saved download queue for {package}. Use a running debug build with a queue on the primary profile.")
    return (time.monotonic(), main_ticks(output.splitlines()[0]), counter(output, "write_bytes"),
            counter(output, "Total frames rendered"), counter(output, "Janky frames"), int(queued[1]))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device")
    parser.add_argument("--samples", type=int, default=5)
    args = parser.parse_args()
    if args.samples < 1:
        parser.error("--samples must be positive")
    serial = pick_serial(args.device)
    package = app("android", "package")
    pid = adb(serial, "shell", "pidof", package).strip()
    if not pid.isdigit():
        sys.exit(f"Expected one running process for {package}, got {pid!r}")
    hz = int(adb(serial, "shell", "getconf", "CLK_TCK"))
    before = sample(serial, package, pid)
    for _ in range(args.samples):
        time.sleep(3)
        after = sample(serial, package, pid)
        elapsed, ticks, written, frames, jank, _ = (b - a for a, b in zip(before, after))
        if min(ticks, written, frames, jank) < 0:
            sys.exit("The app restarted or a counter reset during sampling. Start a fresh measurement.")
        print(f"Queue {before[-1]} -> {after[-1]}, writes {written / 1048576 / elapsed:.1f} MiB/s, "
              f"main {100 * ticks / hz / elapsed:.0f}% of one core, late frames {jank}/{frames}", flush=True)
        before = after


if __name__ == "__main__":
    main()
