#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""How much of one CPU core each busy thread of the app takes while a screen stays open (the adhan player playing, Home
breathing): `top -H` over a window of seconds, several times, then the frames drawn meanwhile. It only reads; open the
screen first (it never taps), and keep the phone awake (AGENTS.md rule 10).

    uv run Code/Development/Device_Checks/Performance/thread_share.py --device R3CX50CRV2Y --runs 3 --seconds 8

A share is of one core (100 % = one core busy all the time). `main` is the app's own thread name for the UI thread,
`RenderThread` draws, `GLThread …` paints the shaders. A debug build is a ceiling: measure a `releaseCheck` build for a
promise (phone_frames.py says how the code was compiled).
"""
import argparse
import re
import sys
from pathlib import Path

# The generic phone tools stay in the app-skills skill; this check is the app's own.
SKILL_CODE = Path(__file__).resolve().parents[4] / ".agents/skills/app-skills/Code"
sys.path.extend([str(SKILL_CODE), str(SKILL_CODE / "Device")])
from adb_tools import adb, ensure_awake, pick_serial  # noqa: E402
from machine import app  # noqa: E402
from phone_frames import compiled, frames  # noqa: E402


def busiest(serial: str, pid: str, seconds: int, count: int) -> list[tuple[float, str]]:
    """The threads of the process by their share over the window, the busiest first."""
    # top's first sample counts from the thread's start, so it takes two and reads the second, which covers the window.
    out = adb(serial, "shell", "top", "-H", "-b", "-n", "2", "-d", str(seconds), "-p", pid, "-o", "TID,%CPU")
    second = out.split("TID")[-1].splitlines()[1:]
    rows = []
    for line in second:
        found = re.match(r"\s*(\d+)\s+([\d.]+)\s*$", line)
        if found:
            rows.append((float(found.group(2)), found.group(1)))
    if not rows:
        raise SystemExit(f"top printed no threads for process {pid}:\n{out[-600:]}")
    # top names the process, not the thread: the kernel keeps each thread's own name in comm (`main` is the UI thread).
    named = []
    for share, tid in sorted(rows, reverse=True)[:count]:
        name = adb(serial, "shell", "cat", f"/proc/{pid}/task/{tid}/comm").strip()
        named.append((share, "main" if tid == pid else name))
    return named


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--device")
    parser.add_argument("--package", default=app("android", "package"))
    parser.add_argument("--runs", type=int, default=3)
    parser.add_argument("--seconds", type=int, default=8)
    parser.add_argument("--top", type=int, default=5, help="how many threads to list per run")
    args = parser.parse_args()
    serial = pick_serial(args.device)
    ensure_awake(serial)
    pid = adb(serial, "shell", "pidof", args.package).strip()
    if not pid:
        raise SystemExit(f"{args.package} is not running on {serial}: open the screen to measure first.")
    compiled(serial, args.package)
    adb(serial, "shell", "dumpsys", "gfxinfo", args.package, "reset")
    for run in range(1, args.runs + 1):
        if adb(serial, "shell", "pidof", args.package).strip() != pid:
            raise SystemExit(f"The process {pid} of {args.package} ended during the measurement.")
        shares = busiest(serial, pid, args.seconds, args.top)
        print(f"Run {run}, {args.seconds} s: " + ", ".join(f"{name} {share:.0f} %" for share, name in shares))
    frames(serial, args.package)


if __name__ == "__main__":
    main()
