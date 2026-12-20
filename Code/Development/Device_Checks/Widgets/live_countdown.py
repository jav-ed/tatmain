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
    parser.add_argument("--timetable", choices=["visible", "hidden", "off"])
    args = parser.parse_args()
    serial = pick_serial(args.device)
    package = app("android", "package")
    notices = adb(serial, "shell", "dumpsys", "notification")
    alarms = adb(serial, "shell", "dumpsys", "alarm")

    def check(tag, receiver, expect, active, alarm_count):
        records = [line for line in notices.splitlines() if "NotificationRecord(" in line
                   and f"pkg={package} " in line and f"tag={tag} " in line]
        pattern = rf"(?m)^\s*tag=\*alarm\*:{re.escape(package)}/[\w.]+\.{receiver}\s*\n\s*type=RTC origWhen=([^\n]+)"
        pending = re.findall(pattern, alarms)
        if len(records) != int(active) or len(pending) != alarm_count:
            raise SystemExit(f"Expected {tag} {expect} on {serial}, found {len(records)} notifications and {len(pending)} alarms")
        required = ["ONGOING_EVENT", "sound=null", "vibrate=null"]
        if tag == "live-prayer":
            required.append("PROMOTED_ONGOING")
        if records and not all(token in records[0] for token in required):
            raise SystemExit(f"Expected a silent ongoing {tag} on {serial} with {required}. Check access and the channel.")
        print(tag, expect, "alarms", sorted(pending) if pending else "none")

    check("live-prayer", "CountdownReceiver", args.expect, args.expect == "live",
          {"live": 2, "scheduled": 1, "off": 0}[args.expect])
    if args.timetable:
        check("prayer-timetable", "TimetableReceiver", args.timetable, args.timetable == "visible",
              int(args.timetable != "off"))


if __name__ == "__main__":
    main()
