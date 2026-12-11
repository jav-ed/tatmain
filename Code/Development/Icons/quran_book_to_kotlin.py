#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = []
# ///
"""Turns the book of the Rishta Web landing page into the Kotlin file that the Quran mark and the animated book of the app draw.

The owner's book (a Quran on a folding stand, `Ink_Book.astro`) is baked from `build_Book_Art` in `book_Parts.ts`: layers of SVG path text, each with a role (the cloth, the fine gilt lines, the small gold
shapes, the lines of writing and so on). This script runs that generator with bun, takes the layers as they are and writes them into `QuranBookPaths.kt` in the `marks/quran/book` folder. Nothing is
redrawn by hand: when the book of the web site changes, run this again. How the pieces move is the web site's `ink_Book.css`, which `BookMove.kt` follows step by step.

    quran_book_to_kotlin.py                 # runs the generator and writes QuranBookPaths.kt
    quran_book_to_kotlin.py --check         # fails when the written file is not what the generator gives now
    quran_book_to_kotlin.py --rishta PATH   # another checkout of Rishta Web (the default sits beside the other projects, see Project_Manag/Docs/Setup/internal_Repo_Paths.md)

What it needs: bun (`~/.bun/bin/bun`), and the Rishta Web repo. The facts of the mark and the book: Project_Manag/Docs/Design/quran_Mark.md.
"""
import argparse
import json
import subprocess
import sys
import tempfile
from pathlib import Path

REPO = Path(__file__).resolve().parents[3]
DEFAULT_RISHTA = REPO.parents[2] / "05_Shadi" / "01_Rishta_Web"
GENERATOR = Path("src/Scripts/Astro_Frontmatter/Common/Ink/book_Parts.ts")
OUTPUT = REPO / "shared/src/commonMain/kotlin/com/example/quran/core/design/marks/quran/book/QuranBookPaths.kt"
BUN = Path.home() / ".bun/bin/bun"
CHUNK = 600  # Kotlin text is joined from pieces of this length: long enough to keep the generated file under 300 lines, short enough that no line is huge

ROLES = {"line": "Line", "thread": "Thread", "writing": "Writing", "stone": "Stone", "paper": "Paper", "gilt": "Gilt", "inlay": "Inlay", "ribbon": "Ribbon", "bound": "Bound", "gold": "Gold"}
# The cover of the closed book: its layers in the order of `outside` (cloth, gilt ornament, small gold shapes, spine strip, gilt lines of the spine). The small mark takes the cloth and the ornament
# from here, moved to its own corner; the cover starts at COVER_X, COVER_Y and its cloth is rounded by 3.5 at the outer corner (book_Parts.ts).
COVER_LAYERS = ("bound", "gilt", "inlay")
COVER_X, COVER_Y = 21.0, 14.0

RUNNER = """
import { build_Book_Art } from %s;
console.log(JSON.stringify(build_Book_Art()));
"""


def run_generator(rishta: Path) -> dict:
    generator = rishta / GENERATOR
    if not generator.is_file():
        sys.exit(f"The book generator is not at {generator}. Pass the checkout of Rishta Web with --rishta.")
    if not BUN.is_file():
        sys.exit(f"bun is not at {BUN}; install it (mise or https://bun.sh) before running this script.")
    # The runner lives in a temporary folder, away from the repo, and gets the generator's absolute path written into it.
    with tempfile.TemporaryDirectory() as folder:
        runner = Path(folder) / "run.ts"
        runner.write_text(RUNNER % json.dumps(str(generator)))
        done = subprocess.run([str(BUN), "run", str(runner)], capture_output=True, text=True)
    if done.returncode != 0:
        sys.exit(f"The book generator failed:\n{done.stderr}")
    art = json.loads(done.stdout)
    for key in ("view_Box", "spine", "ribbon_Top", "tint_Origin_X", "stand", "block", "page", "lines", "outside", "inside", "ribbon"):
        if key not in art:
            sys.exit(f"The generator's book has no '{key}': the shape of build_Book_Art changed, so this script and BookMove.kt need a look.")
    if len(art["lines"]) != 9:
        sys.exit(f"The book has {len(art['lines'])} lines of writing, BookMove.kt moves 9.")
    return art


def kotlin_string(text: str) -> str:
    pieces = [text[i:i + CHUNK] for i in range(0, len(text), CHUNK)]
    return " +\n        ".join(json.dumps(piece) for piece in pieces)


def layer(item: dict) -> str:
    role = ROLES.get(item["role"])
    if role is None:
        sys.exit(f"The book has a layer with the role '{item['role']}', which BookRole does not know.")
    return f"BookLayer(BookRole.{role},\n        {kotlin_string(item['path'])})"


def layers(name: str, doc: str, items: list) -> str:
    body = ",\n    ".join(layer(item) for item in items)
    return f"/** {doc} */\ninternal val {name}: List<BookLayer> = listOf(\n    {body},\n)\n"


def render(art: dict) -> str:
    x, y, width, height = (float(n) for n in art["view_Box"].split())
    lines = ",\n    ".join(f"BookLine({layer(line['layer'])},\n        {layer(line['tint'])})" for line in art["lines"])
    cover = {item["role"]: item["path"] for item in art["outside"][0:3]}
    if tuple(cover) != COVER_LAYERS:
        sys.exit(f"The cover is not layers 0 to 2 of 'outside' any more (they are {tuple(cover)}), so the small mark would draw the wrong paths.")
    if not cover["bound"].startswith(f"M{COVER_X + 3.5:.1f} {COVER_Y:.1f}"):
        sys.exit(f"The cloth of the cover does not start at {COVER_X}, {COVER_Y} any more ({cover['bound'][:30]}), so the small mark would be moved wrongly.")
    return (
        "package com.example.quran.core.design.marks.quran.book\n\n"
        "// Generated by Code/Development/Icons/quran_book_to_kotlin.py from build_Book_Art of the Rishta Web repo (book_Parts.ts). Do not edit by hand: run the script again.\n"
        "// The book is drawn in units of the web book: the box below, the spine at SPINE_X, the closed cover at BOOK_COVER_X and BOOK_COVER_Y (54 wide, 80 tall).\n\n"
        f"internal const val BOOK_VIEW_X = {x:g}f\ninternal const val BOOK_VIEW_Y = {y:g}f\ninternal const val BOOK_VIEW_WIDTH = {width:g}f\ninternal const val BOOK_VIEW_HEIGHT = {height:g}f\n"
        f"internal const val BOOK_SPINE_X = {art['spine'][0]:g}f\ninternal const val BOOK_SPINE_Y = {art['spine'][1]:g}f\n"
        f"internal const val BOOK_RIBBON_X = {art['ribbon_Top'][0]:g}f\ninternal const val BOOK_RIBBON_Y = {art['ribbon_Top'][1]:g}f\n"
        f"internal const val BOOK_TINT_ORIGIN_X = {art['tint_Origin_X']:g}f\n\n"
        + layers("BOOK_STAND", "The folding stand under the book: it stays where it is.", art["stand"]) + "\n"
        + layers("BOOK_BLOCK", "The gilded page edges of the left side, there from the start.", art["block"]) + "\n"
        + layers("BOOK_PAGE", "The first page, which shows when the cover has crossed the spine.", art["page"]) + "\n"
        + f"/** The nine lines of writing, each with the soft tint that runs under it. */\ninternal val BOOK_LINES: List<BookLine> = listOf(\n    {lines},\n)\n\n"
        + layers("BOOK_OUTSIDE", "The outside of the cover (cloth, ornament, the spine), as the closed book shows it.", art["outside"]) + "\n"
        + layers("BOOK_INSIDE", "The inside of the cover (its board and the tinted endpaper), which lies on the right when the book is open.", art["inside"]) + "\n"
        + layers("BOOK_RIBBON", "The ribbon that hangs from the gutter.", art["ribbon"]) + "\n"
        + f"/** Where the closed cover starts, in the units of the book. */\ninternal const val BOOK_COVER_X = {COVER_X:g}f\ninternal const val BOOK_COVER_Y = {COVER_Y:g}f\n\n"
        + "/** The cloth of the closed cover, without its spine. */\n"
        + f"internal const val BOOK_COVER_CLOTH =\n        {kotlin_string(cover['bound'])}\n\n"
        + "/** The fine gilt lines of the cover's ornament, in the units of the closed book. */\n"
        + f"internal const val BOOK_COVER_GILT =\n        {kotlin_string(cover['gilt'])}\n\n"
        + "/** The small gold shapes of the cover's ornament. */\n"
        + f"internal const val BOOK_COVER_INLAY =\n        {kotlin_string(cover['inlay'])}\n"
    )


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--check", action="store_true", help="fail when the written file is not what the generator gives now")
    parser.add_argument("--rishta", type=Path, default=DEFAULT_RISHTA, help="the checkout of Rishta Web")
    args = parser.parse_args()
    text = render(run_generator(args.rishta))
    if args.check:
        if not OUTPUT.is_file() or OUTPUT.read_text() != text:
            sys.exit(f"{OUTPUT.relative_to(REPO)} is not what the book generator gives now; run quran_book_to_kotlin.py")
        print(f"{OUTPUT.name} matches")
        return
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(text)
    print(f"Wrote {OUTPUT.relative_to(REPO)} ({len(text.splitlines())} lines, {len(text) // 1024} KB)")


main()
