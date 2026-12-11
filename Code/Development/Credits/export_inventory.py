#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = []
# ///
"""Export the app's shared credit metadata without starting UI or a network connection.

The bounded Gradle workflow owns memory and locking. Thanks/credit_Inventory.md owns the schema and publication limits.
"""
import argparse
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(REPO / ".agents/skills/app-skills/Code"))
from Build.bounded_gradle import run_gradle  # noqa: E402


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path, help="destination .json file; generated metadata, not a publication")
    args = parser.parse_args()
    output = args.output.expanduser().absolute()
    if output.suffix != ".json":
        parser.error("The output must have a .json extension")
    sys.exit(run_gradle([":desktopApp:exportCredits"], [f"-Pquran.credits.output={output}"]))


if __name__ == "__main__":
    main()
