#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = ["pillow>=10"]
# ///
"""Sample cold and warm starts or a Back transition on a disposable Android emulator."""
import argparse
import csv
from io import BytesIO
from pathlib import Path
import re
import subprocess
import sys
import time

from PIL import Image, ImageStat

ROOT = Path(__file__).resolve().parents[4]
sys.path.insert(0, str(ROOT / ".agents/skills/app-skills/Code/Device"))
from emulator import identity
from Install.update import select
from machine import ADB, app


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--session", required=True, help="handle from emulator.py start --read-only")
    parser.add_argument("action", choices=("cold", "warm", "back"))
    parser.add_argument("out", type=Path, help="new directory under Scratch/Screenshots")
    args = parser.parse_args()
    match = re.fullmatch(r"emulator-(\d+):(\d+):\d+", args.session)
    if not match:
        parser.error("Expected emulator-PORT:PID:START from the read-only emulator")
    port, pid = match.groups()
    device = select(f"emulator-{port}")
    if identity(pid, port) != args.session or b"-read-only" not in Path(f"/proc/{pid}/cmdline").read_bytes().split(b"\0"):
        parser.error("A live read-only emulator matching this session is required")
    if not args.out.resolve().is_relative_to((ROOT / "Scratch/Screenshots").resolve()):
        parser.error("Store the frames in a new directory under Scratch/Screenshots")
    package = app("android", "package")

    def require_focus():
        windows = re.findall(r"mCurrentFocus=Window\{([^}]+)}", device.shell("dumpsys", "window", "displays"))
        if len(windows) != 1 or f" {package}/" not in windows[0]:
            raise RuntimeError(f"Expected {package} in focus on {device.serial}, got {windows}")

    require_focus()
    args.out.mkdir(parents=True, exist_ok=False)
    if args.action == "back":
        action = ["input", "keyevent", "KEYCODE_BACK"]
    else:
        if args.action == "cold":
            device.shell("am", "force-stop", package)
        else:
            device.shell("input", "keyevent", "KEYCODE_HOME")
        time.sleep(1)
        action = ["am", "start", "-W", "-n", f"{package}/{app('android', 'activity')}",
                  "--es", app("android", "start_route_extra"), "settings:theme"]

    # Capture during launch, including the OS window before the first Compose frame.
    adb = [ADB, "-t", device.transport]
    levels = []
    with (args.out / "samples.csv").open("x", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(["frame", "elapsed_s", "mean_luma"])
        start = time.monotonic()
        with subprocess.Popen([*adb, "shell", *action]) as process:
            try:
                while (elapsed := time.monotonic() - start) < 13:
                    png = subprocess.check_output([*adb, "exec-out", "screencap", "-p"], timeout=15)
                    frame = Image.open(BytesIO(png)).convert("RGB")
                    frame.thumbnail((180, 400))
                    name = f"{len(levels):03d}.png"
                    frame.save(args.out / name)
                    # Exclude system bars. Inspect the images too, as samples can miss short flashes.
                    inset = frame.height // 10
                    center = frame.crop((0, inset, frame.width, frame.height - inset))
                    levels.append(round(ImageStat.Stat(center.convert("L")).mean[0], 1))
                    writer.writerow([name, round(elapsed, 2), levels[-1]])
                process.wait(timeout=15)
                if process.returncode:
                    raise subprocess.CalledProcessError(process.returncode, process.args)
            finally:
                if process.poll() is None:
                    process.kill()
    require_focus()
    print(f"{len(levels)} samples, brightest {max(levels)} / 255 in {levels.index(max(levels)):03d}.png")


if __name__ == "__main__":
    main()
