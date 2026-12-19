#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Take pictures of every face of the widgets in the chosen themes and text sizes, through the debug page WidgetBoardActivity.

Meant for an emulator, so nobody's home screen is touched: install the debug APK first (--install does it from androidApp/build).
Pictures go to Scratch/Screenshots/Widget/board_<theme>_<scale>_<part>.png. Example:
  uv run Code/Development/Device_Checks/Widgets/widget_board.py --serial emulator-5554 --install --theme Ink InkNight --scale 1 1.3
"""
import argparse
from pathlib import Path
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[4]
sys.path.insert(0, str(ROOT / ".agents/skills/app-skills/Code/Device"))
from adb_tools import ensure_awake, pick_serial  # noqa: E402
from machine import app  # noqa: E402

ACTIVITY = "com.example.quran.widget.WidgetBoardActivity"
APK = ROOT / "androidApp/build/outputs/apk/debug/androidApp-debug.apk"
OUT = ROOT / "Scratch/Screenshots/Widget"
# The board logs this tag when every face is drawn; Glance composes them one after the other, and a fixed wait was too short on the second run (2026-12-19).
LOG_TAG = "WidgetBoard"
WAIT_SECONDS = 30
PARTS = ["times", "states", "reading", "date", "large", "olive", "bookplate", "meridian", "plain", "player", "bounds"]


def adb(serial: str, *args: str, binary: bool = False):
    run = subprocess.run(["adb", "-s", serial, *args], capture_output=True, check=False)
    if run.returncode != 0:
        raise SystemExit(f"adb {' '.join(args)} failed on {serial}: {run.stderr.decode(errors='replace').strip()}")
    return run.stdout if binary else run.stdout.decode(errors="replace")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--serial", help="adb device serial, required if more than one device is connected")
    parser.add_argument("--install", action="store_true", help=f"install {APK.relative_to(ROOT)} first")
    parser.add_argument("--theme", nargs="+", default=["Ink", "InkNight"], help="AppTheme names, for example Ink InkNight Light Dark Night Contrast")
    parser.add_argument("--scale", nargs="+", type=float, default=[1.0], help="text sizes to draw at, 1 is the phone's default")
    parser.add_argument("--part", nargs="+", choices=PARTS, default=PARTS, help="times and states: the prayer widget; reading: Continue reading; date: the date")
    args = parser.parse_args()
    serial = pick_serial(args.serial)
    package = app("android", "package")
    if args.install:
        if not serial.startswith("emulator-"):
            parser.error("Use build_and_run.py --no-launch for a verified phone update, then run the board without --install")
        if not APK.is_file():
            raise SystemExit(f"No debug APK at {APK}: build it with .agents/skills/app-skills/Code/Build/compile.py --apk")
        print(adb(serial, "install", "-r", str(APK)).strip().splitlines()[-1])
    OUT.mkdir(parents=True, exist_ok=True)
    for theme in args.theme:
        for scale in args.scale:
            for part in args.part:
                ensure_awake(serial)
                # Keep the phone's logs and playback session intact between boards.
                since = adb(serial, "shell", "date", "+%s.%3N").strip()
                adb(serial, "shell", "am", "start", "-W", "-n", f"{package}/{ACTIVITY}", "--es", "theme", theme, "--ef", "scale", str(scale), "--es", "part", part)
                wait_drawn(serial, f"{theme} {scale:g} {part}", since)
                focus = adb(serial, "shell", "dumpsys", "window")
                if not any("mCurrentFocus=" in line and ACTIVITY in line for line in focus.splitlines()):
                    raise SystemExit("Widget board lost focus. Capture stopped.")
                target = OUT / f"board_{theme}_{scale:g}_{part}.png"
                target.write_bytes(adb(serial, "exec-out", "screencap", "-p", binary=True))
                adb(serial, "shell", "input", "keyevent", "BACK")
                print(target.relative_to(ROOT))


def wait_drawn(serial: str, what: str, since: str):
    deadline = time.monotonic() + WAIT_SECONDS
    while time.monotonic() < deadline:
        log = adb(serial, "logcat", "-d", "-T", since, "-s", f"{LOG_TAG}:I", "AndroidRuntime:E")
        if "FATAL EXCEPTION" in log:
            raise SystemExit(f"The widget board crashed for {what}:\n{log}")
        if "drawn" in log:
            time.sleep(0.5)  # the last face is laid out on the next frame
            return
        time.sleep(0.5)
    raise SystemExit(f"The widget board did not log 'drawn' for {what} within {WAIT_SECONDS} s: look at adb logcat -s {LOG_TAG} AndroidRuntime")


if __name__ == "__main__":
    main()
