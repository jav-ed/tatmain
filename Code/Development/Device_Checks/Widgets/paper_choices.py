#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Capture Paper variants in an open widget editor. Leave placement and saving to the reader."""
import argparse
from pathlib import Path
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[4]
DEVICE = ROOT / ".agents/skills/app-skills/Code/Device/device.py"
OUT = ROOT / "Scratch/Screenshots/Widget/Paper/Editor"


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", required=True, help="serial of the unlocked device")
    parser.add_argument("topic", choices=["prayer", "next", "date", "reading"])
    args = parser.parse_args()
    command = [sys.executable, str(DEVICE), "--device", args.device]
    labels = subprocess.check_output([*command, "texts"], text=True)
    for label in ("Layout", "Design", "Paper"):
        if f"'{label}'" not in labels:
            parser.error(f"Open Layout in the widget editor. Cannot see {label!r}.")
    OUT.mkdir(parents=True, exist_ok=True)
    if "'Bookplate'" not in labels:
        subprocess.run([*command, "tap", "Paper"], check=True)
        time.sleep(0.8)
    for choice in ("Bookplate", "Meridian", "Olive", "Plain"):
        subprocess.run([*command, "tap", choice], check=True)
        time.sleep(0.8)
        name = OUT / f"{args.topic}-{choice.lower()}.png"
        subprocess.run([*command, "shot", str(name)], check=True)


if __name__ == "__main__":
    main()
