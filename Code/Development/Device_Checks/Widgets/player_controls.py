#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Tap a placed recitation widget on a silent Pixel emulator and record the actual Media3 state."""
import argparse
from pathlib import Path
import sys
import time

ROOT = Path(__file__).resolve().parents[4]
TOOLS = ROOT / ".agents/skills/app-skills/Code"
sys.path.extend([str(TOOLS), str(TOOLS / "Device")])
from adb_tools import adb  # noqa: E402
from audio_session import app_sessions  # noqa: E402
from device import cmd_press, layout, walk, label  # noqa: E402
from machine import app  # noqa: E402

LABELS = {"play": "Play", "pause": "Pause", "next": "Next ayah", "previous": "Previous ayah", "cancel": "Cancel loading"}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", required=True)
    parser.add_argument("actions", nargs="+", choices=[*LABELS, "observe"])
    parser.add_argument("--wait", type=float, default=1.5)
    args = parser.parse_args()
    serial = args.device
    if not serial.startswith("emulator-"):
        parser.error("Use a silent Pixel emulator. This check can start playback.")
    for action in args.actions:
        if action != "observe":
            widgets = [node for node in walk(layout(serial), visible=True) if label(node) == "Recitation"]
            if len(widgets) != 1:
                raise RuntimeError(f"Expected one visible Recitation widget, found {len(widgets)}")
            target = argparse.Namespace(package="com.google.android.apps.nexuslauncher", system_window=None,
                                        text=LABELS[action], at=None, command="tap", prefix=False)
            cmd_press(serial, target)
            time.sleep(args.wait)
        sessions = app_sessions(adb(serial, "shell", "dumpsys", "media_session"), app("android", "package"))
        print(action, [(item["state"], item["position_ms"], item["metadata"]) for item in sessions], flush=True)


if __name__ == "__main__":
    main()
