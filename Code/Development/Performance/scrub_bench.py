#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Times the ayah scrubber of the player sheet: what one move of a finger on the seek bar costs the main thread, and where the time goes.

It runs the real app without a window (the offscreen run of the app-skills skill, step `scrubbench:` of OffscreenBench.kt), opens the player sheet on Al-Baqarah and drags the bar to and fro:
  coarse   a finger on the bar, 4 dp a move (about three ayat a move): the lens and the page behind it change at every move
  fine     a finger 64 dp above the bar, 14 dp a move (one ayah a move): the finest steering
The numbers are those of this machine's JVM. They compare one version of the code with another, they are no promise for a phone. Run it before and after a change and keep both outputs.
The build lock is shared with the other sessions, so the run asks for it again until it has it (retry_until_lock.py).
"""
import argparse
import subprocess
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parents[3]
TOOLS = REPO / ".agents" / "skills" / "app-skills" / "Code"
SCENARIOS = {
    "coarse": "scrubbench: Go to an ayah | 8 | 0 | 4 | 60 | 6",
    "fine": "scrubbench: Go to an ayah | 8 | 64 | 14 | 20 | 6",
}
# The compile errors of these files are ours; the half-finished edits of other sessions are waited out.
MINE = "offscreen/|controls/seek/|player/sheet/"


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--scenario", choices=[*SCENARIOS, "both"], default="both")
    parser.add_argument("--theme", choices=["Light", "Night"], default="Light")
    parser.add_argument("--animate", choices=["on", "off"], default="off", help="off: the animations of the app are cut, so what is timed is the work of a move and not the wait of a fade (default)")
    parser.add_argument("--density", type=float, help="pixels to the dp of the run; the window is drawn on the CPU here, so a low density (1) leaves the work of composing and laying out in the numbers and takes most of the rasterising out")
    parser.add_argument("--log", type=Path, default=REPO / "Scratch" / "Perf" / "scrub_bench.log", help="the whole output of the run (default Scratch/Perf/scrub_bench.log)")
    args = parser.parse_args()
    chosen = list(SCENARIOS.values()) if args.scenario == "both" else [SCENARIOS[args.scenario]]
    lines = [
        "size: 360x780", *([f"density: {args.density}"] if args.density else []), "fontScale: 1.0", f"animate: {args.animate}", f"theme: {args.theme}", "now: 2026-10-21T13:10:00Z", "audio: on",
        "route: reader:2:1", "tap: Listen to this surah", "tap: Ayah 1 of 286 · Mishary Alafasy", *chosen,
    ]
    args.log.parent.mkdir(parents=True, exist_ok=True)
    command = [
        "uv", "run", str(TOOLS / "Build" / "retry_until_lock.py"), "--log", str(args.log), "--mine", MINE, "--",
        "uv", "run", str(TOOLS / "Preview" / "offscreen.py"), "--wait-lock", "600", *lines,
    ]
    code = subprocess.run(command, cwd=REPO).returncode
    if code != 0:
        print(f"The run failed (exit {code}); its output is in {args.log}")
        return code
    printing = False
    for line in args.log.read_text(errors="replace").splitlines():
        if line.startswith("scrubbench '"):
            printing = True
        elif printing and (line.startswith("Offscreen step ") or line.startswith("> Task") or line.startswith("BUILD")):
            printing = False
        if printing:
            print(line)
    return 0


if __name__ == "__main__":
    sys.exit(main())
