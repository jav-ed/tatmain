#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = ["pillow>=10.1"]
# ///
"""Take the home of the starting picture page for several pictures, hours, lights and movements in ONE offscreen run, and put them side by side.

The page is the home drawn with its own code, with the sheet of choices over its foot, and the hour chips of the sheet's Hour tab (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha) change the hour of the
picture only, so one run of the app can look at many combinations: a run costs one wait for the shared build lock, where the home route needs a run for every hour (the hour of the home is set
before the app starts). The home route stays the way to look at the words on a picture at the real hour (the ink, the veil, the date at the largest text size): this sheet is for pictures,
lights and movements. Each cell is the page with its sheet put down, and the head of the sheet is cropped off.

  home_sheet.py Scratch/Screenshots/home_sheet/trees --pictures Tree,OliveTree,Plant --hours Dhuhr,Maghrib,Isha
  home_sheet.py Scratch/Screenshots/home_sheet/lights --pictures Oasis --lights SunAndMoon,TurningSky,LightOnly --hours Isha
  home_sheet.py Scratch/Screenshots/home_sheet/rain --pictures Tree --movements Rain,Snow,Clouds,Fireflies --hours Dhuhr,Isha --wait 4000

Several sheets in the same run (one wait for the lock): give --sheet once for each, as name:key=value;key=value with the keys pictures, lights, movements, hours and wait; the options above are
then only the defaults of the keys a sheet leaves out. The files are OUT_<name>.png.

  home_sheet.py Scratch/Screenshots/home_sheet/all --hours Dhuhr,Isha \\
      --sheet "trees:pictures=Tree,OliveTree,Plant;hours=Dhuhr,Maghrib,Isha" --sheet "rain:pictures=Tree;movements=Rain,Snow;wait=4000"

Names are those of the enums (ScenePicture, SceneLight, SceneMovement); the hours are the chips of the Hour tab (the prayer times of Makkah on 2026-10-21 are used). Rows are the pictures, lights or
movements, columns the hours. A sheet is OUT.png (OUT_<name>.png when there are several) and every cell is OUT_<picture>_<light>_<movement>_<hour>.png (with the sheet's name after OUT_ when
there are several): the whole page, and next to it the home without the head of the sheet as ..._crop.png, to look at one cell at full size. --wait lets the app run that many milliseconds before
each cell is taken (a movement needs seconds to show; the clock of the run is the app's own). Ask a picture only for the lights and movements it offers, and for hours only with a light that
follows the hour: the sheet has no tab or card for anything else, so there is nothing to tap. Setup and background: Project_Manag/Docs/Setup/desktop_Setup.md
"""
import argparse
import subprocess
import sys
from dataclasses import dataclass
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
DRIVER = REPO / ".agents/skills/app-skills/Code/Preview/offscreen.py"

LABELS = {  # the text on the card or the row that is tapped to choose it
    "Dunes": "Dunes by the hour", "Oasis": "Oasis", "Tree": "Tree", "OliveTree": "Olive tree", "Plant": "Plant", "Poster": "Poster", "Sundial": "Sundial", "Lattice": "Lattice light",
    "Fixed": "Fixed light", "SunAndMoon": "Sun and moon", "TurningSky": "Turning sky", "LightOnly": "Light only",
    "None": "None", "Clouds": "Clouds", "Leaves": "Falling leaves", "Rain": "Rain", "Snow": "Snow", "Fireflies": "Fireflies", "Breeze": "Breeze",
}
HOURS = ("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
# The window is a phone: the page is the home itself, and the sheet of choices over its foot is brought up by a tab and put down by its grip.
WIDTH_DP, HEIGHT_DP, DENSITY = 390, 844, 2
# What of the foot of a cell is cut off: the head of the sheet that stays when it is put down, with the room around it (the lines of the home stand just above it).
HEAD_DP = 92
KEYS = ("pictures", "lights", "movements", "hours", "wait")
# The clock of the run is driven by hand, so a tap changes the page only when the clock moves on (seen 2026-11-04: every cell showed the hour before it): every tap is followed by a few frames.
SETTLE_MS = 50
# The sheet takes this long to come up or go down, and the clock of the run moves only through wait: a tab is followed by it before a card of the sheet is tapped.
SHEET_MS = 600
GRIP = "Choices"  # what a screen reader calls the grip of the sheet, which puts it down


@dataclass
class Sheet:
    name: str
    pictures: list[str]
    lights: list[str]
    movements: list[str]
    hours: list[str]
    wait: int


def split_sheet(spec: str, defaults: dict[str, str]) -> Sheet:
    """A sheet from `name:key=value;key=value`; the keys it leaves out come from [defaults]."""
    name, colon, rest = spec.partition(":")
    if not colon or not name or "=" in name:
        sys.exit(f"--sheet '{spec}' must look like name:pictures=Tree,Plant;hours=Dhuhr")
    values = dict(defaults)
    for part in filter(None, rest.split(";")):
        key, equals, value = part.partition("=")
        if not equals or key not in KEYS:
            sys.exit(f"--sheet '{spec}': '{part}' is not key=value with a key of {', '.join(KEYS)}")
        values[key] = value
    return make_sheet(name, values)


def make_sheet(name: str, values: dict[str, str]) -> Sheet:
    sheet = Sheet(name, values["pictures"].split(","), values["lights"].split(","), values["movements"].split(","), values["hours"].split(","), int(values["wait"]))
    for word in sheet.pictures + sheet.lights + sheet.movements:
        if word not in LABELS:
            sys.exit(f"{word} is not a picture, light or movement; the names are {', '.join(LABELS)}")
    for hour in sheet.hours:
        if hour not in HOURS:
            sys.exit(f"{hour} is not an hour chip; the chips are {', '.join(HOURS)}")
    # A fixed light ignores the hour, so the sheet has no Hour tab for it and the chips cannot be tapped: that light is looked at on the page itself.
    if "Fixed" in sheet.lights:
        sys.exit("The light Fixed has no Hour tab on the page (it ignores the hour), so no cell can be taken for it; the lights of a sheet are SunAndMoon, TurningSky and LightOnly")
    return sheet


def cell_name(out: Path, sheet: str, picture: str, light: str, movement: str, hour: str) -> Path:
    prefix = f"{sheet}_" if sheet else ""
    return out.parent / f"{out.name}_{prefix}{picture}_{light}_{movement}_{hour}.png"


def crop_preview(path: Path) -> Image.Image:
    image = Image.open(path).convert("RGB")
    return image.crop((0, 0, image.width, image.height - HEAD_DP * DENSITY))


def script_for(out: Path, sheets: list[Sheet], named: bool) -> tuple[list[str], dict[str, list]]:
    """The lines of the offscreen script, and for each sheet its cells as (picture, light, movement, hour, file)."""
    lines = [f"size: {WIDTH_DP}x{HEIGHT_DP}", f"density: {DENSITY}", "route: settings:home:picture", "prayer: place=Makkah;method=UmmAlQura", "now: 2026-10-21T09:05:00Z", "clock: hand"]

    def tap(label: str) -> None:
        lines.extend([f"tap: {label}", f"wait: {SETTLE_MS}"])

    def tab(name: str) -> None:
        # A tab brings the sheet up when it is down, so the cards of the tab are in reach after the sheet's own time.
        lines.extend([f"tap: {name}", f"wait: {SHEET_MS}"])

    # What the page is in as the script goes on, so a cell taps only what changes and knows whether something moves (the app starts on no movement).
    now: dict[str, str | None] = {"picture": None, "light": None, "hour": None}
    moves = False

    def stand_still() -> None:
        # A card of a row that slides sideways may be out of sight, and the tap on it scrolls the row: nothing may move then (OffscreenSteps.kt). The chip Still is in plain view, so it stops a running movement without a scroll.
        nonlocal moves
        if not moves:
            return
        tab("Movement")
        tap("Still")
        moves = False

    cells: dict[str, list] = {}
    for sheet in sheets:
        cells[sheet.name] = []
        for picture in sheet.pictures:
            for light in sheet.lights:
                for hour in sheet.hours:
                    for movement in sheet.movements:
                        stand_still()
                        # The cards of the picture and of the movement can be out of sight in their rows, which is why nothing moves while they are tapped; the chips of the hour wrap and are always in view.
                        for key, tab_name, label, wanted in (("picture", "Picture", LABELS[picture], picture), ("light", "Light", LABELS[light], light), ("hour", "Hour", hour, hour)):
                            if now[key] != wanted:
                                tab(tab_name)
                                tap(label)
                                now[key] = wanted
                        # The movement is the last choice of a cell, and Moving brings it to life after it is chosen (a Still of an earlier cell stays until then).
                        tab("Movement")
                        tap(LABELS[movement])
                        if movement != "None":
                            tap("Moving")
                            moves = True
                            if sheet.wait:
                                lines.append(f"wait: {sheet.wait}")
                        # The sheet is put down for the picture, and the next tab brings it up again.
                        lines.extend([f"tap: {GRIP}", f"wait: {SHEET_MS}"])
                        cell = cell_name(out, sheet.name if named else "", picture, light, movement, hour)
                        lines.append(f"shot: {cell}")
                        cells[sheet.name].append((picture, light, movement, hour, cell))
    return lines, cells


def paste_sheet(sheet: Sheet, cells: list, target: Path, scale: float) -> str:
    rows: dict[tuple, list] = {}
    for picture, light, movement, _hour, cell in cells:
        preview = crop_preview(cell)
        # The cropped preview is kept beside the whole page, to look at one cell at full size.
        preview.save(cell.with_name(f"{cell.stem}_crop.png"))
        rows.setdefault((picture, light, movement), []).append(preview)
    sample = next(iter(next(iter(rows.values()))))
    gap = 12
    image = Image.new("RGB", ((sample.width + gap) * len(sheet.hours) + gap, (sample.height + gap) * len(rows) + gap), (40, 40, 40))
    for r, row in enumerate(rows.values()):
        for c, cell in enumerate(row):
            image.paste(cell, (gap + c * (sample.width + gap), gap + r * (sample.height + gap)))
    if scale != 1:
        image = image.resize((round(image.width * scale), round(image.height * scale)), Image.Resampling.LANCZOS)
    image.save(target)
    return f"{target}: {len(rows)} rows ({', '.join('/'.join(k) for k in rows)}) by {len(sheet.hours)} hours"


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("out", help="the start of every file name, like Scratch/Screenshots/home_sheet/trees")
    parser.add_argument("--pictures", default="Dunes", help="ScenePicture names, comma separated")
    parser.add_argument("--lights", default="SunAndMoon", help="SceneLight names, comma separated")
    parser.add_argument("--movements", default="None", help="SceneMovement names, comma separated")
    parser.add_argument("--hours", default="Dhuhr", help="Fajr, Sunrise, Dhuhr, Asr, Maghrib or Isha, comma separated")
    parser.add_argument("--wait", type=int, default=0, help="milliseconds the app runs before each cell is taken")
    parser.add_argument("--sheet", action="append", default=[], help="a sheet of its own in the same run: name:key=value;key=value (keys: pictures, lights, movements, hours, wait)")
    parser.add_argument("--paste-only", action="store_true", help="do not run the app: make the sheets from the page pictures that a run left (every cell of a sheet must be there)")
    parser.add_argument("--wait-lock", type=float, default=600, help="seconds to wait for the shared build lock")
    parser.add_argument("--scale", type=float, default=0.5, help="the scale of the sheet (the cells are kept whole)")
    args = parser.parse_args()
    out = Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    defaults = {"pictures": args.pictures, "lights": args.lights, "movements": args.movements, "hours": args.hours, "wait": str(args.wait)}
    named = bool(args.sheet)
    sheets = [split_sheet(spec, defaults) for spec in args.sheet] if named else [make_sheet("", defaults)]
    if len({sheet.name for sheet in sheets}) != len(sheets):
        sys.exit("Every --sheet needs a name of its own")

    lines, cells = script_for(out, sheets, named)
    if args.paste_only:
        missing = [str(cell) for sheet_cells in cells.values() for *_, cell in sheet_cells if not cell.exists()]
        if missing:
            sys.exit(f"--paste-only needs every cell, but {len(missing)} are not there, the first is {missing[0]}")
    else:
        result = subprocess.run(["uv", "run", str(DRIVER), "--wait-lock", str(args.wait_lock), *lines], cwd=REPO)
        if result.returncode != 0:
            return result.returncode
    for sheet in sheets:
        target = Path(f"{out}_{sheet.name}.png" if named else f"{out}.png")
        print(paste_sheet(sheet, cells[sheet.name], target, args.scale))
    return 0


if __name__ == "__main__":
    sys.exit(main())
