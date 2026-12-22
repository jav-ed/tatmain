#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""From the widget code to pictures in one command, with no emulator and no phone.

Gradle compiles the app and Robolectric draws the debug board (WidgetBoardActivity, every face of the prayer widget) on this machine, through
Android's own renderer, in each theme and text size asked. The old pictures are cleared first, then a page that shows them all at phone size is written.
Open the page once and reload it after each run:
  uv run Code/Development/Widgets/widget_pictures.py
  uv run Code/Development/Widgets/widget_pictures.py --theme Ink --scale 1 --part times    # one picture, the quickest loop
Docs: Project_Manag/Docs/Widgets/building_Widgets.md, "Seeing the faces".
"""
import argparse
import html
from pathlib import Path
import sys
import shutil
import time

ROOT = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(ROOT / ".agents/skills/app-skills/Code"))
from Build.bounded_gradle import run_gradle  # noqa: E402

OUT = ROOT / "Scratch/Screenshots/Widget/Board"
TEST = "com.example.quran.widget.WidgetBoardPictures"
PARTS = ["times", "day", "designs", "landscape", "next", "states", "reading", "date", "large", "olive", "bookplate", "meridian", "plain", "player", "bounds"]
# The board is drawn at xxhdpi (the test's @Config); the page divides by it so a face shows at its size in dp, as on a phone.
DENSITY = 2.625


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--theme", nargs="+", default=["Ink", "InkNight"], help="AppTheme names, as in the app's theme setting")
    parser.add_argument("--scale", nargs="+", default=["1", "1.3", "2"], help="the reader's text sizes (font scale)")
    parser.add_argument("--part", nargs="+", default=PARTS, choices=PARTS, help="times: the prayer faces with times; day: from morning to night; designs: Arch and the choices in Details; next: Next prayer; states: the short prayer sizes and the Ask and Quiet faces; reading: Continue reading; date: the date")
    parser.add_argument("--wait-lock", type=float, default=300, help="seconds to wait for the shared build lock, 0-600")
    parser.add_argument("--write-picker", action="store_true", help="Refresh the five packaged picker previews from the same renderer")
    args = parser.parse_args()
    parts = args.part + (["picker"] if args.write_picker else [])

    OUT.mkdir(parents=True, exist_ok=True)
    for old in OUT.glob("board_*.png"):
        old.unlink()
    started = time.monotonic()
    code = run_gradle([":androidApp:testDebugUnitTest", "--tests", TEST], [
        f"-PwidgetBoard.out={OUT}", f"-PwidgetBoard.themes={','.join(args.theme)}",
        f"-PwidgetBoard.scales={','.join(args.scale)}", f"-PwidgetBoard.parts={','.join(parts)}",
    ], lock_wait_seconds=args.wait_lock)
    if code != 0:
        sys.exit(f"Gradle failed ({code}); the test report is androidApp/build/reports/tests/testDebugUnitTest/index.html")
    if args.write_picker:
        target = ROOT / "androidApp/src/main/res/drawable-xhdpi"
        target.mkdir(exist_ok=True)
        for name in ("prayer", "next", "reading", "date", "player"):
            image = OUT / f"widget_preview_{name}.webp"
            if image.stat().st_mtime < started:
                sys.exit(f"Renderer did not refresh {image.name}")
            shutil.copyfile(image, target / image.name)
    pictures = sorted(OUT.glob("board_*.png"))
    expected = len(args.theme) * len(args.scale) * len(args.part)
    if len(pictures) != expected:
        sys.exit(f"Expected {expected} pictures in {OUT}, found {len(pictures)}: the board test was skipped or stopped early; see the test report")
    page = write_page(pictures, args)
    print(f"{len(pictures)} pictures in {time.monotonic() - started:.0f} s. Open or reload: file://{page}")


def write_page(pictures: list[Path], args: argparse.Namespace) -> Path:
    """One row per part and text size, the themes side by side, each picture at its size in dp."""
    rows = []
    for part in args.part:
        for scale in args.scale:
            cells = []
            for theme in args.theme:
                picture = OUT / f"board_{theme}_{scale}_{part}.png"
                if picture not in pictures:
                    sys.exit(f"Missing picture {picture.name}; the board test drew {[p.name for p in pictures]}")
                width = png_width(picture) / DENSITY
                cells.append(f'<a href="{picture.name}"><img src="{picture.name}?{int(picture.stat().st_mtime)}" width="{width:.0f}" alt="{html.escape(picture.stem)}"></a>')
            rows.append(f"<h2>{html.escape(part)} · text {html.escape(scale)}x</h2><div class=row>{''.join(cells)}</div>")
    page = OUT / "index.html"
    page.write_text(f"""<!DOCTYPE html><html><head><meta charset="utf-8"><title>Widget board</title>
<style>body{{background:#2b2e33;color:#eee;font:14px system-ui;margin:24px}}.row{{display:flex;gap:24px;align-items:flex-start;flex-wrap:wrap}}
h2{{font-weight:500;font-size:15px;margin:28px 0 10px}}img{{display:block;border-radius:6px}}</style></head><body>
<p>Drawn {time.strftime('%Y-%m-%d %H:%M:%S')} from the current code. Click a picture for its full size.</p>
{''.join(rows)}</body></html>""")
    return page


def png_width(path: Path) -> int:
    # The width sits in the PNG header (IHDR), bytes 16 to 20.
    return int.from_bytes(path.read_bytes()[16:20], "big")


if __name__ == "__main__":
    main()
