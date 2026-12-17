#!/usr/bin/env python3
# /// script
# requires-python = ">=3.11"
# ///
"""Puts the website's adhan scenes and their paintings into Motion Lab's ignored build folder.

    uv run Code/Development/Design/MotionLab/art/web_scenes.py

The shaders and geometry are exported by Web_Scenes/export.ts from Tatmain_Web's own modules. The paintings are the
hosted WebPs the app downloads, copied from Quran_Resources and checked against the website's list of them.
Both sibling repositories are only read.
"""
import hashlib
import json
import re
import shutil
import subprocess
from pathlib import Path

from to_agsl import to_agsl

LAB = Path(__file__).resolve().parents[1]
REPO = LAB.parents[3]
REPO_PATHS = REPO / "Project_Manag/Docs/Setup/internal_Repo_Paths.md"
OUT = LAB / "build/art/web_scenes"

# Portrait first: the phone is held upright. Wide follows for rotation.
SCENES = ["makkah", "madinah", "java", "sahel", "andalusia", "dusk", "fjord", "aqsa", "aqsa-blue"]
PAINTINGS = [name for scene in SCENES for name in (f"{scene}-portrait", scene)]


def sibling(shortcut: str) -> Path:
    # Sibling repositories are named by shortcut and resolved in one table, never by a path written here.
    match = re.search(rf"^\| `{shortcut}` \| `([^`]+)` \|", REPO_PATHS.read_text(), re.M)
    if not match:
        raise SystemExit(f"web_scenes: {REPO_PATHS} has no row for `{shortcut}`.")
    return Path(match[1])


def copy_paintings(web: Path, resources: Path) -> None:
    listed = json.loads((web / "src/Data/Adhan/backgrounds.json").read_text())["pictures"]
    hosted = resources / "Images/Adhan/Hosted/adhan/backgrounds"
    for name in PAINTINGS:
        entry = listed.get(name)
        if entry is None:
            raise SystemExit(f"web_scenes: the website's backgrounds.json has no painting `{name}`.")
        source = hosted / entry["file"]
        if not source.is_file():
            raise SystemExit(f"web_scenes: {source} is missing; publish the adhan backgrounds in Quran_Resources first.")
        digest = hashlib.sha256(source.read_bytes()).hexdigest()
        if digest != entry["sha256"]:
            raise SystemExit(f"web_scenes: {source} has sha256 {digest}, the website lists {entry['sha256']}.")
        shutil.copyfile(source, OUT / f"{name}.webp")


def bundle_webview(web: Path) -> None:
    # Option C runs the website's own renderer.ts with Three.js. The entry only lifts its Night class onto the page.
    view = OUT / "webview"
    view.mkdir(exist_ok=True)
    entry = LAB / "build/webview_entry.ts"
    renderer = web / "src/Scripts/Browser_Client/Adhan/Landscapes/renderer.ts"
    entry.write_text(f'import {{ Night }} from "{renderer}";\n(globalThis as any).Night = Night;\n')
    subprocess.run(["bun", "build", str(entry), "--outfile", str(view / "night.js"), "--format", "iife", "--minify"], check=True)
    shutil.copyfile(LAB / "art/webview/index.html", view / "index.html")


def main() -> None:
    web = sibling("Tatmain_Web")
    resources = sibling("Quran_Resources")
    OUT.mkdir(parents=True, exist_ok=True)
    subprocess.run(["bun", str(LAB.parent / "Web_Scenes/export.ts"), str(web), str(OUT), "lab"], check=True)
    copy_paintings(web, resources)
    bundle_webview(web)
    to_agsl(OUT / "makkah.json", OUT / "makkah.agsl")
    print(f"web_scenes: paintings, WebView bundle and AGSL written to {OUT}")


if __name__ == "__main__":
    main()
