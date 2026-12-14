"""Measure an already open Home, landscape or reader window. Never installs or changes settings.

Use --scroll only with the reader open on the test device. Four upward drags move the reading position.
"""
import argparse
import re
import time

from phone_frames import compiled, frames, memory
from adb_tools import adb, ensure_awake, pick_serial


def require_window(serial, package, pid):
    ensure_awake(serial)
    focused = adb(serial, "shell", "dumpsys window | grep mCurrentFocus")
    if f" {package}/" not in focused or adb(serial, "shell", "pidof", package).strip() != pid:
        raise SystemExit(f"Interrupted measurement. Expected {package} in front with process {pid} on {serial}.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device")
    parser.add_argument("--package", required=True, help="application ID of the installed test build")
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--seconds", type=int, choices=range(1, 121), metavar="N", help="observe for 1 to 120 seconds")
    mode.add_argument("--scroll", action="store_true", help="repeat the four portrait reader drags at 1080 × 2340")
    args = parser.parse_args()
    serial = pick_serial(args.device)
    package = args.package
    if not re.fullmatch(r"[a-zA-Z][\w]*(?:\.[\w]+)+", package):
        parser.error(f"Invalid application ID {package!r}")
    pid = adb(serial, "shell", "pidof", package).strip()
    if not pid:
        raise SystemExit(f"{package} is not running on {serial}.")
    require_window(serial, package, pid)
    if args.scroll:
        displays = adb(serial, "shell", "dumpsys", "window", "displays")
        main = next((block for block in displays.split("Display: mDisplayId=") if block.startswith("0 ")), "")
        if "cur=1080x2340 " not in main or "mDisplayRotation=ROTATION_0 " not in main:
            raise SystemExit("Reader drags require a verified portrait 1080 × 2340 primary display.")
    print(f"{serial}  {package}  Battery Saver {adb(serial, 'shell', 'settings', 'get', 'global', 'low_power').strip()}")
    adb(serial, "shell", "dumpsys", "gfxinfo", package, "reset")
    if args.scroll:
        for _ in range(4):
            require_window(serial, package, pid)
            adb(serial, "shell", "input", "swipe", "565", "1760", "565", "920", "512")
        time.sleep(1)
    else:
        time.sleep(args.seconds)
    require_window(serial, package, pid)
    frames(serial, package)
    memory(serial, package)
    compiled(serial, package)


if __name__ == "__main__":
    main()
