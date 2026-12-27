#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""The app is started over itself while its first downloads come down, as the restore of a backup does it on a new phone (the task is cleared, the process stays). It must not stop, and everything must arrive.

    uv run Code/Development/Device_Checks/Updates/reopened_during_download.py APP.apk Scratch/Screenshots/Reopened --session HANDLE

HANDLE is an emulator you started with --read-only: the app and its folder are removed from it first. Give it a released build that still has the fault to see the check fail (0.18.0 and older).
"""
import argparse
import sys
import time
from pathlib import Path

from phone_language import clear_app
from translation_update import APP, Check, adb, install, say

FOLDER = f"/sdcard/Android/data/{APP}/files/Downloads"
# FLAG_ACTIVITY_NEW_TASK and FLAG_ACTIVITY_CLEAR_TASK, the flags of PortablePage.kt.
CLEAR_TASK = "0x10008000"
ACTIVITY = f"{APP}/com.example.quran.MainActivity"
FACES = "faces.ok"
REOPENED = 8


def names(folder):
    answer = adb("shell", "ls", "-a", f"{FOLDER}/{folder}")
    return [] if "No such file" in answer else [name for name in answer.split() if name not in (".", "..")]


def wait_for(what, holds, seconds):
    until = time.monotonic() + seconds
    while not (found := holds()):
        if time.monotonic() > until:
            sys.exit(f"FAILED: {what} after {seconds} seconds. Staging: {names('.staging')}, ready: {names('ready')}")
        time.sleep(0.2)
    return found


def arrived():
    return sum(name.endswith(".file") for name in names(".staging/faces"))


def network(speed, delay):
    """A slow connection of a phone keeps the photographs coming long enough to be met. Only this emulator is slowed."""
    adb("emu", "network", "speed", speed)
    adb("emu", "network", "delay", delay)


def crashes():
    return [line for line in adb("logcat", "-d", "-b", "crash").splitlines() if line.strip()]


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("apk")
    parser.add_argument("out", type=Path)
    parser.add_argument("--session", required=True)
    args = parser.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)

    clear_app()
    install(args.apk)
    network("full", "none")
    adb("shell", "am", "start", "-n", ACTIVITY)
    wait_for("no download has begun", lambda: names(".staging"), 60)
    process = adb("shell", "pidof", APP).strip()
    # Arabic (Quran) comes first and at full speed; the connection slows down for the photographs, which are many small files.
    wait_for("Arabic (Quran) did not arrive", lambda: "reading_quran.ok" in names("ready"), 40)
    network("full", "60")
    met = 0
    for _ in range(REOPENED):
        # The start before this one is fetching the photographs now; the new one gets the time to fetch them too, for that is when both write the same file.
        if not wait_for("the photographs do not come down", lambda: FACES in names("ready") or arrived() > 0, 30) or FACES in names("ready"):
            break
        before = arrived()
        adb("shell", "am", "start", "-f", CLEAR_TASK, "-n", ACTIVITY)
        time.sleep(3)
        if stopped := crashes():
            sys.exit(f"FAILED: the app stopped when it was started over itself, at start {met + 1}, with {before} photographs here:\n" + "\n".join(stopped[:14]))
        met += 1
    if met < 3:
        sys.exit(f"FAILED: only {met} starts met the photographs coming down, so this proves nothing. The connection has to be slower.")
    if (now := adb("shell", "pidof", APP).strip()) != process:
        sys.exit(f"FAILED: the process changed from {process} to {now}, so the starts did not share one")
    say(f"ok  {met} starts in one process while the photographs came down, and the app never stopped")
    network("full", "none")
    wait_for("the photographs did not arrive", lambda: FACES in names("ready"), 60)
    if stopped := crashes():
        sys.exit("FAILED: the app stopped while the rest arrived:\n" + "\n".join(stopped[:14]))
    Check(args.out).shot("arrived")
    say(f"ok  the photographs arrived. Ready: {names('ready')}")
    say("PASSED")


if __name__ == "__main__":
    main()
