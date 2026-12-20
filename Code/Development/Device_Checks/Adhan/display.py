#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Watch a scheduled Adhan without waking the phone, interacting with it or recording other apps."""
import argparse
import json
from pathlib import Path
import re
import sys
import time

SKILL_CODE = Path(__file__).resolve().parents[4] / ".agents/skills/app-skills/Code"
sys.path.extend([str(SKILL_CODE), str(SKILL_CODE / "Device")])
from adb_tools import adb
from machine import app


def display(device):
    package = app("android", "package")
    state = adb(device, "shell", (
        "dumpsys power | grep 'mWakefulness='; "
        "dumpsys window policy | grep -E '^ *[a-zA-Z]*(showing|occluded)='; "
        "dumpsys window | grep 'mCurrentFocus='; "
        f"dumpsys activity services {package}/com.example.quran.adhan.AdhanPlaybackService"
    ))

    def field(name, pattern):
        match = re.search(rf"^\s*{name}=({pattern})", state, re.MULTILINE)
        if not match:
            raise ValueError(f"{device} did not report {name} in the Android display snapshot")
        return match[1]

    if "mCurrentFocus=" not in state or "ACTIVITY MANAGER SERVICES" not in state:
        raise ValueError(f"{device} did not report window focus and service status")
    player = f"{package}/com.example.quran.adhan.AdhanLockActivity"
    return {
        "power": field("mWakefulness", r"\w+"),
        "keyguard": field("showing", "true|false") == "true",
        "occluded": field("occluded", "true|false") == "true",
        "player_focused": any(player in line for line in state.splitlines() if "mCurrentFocus=" in line),
        "service_present": "ServiceRecord{" in state,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", required=True)
    parser.add_argument("--seconds", type=int, default=45)
    args = parser.parse_args()
    if not 1 <= args.seconds <= 180:
        parser.error("--seconds must be between 1 and 180")
    start = time.monotonic()
    previous = None
    while time.monotonic() - start < args.seconds:
        snapshot = display(args.device)
        if snapshot != previous:
            print(json.dumps({"elapsed": round(time.monotonic() - start, 2), **snapshot}), flush=True)
            previous = snapshot
        time.sleep(0.5)


if __name__ == "__main__":
    main()
