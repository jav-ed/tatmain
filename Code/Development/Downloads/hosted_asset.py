#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Inspect the real common fetcher against a running verified local asset publication, using bounded Gradle.

Start serve.py of Quran_Resources (Code/Publication/) first. Synthetic by default; --resource selects a reviewed, already-held font copy, never a new remote acquisition.
No emulator/window is opened.
Workflow and scope: Project_Manag/Docs/Setup/asset_Hosting.md.
"""
import argparse
import json
import sys
import uuid
from pathlib import Path

# The generic Gradle runner stays in the app-skills skill; this check is the app's own.
SKILL_CODE = Path(__file__).resolve().parents[3] / ".agents/skills/app-skills/Code"
sys.path.append(str(SKILL_CODE))
from Build.bounded_gradle import run_gradle  # noqa: E402
from machine import REPO, app  # noqa: E402
# The publication writer and its local server are Quran_Resources's; app_skills.toml says where (hosting.publication_code).
sys.path.insert(0, str((REPO / app("hosting", "publication_code")).resolve()))
from serve import verified_root  # noqa: E402


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--experiment", type=Path, required=True, help="directory made by fixture.py or publish.py of Quran_Resources (Code/Publication/)")
    parser.add_argument("--resource", help="explicit selected font source path, for example Fonts/Latin/Literata/Literata.ttf")
    parser.add_argument("--port", type=int, default=18469, help="local server's explicit loopback port")
    parser.add_argument("--output-dir", type=Path, help="new output directory; default is a unique folder in Scratch/Audit/Asset_Host")
    args = parser.parse_args()
    if not 1024 <= args.port <= 65535:
        parser.error("Use the server's unprivileged loopback port, between 1024 and 65535")
    verified_root(args.experiment)
    if args.resource:
        publication = json.loads((args.experiment / "publication.json").read_text(encoding="utf-8"))
        matches = [entry for entry in publication["files"] if entry["source"] == args.resource and entry["role"] == "font"]
        if len(matches) != 1:
            parser.error(f"No unique explicitly reviewed font matches {args.resource!r}")
        record = matches[0]
    else:
        if not (args.experiment / "fixture.json").exists():
            parser.error("A real font publication requires an explicit --resource; there is no automatic font choice")
        record = json.loads((args.experiment / "fixture.json").read_text(encoding="utf-8"))
    target = (args.output_dir or REPO / "Scratch/Audit/Asset_Host" / f"Transfer_{uuid.uuid4().hex[:12]}").resolve()
    if target.exists():
        parser.error(f"Output must be new, refusing to overwrite {target}")
    address = f"http://127.0.0.1:{args.port}/{record['file']}"
    sys.exit(run_gradle([":desktopApp:assetTransferProbe"], extra=[f"-Pquran.probe.url={address}", f"-Pquran.probe.bytes={record['bytes']}",
                   f"-Pquran.probe.sha256={record['sha256']}", f"-Pquran.probe.output={target}"]))


if __name__ == "__main__":
    main()
