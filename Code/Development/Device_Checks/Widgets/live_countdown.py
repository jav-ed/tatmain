#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Check Tatmain's live update and its next alarm without reading out unrelated notifications."""
import argparse
from pathlib import Path
import re
import sys

TOOLS = Path(__file__).resolve().parents[4] / ".agents/skills/app-skills/Code"
sys.path.extend([str(TOOLS), str(TOOLS / "Device")])
from adb_tools import adb, pick_serial  # noqa: E402
from machine import app  # noqa: E402


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", required=True)
    parser.add_argument("expect", choices=["live", "scheduled", "off"])
    args = parser.parse_args()
    serial = pick_serial(args.device)
    package = app("android", "package")
    notices = adb(serial, "shell", "dumpsys", "notification")
    records = [line for line in notices.splitlines() if "NotificationRecord(" in line
               and f"pkg={package} " in line and "tag=live-prayer " in line]
    alarms = adb(serial, "shell", "dumpsys", "alarm")
    pending = re.findall(rf"(?m)^\s*tag=\*alarm\*:{re.escape(package)}/[\w.]+\.countdown\.CountdownReceiver\s*\n\s*type=RTC origWhen=([^\n]+)", alarms)
    if len(records) != int(args.expect == "live") or len(pending) != {"live": 2, "scheduled": 1, "off": 0}[args.expect]:
        raise SystemExit(f"Expected {args.expect} on {serial}, found {len(records)} notifications and {len(pending)} countdown alarms")
    if records:
        if not all(token in records[0] for token in ("PROMOTED_ONGOING", "ONGOING_EVENT", "sound=null", "vibrate=null")):
            raise SystemExit(f"Expected a silent promoted prayer countdown on {serial}. Check notification access and the channel.")
        print("One silent promoted prayer countdown")
    print("Countdown alarms", sorted(pending) if pending else "none")


if __name__ == "__main__":
    main()
