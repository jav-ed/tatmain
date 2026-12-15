#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Run the maintained passage-image walkthroughs sequentially, retaining actual process outcomes and captures."""

import argparse
import json
from pathlib import Path
import subprocess
import sys
import time

FLOWS = Path(__file__).resolve().parent
REPO = FLOWS.parents[4]
OFFSCREEN = REPO / ".agents/skills/app-skills/Code/Preview/offscreen.py"

CASES = {
    "parity": (["size: 375x667"], ["before.txt"]),
    "range": (["size: 375x667"], ["range.txt", "share_Range.txt"]),
    "backward": (["size: 375x667"], ["backward.txt", "share_Range.txt"]),
    "choices": (["size: 375x667"], ["choices.txt"]),
    "count": (["size: 375x667"], ["count_Limit.txt"]),
    "height": (["size: 375x667"], ["height_Limit.txt"]),
    "large": (["size: 375x667", "fontScale: 2", "theme: Dark", "direction: rtl", "reduceMotion: on"], ["choices.txt"]),
    "wide": (["size: 900x667", "fontScale: 2", "theme: Light", "reduceMotion: on"], ["range.txt", "share_Range.txt"]),
}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--case", choices=CASES, action="append", required=True, help="repeat to run selected cases, in order")
    parser.add_argument("--output-dir", type=Path, required=True)
    parser.add_argument("--log-dir", type=Path, required=True)
    args = parser.parse_args()
    args.log_dir.mkdir(parents=True, exist_ok=True)
    outcomes = []
    for name in args.case:
        setup, flows = CASES[name]
        log = (args.log_dir / f"{name}.log").resolve()
        output = (args.output_dir / name).resolve()
        scripts = [arg for flow in flows for arg in ("--script", str(FLOWS / flow))]
        command = [sys.executable, str(OFFSCREEN), *setup, *scripts, "--output-dir", str(output)]
        print(f"Starting {name}; log: {log}", flush=True)
        started = time.monotonic()
        with log.open("w") as stream:
            result = subprocess.run(command, cwd=REPO, stdin=subprocess.DEVNULL, stdout=stream, stderr=subprocess.STDOUT)
        outcome = {"case": name, "exit": result.returncode, "seconds": round(time.monotonic() - started, 1), "log": str(log), "captures": str(output)}
        outcomes.append(outcome)
        (args.log_dir / "outcomes.json").write_text(json.dumps(outcomes, indent=2) + "\n")
        print(json.dumps(outcome), flush=True)
        if result.returncode != 0:
            sys.exit(f"{name} did not complete successfully; inspect {log}. Captures alone are not a passing process outcome.")


if __name__ == "__main__":
    main()
