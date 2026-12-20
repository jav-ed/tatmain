#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Exercise a cancellation on the silent settings preview. Never start or seek recitation."""
import argparse
from pathlib import Path
import re
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[4]
TOOLS = ROOT / ".agents/skills/app-skills/Code"
sys.path.extend([str(TOOLS), str(TOOLS / "Device")])
from adb_tools import adb, ensure_awake, pick_serial  # noqa: E402
from device import center, label, require_same_window, snapshot, walk  # noqa: E402
from machine import ADB  # noqa: E402

OUT = ROOT / "Scratch/Screenshots/Player/Quick_Ayah"


def preview(serial, args):
    window, _, tree = snapshot(serial, args)
    nodes = {label(n): n for n in walk(tree, visible=True) if label(n)}
    if "Quick ayah selector" not in nodes or "Try it here" not in nodes:
        raise RuntimeError("Open Settings → Sound and touch → Quick ayah selector with the preview visible.")
    matches = [key for key in nodes if re.fullmatch(r"Ayah [0-9]+ of 83", key)]
    if len(matches) != 1:
        raise RuntimeError(f"Expected a single sample bar, got {matches}")
    ayah = matches[0]
    # The selected design determines the target, independent of the chosen background.
    selected = [
        label(child) for node in walk(tree, visible=True) if "SELECTED" in node.get("state", [])
        for child in node.get("children", []) if label(child) in {"Horizon", "Bookmark", "Dusk"}
    ]
    if len(selected) != 1:
        raise RuntimeError(f"Expected one selected quick ayah preset, found {selected}")
    style = selected[0]
    return window, style, ayah, center(nodes[ayah])[1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device")
    args = parser.parse_args()
    serial = pick_serial(args.device)
    ensure_awake(serial)
    window, style, before, y = preview(serial, args)
    width, height = map(int, re.findall(r"(\d+)x(\d+)", adb(serial, "shell", "wm", "size"))[-1])
    density = int(re.findall(r"density: (\d+)", adb(serial, "shell", "wm", "density"))[-1]) / 160
    if width >= height or not 320 <= width / density <= 600 or y < 250 * density:
        raise RuntimeError("Show the complete sample on a portrait phone between 320 and 600 dp wide.")
    OUT.mkdir(parents=True, exist_ok=True)

    def capture(stage):
        time.sleep(.35)
        require_same_window(serial, window)
        data = subprocess.check_output([ADB, "-s", serial, "exec-out", "screencap", "-p"])
        (OUT / f"{style}-phone-{stage}.png").write_bytes(data)

    def touch(action, x, at):
        require_same_window(serial, window)
        adb(serial, "shell", "input", "motionevent", action, str(round(x)), str(round(at)))

    start = width * .35
    middle = start + (width - 72 * density) * 16 / 82
    target = {
        "Horizon": (middle, y - 233 * density),
        "Bookmark": (width - 84 * density, y - 180 * density),
        "Dusk": (99 * density, y - 202 * density),
    }[style]
    touch("DOWN", start, y)
    try:
        touch("MOVE", start + 16 * density, y)
        touch("MOVE", middle, y)
        capture("preview")
        touch("MOVE", middle, y - 70 * density)
        capture("fine")
        touch("MOVE", *target)
        capture("cancel")
        touch("UP", *target)
    except BaseException:
        adb(serial, "shell", "input", "motionevent", "CANCEL", "0", "0")
        raise
    capture("after")
    _, current, after, _ = preview(serial, args)
    if current != style or before != after:
        raise RuntimeError(f"{style} preview changed after cancellation, {before} became {after} on {current}")
    print(f"{style} kept {before}. Review the four frames in {OUT}.")


if __name__ == "__main__":
    main()
