#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = []
# ///
"""Choose a voice, open a surah in the reader, listen to it streamed and take a few screenshots while it plays: the look at follow-along
(the marked ayah, the lit word) after a change to a voice's times. The app must already be installed (build_and_run.py or adb install).

    uv run Code/Development/Device_Checks/Reciters/follow_along.py mp3quran.53 1                     # Abdulbasit, Al-Fatiha
    uv run Code/Development/Device_Checks/Reciters/follow_along.py mp3quran.102 1 --shots 3 --name words

The screenshots go to Scratch/Screenshots/<name>_<n>.png (never committed). It reads the screen before each tap and stops with what it saw
when a step does not come; a phone that is shared shows another session's page, so look at it first (Project_Manag/Docs/Setup/App_Skills/linker_App_Skills.md).
Steps and what they prove: Project_Manag/Docs/Setup/App_Skills/Device_Checks/linker_Device_Checks.md.
"""
import argparse
import subprocess
import sys
import time
from pathlib import Path

REPO = Path(__file__).resolve().parents[4]
SKILL_CODE = REPO / ".agents/skills/app-skills/Code"
sys.path.append(str(SKILL_CODE))
from machine import app  # noqa: E402

DEVICE = SKILL_CODE / "Device/device.py"
PACKAGE = app("android", "package")
ACTIVITY = app("android", "activity")


def device(serial, *args):
    return subprocess.run(["uv", "run", "-q", str(DEVICE), "--device", serial, *args], capture_output=True, text=True, check=True).stdout


def start(serial, route):
    subprocess.run(["adb", "-s", serial, "shell", "am", "force-stop", PACKAGE], check=True)
    subprocess.run(["adb", "-s", serial, "shell", "am", "start", "-W", "-n", f"{PACKAGE}/{ACTIVITY}", "--es", "start_route", route],
                   check=True, capture_output=True)


def wait_for(serial, words, seconds):
    """Waits until one of [words] is on the screen; a 'System UI isn't responding' dialog of a slow emulator is answered with Wait."""
    end = time.time() + seconds
    texts = "(only a dialog that does not answer)"
    while time.time() < end:
        # The dialog is a window of the system, so the app's texts do not show it: the focused window does.
        focus = subprocess.run(["adb", "-s", serial, "shell", "dumpsys", "window"], capture_output=True, text=True).stdout
        if "Application Not Responding" in focus.split("mCurrentFocus", 1)[-1].split("\n", 1)[0]:
            # The dialog may close by itself between the look and the tap, so a tap that finds no Wait is not an error.
            subprocess.run(["uv", "run", "-q", str(DEVICE), "--device", serial, "tap", "Wait"], capture_output=True)
            time.sleep(2)
            continue
        texts = device(serial, "texts")
        for word in words:
            if word.lower() in texts.lower():
                return word
        time.sleep(2)
    sys.exit(f"None of {words} came within {seconds} s. The screen shows:\n{texts[:1500]}")


def playing(serial):
    return "state:started" in subprocess.run(["adb", "-s", serial, "shell", "dumpsys", "audio"], capture_output=True, text=True).stdout


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("recitation", help="the voice's id, as in the catalogue (mp3quran.53)")
    parser.add_argument("surah", type=int)
    parser.add_argument("--device", default="emulator-5554")
    parser.add_argument("--shots", type=int, default=3)
    parser.add_argument("--name", help="file name of the shots (default: the recitation and the surah)")
    args = parser.parse_args()
    name = args.name or f"{args.recitation.replace('.', '_')}_{args.surah}"

    start(args.device, f"reciter:{args.recitation}")
    # The catalogue takes about 20 s to prepare on a software-rendered emulator.
    if wait_for(args.device, ["Use this reciter", "This is your reciter"], 240) == "Use this reciter":
        device(args.device, "tap", "Use this reciter")
        time.sleep(2)
    start(args.device, f"reader:{args.surah}:1")
    wait_for(args.device, ["Listen to this surah"], 240)
    device(args.device, "tap", "Listen to this surah")
    end = time.time() + 40
    while not playing(args.device):
        if time.time() > end:
            sys.exit("The recitation did not start within 40 s (dumpsys audio shows no started player). Is the emulator online?")
        time.sleep(1.5)
    time.sleep(2)
    shots = REPO / "Scratch/Screenshots"
    for n in range(1, args.shots + 1):
        device(args.device, "shot", str(shots / f"{name}_{n}.png"))
        time.sleep(1.5)
    print(f"Playing; {args.shots} shots in Scratch/Screenshots/{name}_1..{args.shots}.png")


if __name__ == "__main__":
    main()
