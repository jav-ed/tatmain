"""Measure an already open Home, landscape or reader window. Never installs or changes settings.

Use --home-swipe only on Home. It leaves the chosen page open.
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
    mode.add_argument("--home-swipe", choices=["left", "right"], help="measure one full page opening from Home")
    parser.add_argument("--detail", action="store_true", help="include process CPU and recent frame stages on supported Android devices")
    args = parser.parse_args()
    serial = pick_serial(args.device)
    package = args.package
    if not re.fullmatch(r"[a-zA-Z][\w]*(?:\.[\w]+)+", package):
        parser.error(f"Invalid application ID {package!r}")
    pid = adb(serial, "shell", "pidof", package).strip()
    if not pid:
        raise SystemExit(f"{package} is not running on {serial}.")
    require_window(serial, package, pid)
    if args.scroll or args.home_swipe:
        displays = adb(serial, "shell", "dumpsys", "window", "displays")
        main = next((block for block in displays.split("Display: mDisplayId=") if block.startswith("0 ")), "")
        size = re.search(r"\bcur=(\d+)x(\d+) ", main)
        if not size or "mDisplayRotation=ROTATION_0 " not in main:
            raise SystemExit("Cannot verify primary display dimensions and natural rotation.")
        width, height = map(int, size.groups())
        if width >= height or (args.scroll and (width, height) != (1080, 2340)):
            raise SystemExit("Use portrait orientation. The reader scroll benchmark needs 1080 × 2340.")
    print(f"{serial}  {package}  Battery Saver {adb(serial, 'shell', 'settings', 'get', 'global', 'low_power').strip()}")
    adb(serial, "shell", "dumpsys", "gfxinfo", package, "reset")
    if args.detail:
        from frame_cost import cpu_sample, report
        before = cpu_sample(serial, pid)
    if args.scroll:
        for _ in range(4):
            require_window(serial, package, pid)
            adb(serial, "shell", "input", "swipe", "565", "1760", "565", "920", "512")
        time.sleep(1)
    elif args.home_swipe:
        # Keep the original Samsung path proportional on other portrait displays.
        start, end = (str(round(x * width / 1080)) for x in (895, 155))
        if args.home_swipe == "right":
            start, end = end, start
        y = str(round(1350 * height / 2340))
        require_window(serial, package, pid)
        adb(serial, "shell", "input", "swipe", start, y, end, y, "390")
        time.sleep(1.4)
    else:
        time.sleep(args.seconds)
    require_window(serial, package, pid)
    if args.detail:
        report(serial, package, before, cpu_sample(serial, pid))
    frames(serial, package)
    memory(serial, package)
    compiled(serial, package)


if __name__ == "__main__":
    main()
