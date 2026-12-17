#!/usr/bin/env python3
# /// script
# requires-python = ">=3.11"
# ///
"""Brings the painted Home landscapes into the app: their shaders, and the pins of the files our server sends.

    uv run Code/Development/Design/Home_Landscapes/import_into_app.py

Which scenes the app has is decided in Quran_Resources (`Code/Landscapes/selection.json`, written by its landscapes.py, which also keeps
each scene's shader beside its masters): this script takes exactly those, whatever package brought them. It copies Masters/plane.vert and
each scene's fragment shader into the app's bundled files, checked against the SHA-256 the record holds; the shaders are code and ship in the
app, never from our server. It writes PaintedLandscape.kt, the enum that pins every painting and guide by fingerprint, size and SHA-256. A
scene that leaves the selection leaves the app here, and the compiler then shows every place that still names it.
The workflow around it (add, replace, remove): Project_Manag/Docs/Design/Home/painted_Landscapes.md.
"""
import hashlib
import json
import re
import shutil
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[3]
REPO_PATHS = REPO / "Project_Manag/Docs/Setup/internal_Repo_Paths.md"
SHADERS = REPO / "shared/src/commonMain/composeResources/files/home_landscapes"
PINS = REPO / "shared/src/commonMain/kotlin/com/example/quran/core/scene/painted/PaintedLandscape.kt"
ORIGIN = "https://assets.tatmain.javedab.com/landscapes"


def sibling(shortcut: str) -> Path:
    # Sibling repositories are named by shortcut and resolved in one table, never by a path written here.
    match = re.search(rf"^\| `{shortcut}` \| `([^`]+)` \|", REPO_PATHS.read_text(), re.M)
    if not match:
        raise SystemExit(f"import_into_app: {REPO_PATHS} has no row for `{shortcut}`.")
    return Path(match[1])


def kotlin_pin(scene: str, made: dict) -> str:
    return f'PackFile("$ORIGIN/{scene}/{made["file"]}", "$FOLDER/{scene}/{made["file"]}", "{made["sha256"]}", {made["bytes"]}L)'


def entry_line(scene: str, entry: dict) -> str:
    hosted = entry["hosted"]
    if set(hosted) != set(entry["masters"]):
        raise SystemExit(f"import_into_app: {scene} has masters {sorted(entry['masters'])} but hosted files {sorted(hosted)}; run landscapes.py make in Quran_Resources.")
    name = scene[0].upper() + scene[1:]
    if not hosted:
        # A shader that draws without a picture (Ebru): nothing to download, so it is in the app from the start.
        return f'    {name}("{scene}", "{entry["fragment"]}", width = 0, height = 0, painting = null, guide = null),'
    width, height = entry["pixels"]
    guide = kotlin_pin(scene, hosted["guide"]) if "guide" in hosted else "null"
    return (f'    {name}("{scene}", "{entry["fragment"]}", {width}, {height},\n'
            f'        painting = {kotlin_pin(scene, hosted["painting"])},\n'
            f'        guide = {guide}),')


def copy_checked(source: Path, digest: str | None, target: Path):
    data = source.read_bytes()
    if digest is not None and hashlib.sha256(data).hexdigest() != digest:
        raise SystemExit(f"import_into_app: {source} is not the shader the selection records; run landscapes.py take again in Quran_Resources.")
    target.write_bytes(data)


TEMPLATE = '''package com.example.quran.core.scene.painted

import com.example.quran.core.download.model.PackFile

// Written by Code/Development/Design/Home_Landscapes/import_into_app.py from Quran_Resources' Code/Landscapes/selection.json: change it there, then run the script.

/**
 * The painted Home landscapes (owner, 2026-12-17): each a shader of our designer's, most with a painting and some with a guide whose channels the shader reads as data
 * (skyline, water, metalwork). Every file is pinned by fingerprint, size and SHA-256; a repainted scene is a new file and a new pin, never a change under an old name.
 * [fragment] is its shader in the app's files (home_landscapes/), [width] × [height] the exact size of both images. A landscape with no [painting] draws from its
 * shader alone and needs no download.
 */
enum class PaintedLandscape(val id: String, val fragment: String, val width: Int, val height: Int, val painting: PackFile?, val guide: PackFile?) {
ENTRIES
}

private const val ORIGIN = "''' + ORIGIN + '''"
private const val FOLDER = "Pictures/Landscapes"
'''


def main():
    resources = sibling("Quran_Resources")
    masters = resources / "Images/Landscapes/Masters"
    selection = json.loads((resources / "Code/Landscapes/selection.json").read_text())
    if SHADERS.exists():
        shutil.rmtree(SHADERS)
    SHADERS.mkdir(parents=True)
    copy_checked(masters / "plane.vert", None, SHADERS / "plane.vert")
    for scene, entry in sorted(selection["scenes"].items()):
        copy_checked(masters / scene / entry["fragment"], entry["shader"], SHADERS / entry["fragment"])
    lines = "\n".join(entry_line(scene, entry) for scene, entry in sorted(selection["scenes"].items()))
    PINS.parent.mkdir(parents=True, exist_ok=True)
    PINS.write_text(TEMPLATE.replace("ENTRIES", lines[:-1] + ";"))
    for path in sorted(SHADERS.iterdir()):
        print(f"{path.name}: {path.stat().st_size // 1024} KiB")
    print(f"wrote {PINS.relative_to(REPO)} with {len(selection['scenes'])} landscapes")


if __name__ == "__main__":
    main()
