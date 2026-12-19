#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Send the keys a headset sends, one step after the other, and print after each step which session the system gives the buttons to, every
media session of the app with its state, and every audio player of the app with its state.

The keys go through the system's own route for media buttons (`cmd media_session dispatch`), the way a wired or Bluetooth headset's do, so the app
sees what it would see from real headphones. A double press is two presses within one shell call. Start the sound in the app first (a recitation,
an adhan preview); the check never starts playback itself. What the app's screens show is not read here: capture them beside it.
"""
import argparse
import re
import sys
import time
from pathlib import Path

# The generic phone tools stay in the app-skills skill; this check is the app's own.
SKILL_CODE = Path(__file__).resolve().parents[4] / ".agents/skills/app-skills/Code"
sys.path.extend([str(SKILL_CODE), str(SKILL_CODE / "Device")])
from adb_tools import adb  # noqa: E402
from machine import app  # noqa: E402

# What each step sends. "double" is two presses of the headset's one button, which Media3 reads as "next".
STEPS = {
    "play-pause": ["play-pause"],
    "headsethook": ["headsethook"],
    "double": ["headsethook", "headsethook"],
    "next": ["next"],
    "previous": ["previous"],
    "stop": ["stop"],
}
SESSION = re.compile(r"^    (\S.*?) (\S+)/(\S+)/\d+ \(userId=\d+\)$", re.M)
STATE = re.compile(r"state=PlaybackState \{state=(\w+)\(\d+\), position=(-?\d+)")
PLAYER = re.compile(r"piid:(\d+) .*?type:(\S+) u/pid:(\d+)/\d+ state:(\w+)")


def snapshot(serial, package):
    """One line for the button owner, one per session of the app and one per audio player of the app's uid."""
    sessions = adb(serial, "shell", "dumpsys", "media_session")
    owner = re.search(r"Media button session is (\S+)", sessions)
    lines = [f"  buttons go to: {owner.group(1) if owner else 'nobody'}"]
    uid = None
    for match in SESSION.finditer(sessions):
        if match.group(2) != package:
            continue
        block = sessions[match.end():match.end() + 3000]
        state = STATE.search(block)
        uid = uid or re.search(r"uid=(\d+)", block).group(1)
        lines.append(f"  session {match.group(3)[:24]:24} {state.group(1) if state else '?':8} {int(state.group(2)) / 1000 if state else 0:7.1f}s")
    if uid is None:
        raise SystemExit(f"No media session of {package} on {serial}: start the sound in the app first")
    players = [m for m in PLAYER.finditer(adb(serial, "shell", "dumpsys", "audio")) if m.group(3) == uid]
    lines += [f"  player  {m.group(2).rsplit('.', 1)[-1]:24} {m.group(4)}" for m in players] or ["  player  (none)"]
    return "\n".join(lines)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", required=True, help="serial of the phone")
    parser.add_argument("--wait", type=float, default=2.0, help="seconds to let the app answer each step")
    parser.add_argument("steps", nargs="*", choices=STEPS, help="the presses in order; none prints the state only")
    args = parser.parse_args()
    package = app("android", "package")
    print(f"(before)\n{snapshot(args.device, package)}")
    for step in args.steps:
        adb(args.device, "shell", "; ".join(f"cmd media_session dispatch {key}" for key in STEPS[step]))
        time.sleep(args.wait)
        print(f"{step}\n{snapshot(args.device, package)}")


if __name__ == "__main__":
    main()
