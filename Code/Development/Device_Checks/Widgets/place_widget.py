#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Place one of the app's widgets on an emulator's home screen with no long press, picker or drag, and tell its id and size.

The debug page WidgetPinActivity asks the launcher to place the widget; this script taps the launcher's "Add" in the dialog that follows. Emulators only: a phone's
home screen is its owner's. Install the debug APK first (widget_board.py --install, or Install/ of the app-skills skill). Example:
  uv run Code/Development/Device_Checks/Widgets/place_widget.py Date Reading
"""
import argparse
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

ACTIVITY = "com.example.quran.widget.WidgetPinActivity"
KINDS = ["Prayer", "Reading", "Date", "Player"]
# The launcher's dialog takes a moment to appear after the request (Pixel launcher on the emulator, 2026-12-19).
DIALOG_WAIT_SECONDS = 10
# The button of the launcher's dialog: "Add to home screen" on Pixel, "Add" on others.
ADD_TEXTS = {"Add to home screen", "Add", "ADD", "Add automatically"}


def adb(serial: str, *args: str) -> str:
    run = subprocess.run(["adb", "-s", serial, *args], capture_output=True, text=True, check=False)
    if run.returncode != 0:
        raise SystemExit(f"adb {' '.join(args)} failed on {serial}: {run.stderr.strip()}")
    return run.stdout


def add_button(serial: str) -> tuple[int, int] | None:
    # Not `uiautomator dump`: a rooted Android 14 image kills it (exit 137, 2026-12-22), and it waits for a ticking countdown to stand still.
    for window in layout(serial):
        for node in walk(window):
            if label(node) in ADD_TEXTS and node.get("center"):
                x, y = re.findall(r"\d+", str(node["center"]))
                return int(x), int(y)
    return None


def placed_ids(serial: str, package: str, kind: str) -> list[str]:
    # dumpsys lists every placed widget with its provider and id; the receiver's class name carries the kind.
    dump = adb(serial, "shell", "dumpsys", "appwidget")
    # The "Widgets:" block reads "[0] id=2", then host= and provider=ProviderId{..., cmp:ComponentInfo{<package>/<receiver>}} (Android 16, 2026-12-19).
    return re.findall(rf"\] id=(\d+)\s*\n\s*host=[^\n]*\n\s*provider=ProviderId\{{[^\n]*{re.escape(package)}/[^\n]*\.{kind}WidgetReceiver\}}", dump)


def place(serial: str, package: str, kind: str):
    before = set(placed_ids(serial, package, kind))
    adb(serial, "shell", "am", "start", "-W", "-n", f"{package}/{ACTIVITY}", "--es", "kind", kind)
    deadline = time.monotonic() + DIALOG_WAIT_SECONDS
    while (point := add_button(serial)) is None:
        if time.monotonic() > deadline:
            raise SystemExit(f"The launcher showed no Add button for the {kind} widget within {DIALOG_WAIT_SECONDS} s. Look at the screen: "
                             "uv run .agents/skills/app-skills/Code/Device/device.py shot Scratch/Screenshots/Widget/place.png")
        time.sleep(1)
    adb(serial, "shell", "input", "tap", str(point[0]), str(point[1]))
    time.sleep(2)
    new = set(placed_ids(serial, package, kind)) - before
    if not new:
        raise SystemExit(f"The {kind} widget was not placed: dumpsys appwidget shows no new id. The home screen may have had no room on this page.")
    print(f"{kind}: placed, id {', '.join(sorted(new))}")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("kind", nargs="+", choices=KINDS)
    parser.add_argument("--serial", help="adb serial of the emulator, required if more than one device is connected")
    args = parser.parse_args()
    serial = pick_serial(args.serial)
    if not serial.startswith("emulator-"):
        raise SystemExit(f"{serial} is not an emulator. A phone's home screen is its owner's: place a widget there by hand.")
    package = app("android", "package")
    for kind in args.kind:
        place(serial, package, kind)


if __name__ == "__main__":
    main()
