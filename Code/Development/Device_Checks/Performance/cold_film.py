#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Film a cold start of Tatmain on a physical phone: the splash, the loading screen and the first page, as a sheet of stamped frames.

    uv run Code/Development/Device_Checks/Performance/cold_film.py --device SERIAL Scratch/Screenshots/Cold

The app is stopped, the screen recorder starts, the activity is started with `am start -W` (its TotalTime is the time to the first frame),
and the recording is cut into frames with their second written on them (ffmpeg, ImageMagick). The recording starts about 0.8 s before
the tap. The phone must be awake and unlocked (AGENTS.md rule 10); launch_frames.py is the same check on an emulator.
"""
import argparse
import re
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
sys.path.insert(0, str(ROOT / ".agents/skills/app-skills/Code"))
from machine import ADB, app


def run(*args: str) -> str:
    return subprocess.run(args, check=True, capture_output=True, text=True).stdout


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--device", required=True, help="adb serial of the phone")
    parser.add_argument("--seconds", type=int, default=6, help="length of the recording (default 6)")
    parser.add_argument("--fps", type=int, default=8, help="frames per second on the sheet (default 8)")
    parser.add_argument("out", type=Path, help="a folder under Scratch/Screenshots")
    args = parser.parse_args()
    adb = [str(ADB), "-s", args.device]
    package = app("android", "package")
    activity = f"{package}/{app('android', 'activity')}"
    args.out.mkdir(parents=True, exist_ok=True)
    for old in args.out.glob("f_*.png"):
        old.unlink()

    run(*adb, "shell", "am", "force-stop", package)
    # Only a crash of this start counts.
    run(*adb, "logcat", "-b", "crash", "-c")
    time.sleep(1)
    recorder = subprocess.Popen([*adb, "shell", "screenrecord", "--time-limit", str(args.seconds), "--bit-rate", "8000000", "/sdcard/cold_film.mp4"])
    time.sleep(0.8)
    started = run(*adb, "shell", "am", "start", "-W", "-n", activity)
    total = re.search(r"TotalTime: (\d+)", started)
    if not total:
        raise SystemExit(f"cold_film: am start gave no TotalTime, the app did not start:\n{started}")
    recorder.wait()
    film = args.out / "cold.mp4"
    run(*adb, "pull", "/sdcard/cold_film.mp4", str(film))
    stamp = f"fps={args.fps},scale=180:-1,drawtext=text='%{{pts\\:flt}}':x=5:y=5:fontsize=18:fontcolor=red"
    run("ffmpeg", "-v", "error", "-i", str(film), "-vf", stamp, str(args.out / "f_%03d.png"))
    frames = sorted(args.out.glob("f_*.png"))
    run("magick", "montage", *map(str, frames), "-tile", "10x", "-geometry", "+2+2", str(args.out / "sheet.png"))
    crash = run(*adb, "logcat", "-d", "-b", "crash", "-t", "50")
    print(f"first frame after {total[1]} ms; {len(frames)} frames in {args.out / 'sheet.png'}")
    if package in crash and "FATAL" in crash:
        raise SystemExit(f"cold_film: the crash log names {package}:\n{crash}")


if __name__ == "__main__":
    main()
