#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Do the placed widgets draw themselves again in Battery saver, with the app closed?

Moves the clock of a rooted emulator to shortly before a moment (midnight, a prayer time), lets the app set its alarms, closes it, turns Battery saver on and
watches what the widgets say. Emulators only: a phone's clock and battery mode are its owner's. Place the widgets first (place_widget.py). Examples:
  uv run Code/Development/Device_Checks/Widgets/saver_redraw.py --serial emulator-5554 --at "2026-12-23 00:00"
  uv run Code/Development/Device_Checks/Widgets/saver_redraw.py --serial emulator-5554 --at "2026-12-23 12:06" --inexact
Exits 0 when every widget that shows a day or a prayer changed, 1 when one kept the old words.
"""
import argparse
from datetime import datetime, timedelta
from pathlib import Path
import re
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[4]
sys.path.insert(0, str(ROOT / ".agents/skills/app-skills/Code/Device"))
from adb_tools import pick_serial  # noqa: E402
from device import layout  # noqa: E402
from targets import label, walk  # noqa: E402
from machine import app  # noqa: E402


def adb(serial: str, *args: str) -> str:
    run = subprocess.run(["adb", "-s", serial, *args], capture_output=True, text=True, check=False)
    if run.returncode != 0:
        raise SystemExit(f"adb {' '.join(args)} failed on {serial}: {run.stderr.strip() or run.stdout.strip()}")
    return run.stdout


def widget_words(serial: str, package: str) -> list[str]:
    """The spoken descriptions of our widgets on the visible home page: they hold the date, the next prayer and the times."""
    words = [label(node) for window in layout(serial) for node in walk(window) if "widget_art" in str(node.get("resource-id", ""))]
    if not words:
        raise SystemExit("No Tatmain widget on the visible home page: place one with place_widget.py")
    return words


def clock(serial: str) -> datetime:
    return datetime.strptime(adb(serial, "shell", "date", "'+%Y-%m-%d %H:%M:%S'").strip(), "%Y-%m-%d %H:%M:%S")


def process(serial: str, package: str) -> list[str]:
    # pidof exits 1 when nothing runs, which is an answer here.
    return subprocess.run(["adb", "-s", serial, "shell", "pidof", package], capture_output=True, text=True, check=False).stdout.split()


def rest(serial: str, package: str) -> None:
    """Android spares an app from Battery saver for about a minute after it was active, and restarts a killed one at once: a build whose alarm is held passes then too
    (2026-12-22). So the check only counts once the app has left Android's list of active apps."""
    # A debug build and a shrunk one print their id under either name.
    uid = re.search(r"(?:appId|userId)=10(\d+)", adb(serial, "shell", "dumpsys", "package", package))
    if not uid:
        raise SystemExit(f"{package} has no app id on {serial}: is it installed?")
    name = f"u0a{int(uid.group(1))}"
    # The job that drew the widgets holds the app for about ten seconds more.
    for _ in range(25):
        adb(serial, "shell", "am", "make-uid-idle", package)
        active = re.search(r"Active uids: \[([^\]]*)\]", adb(serial, "shell", "dumpsys", "alarm"))
        if not active:
            raise SystemExit("dumpsys alarm lists no active uids: this Android prints the state differently, read it by hand")
        if name not in active.group(1).split():
            return
        time.sleep(1)
    raise SystemExit(f"{package} ({name}) stays active, so Battery saver would not hold its alarms: this run proves nothing")


def alarms(serial: str, package: str) -> list[str]:
    """The redraws of the widgets, and of the prayer times notification when it is on."""
    lines = adb(serial, "shell", "dumpsys", "alarm").splitlines()
    found = []
    for index, line in enumerate(lines):
        if ("REDRAW" in line or "TimetableReceiver" in line) and package in " ".join(lines[index - 1:index + 1]) and line.strip().startswith("tag=") and "origWhen" in (block := " ".join(lines[index:index + 4])):
            when = re.search(r"origWhen=(\S+ \S+)", block)
            flags = re.search(r"flags=(\S+)", block)
            saver = re.search(r"battery_saver=(\S+)", block)
            found.append(f"  due {when.group(1)}  flags {flags.group(1)}  held by Battery saver: {'yes' if '+36' in saver.group(1) else 'no'}")
    return found


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--serial", help="adb serial of the emulator, required if more than one device is connected")
    parser.add_argument("--at", required=True, help='the moment to cross, on the emulator\'s clock: "2026-12-23 00:00"')
    parser.add_argument("--inexact", action="store_true", help="without Alarms & reminders, as on a new install")
    parser.add_argument("--normal", action="store_true", help="leave Battery saver off, to compare how late a redraw comes")
    parser.add_argument("--lead", type=int, default=60, help="seconds before the moment; an inexact alarm gets more leeway the earlier it is set")
    parser.add_argument("--wait", type=int, default=40, help="seconds to watch after the moment")
    args = parser.parse_args()
    serial = pick_serial(args.serial)
    if not serial.startswith("emulator-"):
        raise SystemExit(f"{serial} is not an emulator. This check moves the clock and the battery mode.")
    if adb(serial, "shell", "id", "-u").strip() != "0":
        raise SystemExit("The clock needs a rooted emulator: run `adb root` on a google_apis image first.")
    try:
        sys.exit(0 if cross(serial, args) else 1)
    finally:
        adb(serial, "shell", "cmd", "power", "set-mode", "0")
        adb(serial, "shell", "dumpsys", "battery", "reset")


def cross(serial: str, args: argparse.Namespace) -> bool:
    package = app("android", "package")
    moment = datetime.strptime(args.at, "%Y-%m-%d %H:%M")
    # The date only changes at midnight, the prayer widgets at both.
    midnight = (moment.hour, moment.minute) == (0, 0)

    if clock(serial) >= moment - timedelta(seconds=args.lead):
        # After a step back the last drawing stayed on the home screen (2026-12-22), so the run would compare the wrong words.
        raise SystemExit(f"The emulator's clock is at {clock(serial)}. This check only moves it forward: name a later moment.")

    adb(serial, "shell", "cmd", "power", "set-mode", "0")
    adb(serial, "shell", "settings", "put", "global", "auto_time", "0")
    adb(serial, "shell", "cmd", "appops", "set", "--uid", package, "SCHEDULE_EXACT_ALARM", "deny" if args.inexact else "allow")
    adb(serial, "shell", "date", (moment - timedelta(seconds=args.lead)).strftime("%m%d%H%M%Y.%S"))
    # Opening and leaving the app draws every widget at the new time and sets its alarm.
    adb(serial, "shell", "am", "start", "-W", "-n", f"{package}/com.example.quran.MainActivity")
    time.sleep(1)
    adb(serial, "shell", "input", "keyevent", "HOME")
    time.sleep(7)
    # Android refuses to set the mode while it thinks the phone is charging.
    adb(serial, "shell", "dumpsys", "battery", "unplug")
    adb(serial, "shell", "cmd", "power", "set-mode", "0" if args.normal else "1")
    # `am kill` spares a process that still holds a Glance session, and a living app escapes the restriction. Ending it as root keeps the alarms, force-stop would take them.
    for pid in process(serial, package):
        adb(serial, "shell", "kill", "-9", pid)
    before = widget_words(serial, package)
    # Last, right before the alarms are read: a drawing job can bring the app back while the page is being read.
    rest(serial, package)
    now = clock(serial)
    if now >= moment:
        raise SystemExit(f"The set-up took until {now}, past the moment {moment}: the emulator is too slow, raise --lead")
    print(f"{now}  Battery saver {'off' if args.normal else 'on'}, app process: {' '.join(process(serial, package)) or 'none'}")
    due = alarms(serial, package)
    print("\n".join(due))
    if not any(f"due {args.at}:" in line for line in due):
        raise SystemExit(f"No redraw is due at {args.at}. A prayer time moves by a minute from day to day: take the moment from the lines above.")
    while True:
        time.sleep(2)
        after = widget_words(serial, package)
        now = clock(serial)
        changed = len(after) == len(before) and all(a != b for a, b in zip(before, after) if midnight or b.startswith("Next prayer"))
        if changed or now > moment + timedelta(seconds=args.wait):
            break
    for old, new in zip(before, after):
        print(f"  before: {old}\n  after:  {new}")
    print(f"{now}  {'every widget changed' if changed else 'STALE: a widget kept its old words'}, {(now - moment).total_seconds():.0f} s after the moment")
    return changed


if __name__ == "__main__":
    main()
