#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Check everything that marks the short duas as ours, and print where they are (Project_Manag/Docs/Dua/Short_Duas/marking_Ours.md).

    uv run Code/Development/Duas/ours_check.py                    all checks, exit 1 with every problem named
    uv run Code/Development/Duas/ours_check.py --release          also refuse every draft (what a public build needs)
    uv run Code/Development/Duas/ours_check.py --write-register   write the register page from the file, then check
    uv run Code/Development/Duas/ours_check.py --list            print every place of ours
    uv run Code/Development/Duas/ours_check.py --kind adhan      the same for the words of the adhan (2026-12-03)

The checks: the data file is in its form and its rows hold the rules (ours_file.py), no id is also in the provider's file, the Kotlin files
in a folder named ours all begin with the marker and no other does, the register page equals the file, and no Arabic letter stands outside the
data file (the wording is pasted by the owner and lives only there; a doc, a test or code of ours names a phrase by its Latin name and its hadith).
"""
import argparse
import json
import os
import sys
from pathlib import Path

import ours_file as of

SCRIPTS = of.REPO / "Code/Development/Duas"
# Folders that hold no source of ours: build output, tools' caches, clones of other projects and disposable work.
SKIP_DIRS = {".git", ".gradle", ".kotlin", ".idea", "build", "Repos", "Scratch", "node_modules"}


def walk(suffix: str) -> list[Path]:
    found: list[Path] = []
    for root, dirs, files in os.walk(of.REPO):
        dirs[:] = sorted(d for d in dirs if d not in SKIP_DIRS)
        found += [Path(root) / name for name in sorted(files) if name.endswith(suffix)]
    return found


def ours_root(path: Path) -> Path | None:
    """The folder named ours that holds the file, or None when the file is not under one."""
    parts = path.relative_to(of.REPO).parts[:-1]
    return of.REPO.joinpath(*parts[: parts.index("ours") + 1]) if "ours" in parts else None


def is_test_code(path: Path) -> bool:
    return any(part.endswith("Test") for part in path.relative_to(of.REPO).parts)


def kotlin_problems() -> list[str]:
    out, roots = [], set()
    for path in walk(".kt"):
        marked = of.MARKER in path.read_text(encoding="utf-8").split("\n", 1)[0]
        root = ours_root(path)
        if root is not None and not marked:
            out.append(f'{of.rel(path)} is in a folder named ours but its first line does not say "{of.MARKER}": add the three header lines every file of ours begins with (see core/dua/ours/OwnDuasParser.kt)')
        elif root is None and marked:
            out.append(f'{of.rel(path)} says "{of.MARKER}" in its first line but is not in a folder named ours: move it into one, or take the marker out if it is not ours')
        if root is not None and not is_test_code(path):
            roots.add(root)
    out += [f"The folder {of.rel(root)} holds code of ours but has no readme.md: add the pointer (see core/dua/ours/readme.md)" for root in sorted(roots) if not (root / "readme.md").is_file()]
    return out


def arabic_problems() -> list[str]:
    scanned = sorted(of.DOCS.rglob("*.md")) + [p for p in walk(".kt") + walk(".md") if ours_root(p)] + sorted(SCRIPTS.glob("ours_*"))
    out = []
    for path in scanned:
        for number, line in enumerate(path.read_text(encoding="utf-8").split("\n"), 1):
            if of.arabic_chars(line):
                out.append(f"{of.rel(path)}:{number} holds Arabic characters. The wording lives only in {of.rel(of.OURS_FILE)}, pasted by the owner; elsewhere a phrase is named by its Latin name and its hadith number")
                break
    return out


def provider_problems(ours: dict | None, notes: list[str]) -> list[str]:
    if of.PROVIDER_FILE is None:
        return []
    if not of.PROVIDER_FILE.is_file():
        notes.append(f"SKIPPED the comparison with the provider's file: {of.PROVIDER_FILE} is not there (the held assets are beside this repository)")
        return []
    provider = json.loads(of.PROVIDER_FILE.read_text(encoding="utf-8"))
    out = []
    if "origin" in provider:
        out.append(f'The provider\'s file {of.PROVIDER_FILE} says "origin": it is the file of the provider, and "origin" belongs only to the file of ours')
    if ours is not None and isinstance(ours.get("duas"), list):
        clash = sorted({row.get("id") for row in ours["duas"] if isinstance(row, dict)} & {d.get("id") for d in provider.get("duas", [])})
        out += [f"The dua id {id_} is in the provider's file and in the file of ours: the load stops on it. Rename the one of ours" for id_ in clash]
        category = (ours.get("category") or {}).get("id")
        if category in {c.get("id") for c in provider.get("categories", [])}:
            out.append(f"The category id {category} is in the provider's file and in the file of ours: the load stops on it")
    return out


def register_problems(data: dict | None) -> list[str]:
    name = of.rel(of.REGISTER)
    if not of.REGISTER.is_file():
        return [f"{name} is missing: write it with --write-register"]
    if of.REGISTER.read_text(encoding="utf-8") != of.register_text(data):
        return [f"{name} differs from the file of ours: write it again with --write-register (the page is never edited by hand)"]
    return []


def listing(data: dict | None) -> None:
    rows = (data or {}).get("duas", [])
    state = f"{len(rows)} rows, {sum(r.get('status') == of.CHECKED for r in rows)} checked" if data else "not imported yet"
    print(f"Where the {of.PLURAL} of ours are\n  the data     {of.rel(of.OURS_FILE)}  ({state})\n  the register {of.rel(of.REGISTER)}")
    print("  code and tests of ours (folders named ours)")
    print("".join(f"    {of.rel(p)}\n" for p in walk(".kt") + walk(".md") if ours_root(p)), end="")
    print("  docs and scripts")
    print("".join(f"    {of.rel(p)}\n" for p in sorted(of.DOCS.rglob("*.md")) + sorted(SCRIPTS.glob("ours_*"))), end="")
    print(f"  the paste sheet {of.rel(of.SHEET)} ({'there' if of.SHEET.is_file() else 'not made yet: ours_import.py --new-sheet'})")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--release", action="store_true", help="also refuse every draft row")
    parser.add_argument("--write-register", action="store_true", help="write the register page from the file (only when the file is in order)")
    parser.add_argument("--list", action="store_true", help="print every place of ours and stop")
    parser.add_argument("--kind", default="short", choices=sorted(of.KINDS), help="which kind of ours: the short duas (default) or the words of the adhan")
    args = parser.parse_args()
    of.select(args.kind)

    data = of.load()
    if args.list:
        listing(data)
        return 0

    notes: list[str] = []
    problems = [] if data is None else of.problems(data, args.release)
    if data is None:
        notes.append(f"No {of.NOUN} has been imported yet ({of.rel(of.OURS_FILE)} does not exist): only the code, the docs and the register are checked")
    problems += provider_problems(data, notes)
    problems += kotlin_problems() + arabic_problems()
    if problems:
        notes.append("The register page is not compared while the file has problems")
    else:
        if args.write_register:
            of.write_register(data)
        problems += register_problems(data)

    for note in notes:
        print(note)
    for problem in problems:
        print(f"PROBLEM: {problem}")
    if problems:
        print(f"{len(problems)} problem(s). The {of.PLURAL} of ours are not in order.")
        return 1
    rows = (data or {}).get("duas", [])
    print(f"OK: {len(rows)} {of.PLURAL} of ours, {sum(r['status'] == of.CHECKED for r in rows)} checked" + (", no draft left" if args.release else ""))
    return 0


if __name__ == "__main__":
    sys.exit(main())
