"""Measure two warmed-up drags on the Arabic size ruler in the disposable preview only."""
import argparse
import sys
import time
from pathlib import Path

from phone_frames import frames
from adb_tools import adb, ensure_awake, pick_serial, verify_installed_apk
from device import center, find, layout

PACKAGE = "com.javedab.tatmain.inkpreview"


def foreground(serial):
    ensure_awake(serial)
    focus = adb(serial, "shell", "dumpsys window | grep mCurrentFocus")
    if f"{PACKAGE}/com.example.quran.MainActivity" not in focus:
        sys.exit(f"Expected the disposable preview in front on {serial}. Stopped before input. {focus.strip()}")


def drag(serial):
    foreground(serial)
    windows = layout(serial)
    minus = find(windows, "Decrease Arabic size")
    plus = find(windows, "Increase Arabic size")
    if not minus or not plus or not find(windows, "Text size"):
        sys.exit(f"Text size must be open with both Arabic size buttons visible on {serial}")
    x1, y1 = center(minus)
    x2, y2 = center(plus)
    if y1 != y2 or x1 == x2:
        sys.exit(f"Expected a horizontal ruler between {(x1, y1)} and {(x2, y2)} on {serial}")
    start, end = [round(x1 + (x2 - x1) * fraction) for fraction in (0.37, 0.55)]
    foreground(serial)
    adb(serial, "shell", "input", "swipe", str(start), str(y1), str(end), str(y1), "900")
    time.sleep(1)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", required=True)
    parser.add_argument("--apk", type=Path, required=True)
    args = parser.parse_args()
    serial = pick_serial(args.device)
    print("Verified preview APK", verify_installed_apk(serial, args.apk, PACKAGE))
    drag(serial)
    adb(serial, "shell", "dumpsys", "gfxinfo", PACKAGE, "reset")
    drag(serial)
    drag(serial)
    foreground(serial)
    frames(serial, PACKAGE)


if __name__ == "__main__":
    main()
