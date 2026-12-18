#!/usr/bin/env python3
# /// script
# requires-python = ">=3.11"
# ///
"""Fails when the app's Tatmain wordmark no longer draws the website's lettering.

    uv run Code/Development/Brand/wordmark_match.py

The website owns the lettering (Tatmain_Web src/Assets/Art/Tatmain.svg). TatmainWordmark.kt holds a copy, letter by letter
with the x of each, and borrows the dot of the i from TatmainDrop.kt. The website is only read, never written. Exit 1 on any difference.
"""
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

REPO = Path(__file__).resolve().parents[3]
REPO_PATHS = REPO / "Project_Manag/Docs/Setup/internal_Repo_Paths.md"
MARKS = REPO / "shared/src/commonMain/kotlin/com/example/quran/core/design/marks/tatmain"
SVG_NS = "{http://www.w3.org/2000/svg}"


def website_svg() -> Path:
    # Sibling repositories are named by shortcut and resolved in one table, never by a path written here.
    match = re.search(r"^\| `Tatmain_Web` \| `([^`]+)` \|", REPO_PATHS.read_text(), re.M)
    if not match:
        sys.exit(f"wordmark_match: {REPO_PATHS} has no row for `Tatmain_Web`.")
    svg = Path(match[1]) / "src/Assets/Art/Tatmain.svg"
    if not svg.is_file():
        sys.exit(f"wordmark_match: no wordmark at {svg}; the website moved or renamed it.")
    return svg


def from_website() -> tuple[str, list[tuple[str, str]]]:
    root = ET.parse(website_svg()).getroot()
    return root.get("viewBox"), [(path.get("d"), path.get("transform", "")) for path in root.iter(f"{SVG_NS}path")]


def number(value: float) -> str:
    return f"{value:g}"


def from_app() -> tuple[str, list[tuple[str, str]]]:
    kotlin = (MARKS / "TatmainWordmark.kt").read_text()
    constants = dict(re.findall(r'^private const val (\w+) = "([^"]+)"$', kotlin, re.M))
    floats = {name: float(value) for name, value in re.findall(r"^private const val (\w+) = (-?[\d.]+)f$", kotlin, re.M)}
    letters = re.search(r"private val LETTERS = listOf\((.*?)\n\)", kotlin, re.S)
    drop_at = re.search(r"private val DROP_AT = Offset\((-?[\d.]+)f, (-?[\d.]+)f\)", kotlin)
    dew = re.search(r'^internal const val MORNING_DEW = "([^"]+)"$', (MARKS / "TatmainDrop.kt").read_text(), re.M)
    if not (letters and drop_at and dew):
        sys.exit("wordmark_match: TatmainWordmark.kt or TatmainDrop.kt no longer has LETTERS, DROP_AT or MORNING_DEW in the form this check reads.")

    paths = []
    for name, x in re.findall(r"(\w+) to (-?[\d.]+)f", letters[1]):
        paths.append((constants[name], "" if float(x) == 0 else f"translate({number(float(x))})"))
    # The SVG places the dot between the i and the n, so the drop is compared at that place.
    dot = (dew[1], f"translate({number(float(drop_at[1]))} {number(float(drop_at[2]))}) scale({number(floats['DROP_SCALE']).lstrip('0')})")
    paths.insert(len(paths) - 1, dot)
    # The app draws from x 0, so the view starts there.
    view = f"0 {number(floats['VIEW_TOP'])} {number(floats['VIEW_WIDTH'])} {number(floats['VIEW_HEIGHT'])}"
    return view, paths


def main() -> int:
    web_view, web_paths = from_website()
    app_view, app_paths = from_app()
    problems = []
    if web_view != app_view:
        problems.append(f"viewBox: website {web_view!r}, app {app_view!r}")
    if len(web_paths) != len(app_paths):
        problems.append(f"the website has {len(web_paths)} paths, the app {len(app_paths)}")
    for index, (web, app) in enumerate(zip(web_paths, app_paths), 1):
        if web != app:
            problems.append(f"path {index}: website {web[1] or 'no transform'} {web[0][:40]}…, app {app[1] or 'no transform'} {app[0][:40]}…")
    for line in problems:
        print(line)
    if problems:
        print("The app's wordmark differs from the website's. Copy the website's lettering into TatmainWordmark.kt.")
        return 1
    print(f"The app's wordmark matches the website's ({len(web_paths)} paths).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
