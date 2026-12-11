#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = []
# ///
"""Turns the Lucide icons the app uses into one Kotlin file, so the app carries only those icons.

Why this exists: Compose Multiplatform cannot draw an SVG file as a resource on Android, and an icon library would put
thousands of icons into an app that uses a few dozen (see Project_Manag/Docs/Decisions/ui_Helpers.md and the investigation
in Project_Manag/Docs/Investigation/Ui_Assets/). So each icon we use becomes a few lines of Kotlin that Compose's own
PathParser turns into an ImageVector.

    lucide_to_imagevector.py                 # reads icons_Used.txt, writes LucideIcons.kt and LucideLicense.kt in the design package
    lucide_to_imagevector.py --check         # fails when the written file is not what the list would give

The list, `icons_Used.txt`, has one Lucide name per line (the file name in Repos/lucide/icons without .svg). A name may end
in `:filled` to get a variant whose shapes are also filled, which suits solid symbols such as play and pause. Lines that
start with # are comments.

The Lucide SVG files are very regular (1,877 files: root attributes always the same, only path, circle, rect, line, ellipse,
polyline and polygon, no transforms). This script accepts exactly that and stops with an error on anything else, so a new
shape is looked at by a person instead of being guessed. The source is the sparse clone in Repos/lucide, see
Project_Manag/Docs/Setup/repos_List.md for the clone command.
"""
import argparse
import re
import subprocess
import sys
import xml.etree.ElementTree as ElementTree
from pathlib import Path

REPO = Path(__file__).resolve().parents[3]
LUCIDE = REPO / "Repos" / "lucide"
LIST = Path(__file__).resolve().parent / "icons_Used.txt"
OUTPUT = REPO / "shared/src/commonMain/kotlin/com/example/quran/core/design/icons/LucideIcons.kt"
LICENSE_OUTPUT = OUTPUT.with_name("LucideLicense.kt")

# What every Lucide file says on its root element. Anything else means the format changed.
ROOT = {"width": "24", "height": "24", "viewBox": "0 0 24 24", "fill": "none", "stroke": "currentColor",
        "stroke-width": "2", "stroke-linecap": "round", "stroke-linejoin": "round"}
SVG = "{http://www.w3.org/2000/svg}"
SAFE_PATH = re.compile(r"^[0-9a-zA-Z .,+-]+$")


def number(text: str | None, default: float | None = None) -> float:
    if text is None:
        if default is None:
            raise SystemExit("A shape is missing a number it needs")
        return default
    return float(text)


def fmt(value: float) -> str:
    text = f"{value:.4f}".rstrip("0").rstrip(".")
    return "0" if text in ("-0", "") else text


def circle_path(cx: float, cy: float, rx: float, ry: float) -> str:
    return f"M{fmt(cx - rx)} {fmt(cy)}a{fmt(rx)} {fmt(ry)} 0 1 0 {fmt(2 * rx)} 0a{fmt(rx)} {fmt(ry)} 0 1 0 {fmt(-2 * rx)} 0z"


def rect_path(element: ElementTree.Element) -> str:
    x, y = number(element.get("x"), 0), number(element.get("y"), 0)
    w, h = number(element.get("width")), number(element.get("height"))
    rx_text, ry_text = element.get("rx"), element.get("ry")
    rx = number(rx_text, number(ry_text, 0)) if rx_text or ry_text else 0.0
    ry = number(ry_text, rx)
    rx, ry = min(rx, w / 2), min(ry, h / 2)
    if rx == 0 and ry == 0:
        return f"M{fmt(x)} {fmt(y)}h{fmt(w)}v{fmt(h)}h{fmt(-w)}z"
    arc = f"a{fmt(rx)} {fmt(ry)} 0 0 1"
    return (f"M{fmt(x + rx)} {fmt(y)}h{fmt(w - 2 * rx)}{arc} {fmt(rx)} {fmt(ry)}v{fmt(h - 2 * ry)}{arc} {fmt(-rx)} {fmt(ry)}"
            f"h{fmt(-(w - 2 * rx))}{arc} {fmt(-rx)} {fmt(-ry)}v{fmt(-(h - 2 * ry))}{arc} {fmt(rx)} {fmt(-ry)}z")


def points_path(element: ElementTree.Element, close: bool) -> str:
    numbers = [float(n) for n in re.split(r"[ ,]+", element.get("points", "").strip()) if n]
    if len(numbers) < 4 or len(numbers) % 2:
        raise SystemExit("A polyline or polygon has no usable points")
    pairs = [f"{fmt(numbers[i])} {fmt(numbers[i + 1])}" for i in range(0, len(numbers), 2)]
    return "M" + "L".join(pairs) + ("z" if close else "")


def shapes_of(svg_file: Path) -> list[tuple[str, bool]]:
    """The shapes of one icon as (path text, filled), in drawing order."""
    root = ElementTree.parse(svg_file).getroot()
    if root.tag != SVG + "svg":
        raise SystemExit(f"{svg_file.name}: not an svg file")
    for key, value in ROOT.items():
        if root.get(key) != value:
            raise SystemExit(f"{svg_file.name}: the root says {key}={root.get(key)!r}, Lucide files say {value!r}. Look at the file before going on")
    shapes = []
    for element in root:
        kind = element.tag.removeprefix(SVG)
        if set(element.attrib) - {"d", "cx", "cy", "r", "rx", "ry", "x", "y", "width", "height", "x1", "y1", "x2", "y2", "points", "fill"}:
            raise SystemExit(f"{svg_file.name}: a {kind} has attributes this script does not know: {sorted(element.attrib)}")
        fill = element.get("fill")
        if fill not in (None, "currentColor"):
            raise SystemExit(f"{svg_file.name}: a {kind} has fill={fill!r}")
        if kind == "path":
            path = element.get("d", "")
        elif kind == "circle":
            r = number(element.get("r"))
            path = circle_path(number(element.get("cx"), 0), number(element.get("cy"), 0), r, r)
        elif kind == "ellipse":
            path = circle_path(number(element.get("cx"), 0), number(element.get("cy"), 0), number(element.get("rx")), number(element.get("ry")))
        elif kind == "rect":
            path = rect_path(element)
        elif kind == "line":
            path = f"M{fmt(number(element.get('x1')))} {fmt(number(element.get('y1')))}L{fmt(number(element.get('x2')))} {fmt(number(element.get('y2')))}"
        elif kind in ("polyline", "polygon"):
            path = points_path(element, close=kind == "polygon")
        else:
            raise SystemExit(f"{svg_file.name}: a {kind} element, which this script does not know")
        if not SAFE_PATH.match(path):
            raise SystemExit(f"{svg_file.name}: path text with unexpected characters: {path[:40]!r}")
        shapes.append((path, fill == "currentColor"))
    if not shapes:
        raise SystemExit(f"{svg_file.name}: no shapes")
    return shapes


def kotlin_name(lucide_name: str) -> str:
    if not re.fullmatch(r"[a-z][a-z0-9]*(-[a-z0-9]+)*", lucide_name):
        raise SystemExit(f"{lucide_name!r} is not a Lucide icon name")
    return "".join(part.capitalize() for part in lucide_name.split("-"))


def read_list() -> list[tuple[str, bool]]:
    entries = []
    for raw in LIST.read_text().splitlines():
        line = raw.split("#")[0].strip()
        if not line:
            continue
        name, _, variant = line.partition(":")
        if variant not in ("", "filled"):
            raise SystemExit(f"{line!r}: only :filled is known")
        entries.append((name, variant == "filled"))
    if len({(n, f) for n, f in entries}) != len(entries):
        raise SystemExit("icons_Used.txt names an icon twice")
    return entries


def lucide_stamp() -> str:
    result = subprocess.run(["git", "-C", str(LUCIDE), "log", "-1", "--format=%h, %cs"], capture_output=True, text=True)
    if result.returncode != 0:
        raise SystemExit("Repos/lucide is not a git clone, see Project_Manag/Docs/Setup/repos_List.md")
    return result.stdout.strip()


def render() -> str:
    lines = []
    for name, filled in sorted(read_list()):
        svg_file = LUCIDE / "icons" / f"{name}.svg"
        if not svg_file.exists():
            raise SystemExit(f"Repos/lucide/icons/{name}.svg does not exist: look the name up in that folder")
        kotlin = kotlin_name(name) + ("Filled" if filled else "")
        calls = "; ".join(f'{"filledStroke" if (filled or dot) else "stroke"}("{path}")' for path, dot in shapes_of(svg_file))
        lines.append(f'    val {kotlin}: ImageVector by lazy {{ lucideIcon("{name}{":filled" if filled else ""}") {{ {calls} }} }}')
    body = "\n".join(lines)
    return f"""package com.example.quran.core.design.icons

import androidx.compose.ui.graphics.vector.ImageVector

/*
 * GENERATED by Code/Development/Icons/lucide_to_imagevector.py from the Lucide icons (commit {lucide_stamp()}).
 * Lucide is ISC licensed, with the MIT licence for the icons that come from Feather; both notices are on the Sources and
 * credits page. Do not edit by hand: add the name to Code/Development/Icons/icons_Used.txt and run the script. Only icons
 * that a screen uses are listed, LucideIconsTest checks that.
 */
object LucideIcons {{
{body}
}}
"""


def render_license() -> str:
    """The two notices of Lucide's LICENSE file as Kotlin constants, copied as they are, plus which used icons come from Feather."""
    text = (LUCIDE / "LICENSE").read_text()
    isc, _, rest = text.partition("\n---\n")
    feather_line = next((line for line in rest.splitlines() if line.startswith("airplay,")), None)
    mit_marker = "The MIT License (MIT)"
    if feather_line is None or mit_marker not in rest or '"""' in text:
        raise SystemExit("Repos/lucide/LICENSE does not look like it did on 2026-10-09: read it and adjust this script")
    mit = rest[rest.index(mit_marker):].replace("(for the icons listed above)", "(for the icons that come from Feather)").strip()
    feather = {name.strip() for name in feather_line.split(",")}
    used_feather = sorted(name for name, _ in read_list() if name in feather)
    names = ", ".join(f'"{name}"' for name in used_feather)
    kq = '"' * 3  # Kotlin raw string quotes
    return f"""package com.example.quran.core.design.icons

/*
 * GENERATED by Code/Development/Icons/lucide_to_imagevector.py from Repos/lucide/LICENSE (commit {lucide_stamp()}). Do not edit by hand.
 * The texts are the ones the licenses ask to be shown with copies of the icons, the credits page shows them.
 */
object LucideLicense {{
    /** The ISC license of the Lucide icons. */
    const val ISC = {kq}{isc.strip()}{kq}

    /** The MIT license of the icons that Lucide took over from Feather. */
    const val MIT = {kq}{mit}{kq}

    /** The icons of the app that come from Feather, by their Lucide names. */
    val featherIconsUsed: List<String> = listOf({names})
}}
"""


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--check", action="store_true", help="fail when the written file differs from what the list gives")
    args = parser.parse_args()
    outputs = {OUTPUT: render(), LICENSE_OUTPUT: render_license()}
    if args.check:
        stale = [path.name for path, text in outputs.items() if not path.exists() or path.read_text() != text]
        if stale:
            sys.exit(f"{', '.join(stale)} is not what icons_Used.txt and the Lucide license give: run lucide_to_imagevector.py")
        print("LucideIcons.kt and LucideLicense.kt match")
        return
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    for path, text in outputs.items():
        path.write_text(text)
    print(f"Wrote {OUTPUT.relative_to(REPO)} ({len(read_list())} icons) and {LICENSE_OUTPUT.name}")


if __name__ == "__main__":
    main()
