#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Move the wording the owner pasted into the paste sheet into the file of the short duas of ours, byte for byte, and mark a row checked on the owner's word.

    uv run Code/Development/Duas/ours_import.py --new-sheet                         make the paste sheet in Scratch/Handoff from the template (never over an existing one)
    uv run Code/Development/Duas/ours_import.py [--dry-run]                         import the sheet: each block with a pasted wording becomes a draft row
    uv run Code/Development/Duas/ours_import.py --approve ID [ID ...] --owner-said "..." [--on 2026-11-06]
    uv run Code/Development/Duas/ours_import.py --kind adhan ...                    the same for the words of the adhan (2026-12-03)

The sheet has one block per dua. The lines of a block (the order is free, except that `arabic:` comes last), the owner pastes under `arabic:` only:

    # ---- subhanallah ----            the id between the dashes
    title: ...                        our name, in Latin letters
    meaning: ...                      our plain meaning
    virtue: ...                       our line on the worth (optional; it rests on the named hadith)
    count: 33                         a whole number, or none where the hadith names no number
    hadith: Muslim 2137               collection and number as on sunnah.com
    grading: ...                      optional
    link: https://sunnah.com/...      for the owner's check; not stored
    arabic:
    <the phrase as the named hadith gives it: one line, pasted, nothing else on it>

The wording is never typed, retyped or trimmed here: the line is stored exactly as the owner pasted it, and a space at its ends or a Latin letter in it is an error, not something to clean.
An import changes a row only when the sheet differs from the file; a row the owner had checked goes back to a draft and the report says so in capitals. A row is checked only by
--approve, with the owner's own words after --owner-said: an agent never approves a row on its own. The check stores the date and the SHA-256 of the wording (ours_file.py).
"""
import argparse
import copy
import datetime
import re
import sys
from dataclasses import dataclass, field
from pathlib import Path

import ours_file as of

HEADER = re.compile(r"# -{4} (\S+) -{4}")
FIELDS = ("title", "meaning", "virtue", "count", "hadith", "grading", "link")
REQUIRED = ("title", "meaning", "count", "hadith")


@dataclass
class Block:
    id: str
    line: int
    fields: dict[str, str] = field(default_factory=dict)
    arabic: list[str] = field(default_factory=list)


def parse_sheet(text: str) -> tuple[list[Block], list[str]]:
    """The blocks of the sheet and the lines that do not follow its form. Lines before the first block and lines that start with # are the sheet's own words."""
    blocks: list[Block] = []
    problems: list[str] = []
    current, in_arabic = None, False
    for number, line in enumerate(text.split("\n"), 1):
        header = HEADER.fullmatch(line.rstrip())
        if header:
            if not of.ID_SHAPE.fullmatch(header[1]):
                problems.append(f"Line {number} of the sheet: the id {header[1]!r} is not lower case words joined by dashes")
            current, in_arabic = Block(header[1], number), False
            blocks.append(current)
        elif current is None or line.startswith("#"):
            continue
        elif in_arabic:
            if line.strip():
                current.arabic.append(line)
        elif line.strip():
            key, colon, value = line.partition(":")
            key = key.strip()
            where = f"Line {number} of the sheet ({current.id})"
            if not colon or key not in FIELDS + ("arabic",):
                problems.append(f"{where} is not a field of the sheet: {line[:60]!r}. The fields are {', '.join(FIELDS)} and arabic")
            elif key == "arabic":
                if value.strip():
                    problems.append(f"{where}: put the Arabic on the line below \"arabic:\", so that nothing but the paste stands on its line")
                in_arabic = True
            elif key in current.fields:
                problems.append(f"{where} has the field {key} a second time")
            else:
                current.fields[key] = value.strip()
    return blocks, problems


def build_rows(blocks: list[Block]) -> tuple[list[dict], list[str], list[str]]:
    """The draft rows of the blocks that hold a wording, the ids still waiting for the owner's paste, and the problems of the blocks."""
    rows, waiting, problems = [], [], []
    seen: dict[str, int] = {}
    for block in blocks:
        where = f"Block {block.id} (line {block.line} of the sheet)"
        if block.id in seen:
            problems.append(f"{where} repeats the id of the block at line {seen[block.id]}")
            continue
        seen[block.id] = block.line
        missing = [key for key in REQUIRED if not block.fields.get(key)]
        count = block.fields.get("count", "")
        collection, _, number = block.fields.get("hadith", "").rpartition(" ")
        if missing:
            problems.append(f"{where} has no {', '.join(missing)}: fill it in the sheet")
        elif count != "none" and not (count.isdigit() and int(count) >= 1):
            problems.append(f"{where} has the count {count!r}: a whole number from 1, or none where the hadith names no number")
        elif not collection.strip() or not number:
            problems.append(f"{where} has the hadith {block.fields['hadith']!r}: write the collection and the number, like Muslim 2137")
        elif len(block.arabic) > 1:
            problems.append(f"{where} has {len(block.arabic)} lines under \"arabic:\": the first set holds one line each. A longer wording needs the form of the file extended on purpose, so ask first")
        elif not block.arabic:
            waiting.append(block.id)
        else:
            ours = {"title": block.fields["title"], "meaning": block.fields["meaning"]}
            if block.fields.get("virtue"):
                ours["virtue"] = block.fields["virtue"]
            if count != "none":
                ours["count"] = int(count)
            source = {"collection": collection.strip(), "number": number}
            if block.fields.get("grading"):
                source["grading"] = block.fields["grading"]
            rows.append({"id": block.id, "status": of.DRAFT, "ours": ours, "wording": {"arabic": block.arabic[0], "from": source, "supplied_by": "owner"}})
    return rows, waiting, problems


def content(row: dict) -> dict:
    """What the owner's check covers: the row without its state and without the marks of the check."""
    plain = copy.deepcopy(row)
    plain.pop("status", None)
    for key in ("checked_on", "checked_sha256"):
        plain["wording"].pop(key, None)
    return plain


def differences(old: dict, new: dict) -> list[str]:
    parts = [f"ours.{key}" for key in sorted(set(old["ours"]) | set(new["ours"])) if old["ours"].get(key) != new["ours"].get(key)]
    parts += [name for name, key in (("the wording", "arabic"), ("the hadith", "from")) if old["wording"].get(key) != new["wording"].get(key)]
    return parts


def merge(existing: dict | None, rows: list[dict], sheet_order: list[str]) -> tuple[dict, list[str]]:
    """The file with the rows of the sheet in it, in the order of the sheet, and the report of what changed."""
    data = copy.deepcopy(existing) if existing is not None else of.new_file()
    by_id = {row["id"]: row for row in data["duas"]}
    report = []
    for row in rows:
        old = by_id.get(row["id"])
        if old is None:
            report.append(f"added {row['id']} as a draft")
        elif content(old) != content(row):
            changed = ", ".join(differences(old, row))
            report.append(
                f"RESET TO DRAFT {row['id']}: {changed} changed after the owner's check, so the owner reads it again" if old["status"] == of.CHECKED else f"updated {row['id']} ({changed})"
            )
        else:
            continue
        # A copy, so that the file never shares its rows with the sheet's rows (a later approval would change both).
        by_id[row["id"]] = copy.deepcopy(row)
    order = [id_ for id_ in sheet_order if id_ in by_id] + [id_ for id_ in by_id if id_ not in sheet_order]
    data["duas"] = [by_id[id_] for id_ in order]
    return data, report


def approve(data: dict, ids: list[str], on: str) -> list[str]:
    rows = {row["id"]: row for row in data["duas"]}
    report = []
    for id_ in ids:
        row = rows.get(id_)
        if row is None:
            raise SystemExit(f"There is no {of.NOUN} {id_} in the file. The ids are: {', '.join(rows)}")
        problems = of.row_problems(row, release=False)
        if problems:
            raise SystemExit(f"The {of.NOUN} {id_} cannot be approved while it does not add up:\n  " + "\n  ".join(problems))
        if row["status"] == of.CHECKED:
            report.append(f"{id_} was checked on {row['wording']['checked_on']} already; not touched")
            continue
        row["status"] = of.CHECKED
        row["wording"]["checked_on"] = on
        row["wording"]["checked_sha256"] = of.fingerprint(row["wording"]["arabic"])
        report.append(f"{id_} is checked on {on}")
    return report


def make_sheet(path: Path) -> None:
    if path.exists():
        raise SystemExit(f"{path} exists already and may hold the owner's paste, so it is not overwritten. Move it away by hand if a fresh sheet is wanted")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(of.TEMPLATE.read_text(encoding="utf-8"), encoding="utf-8")
    print(f"Made {path}. The owner pastes the Arabic under each \"arabic:\" line (one line, nothing else on it), saves, and the import reads it.")


def finish(data: dict, report: list[str], dry_run: bool) -> None:
    problems = of.problems(data)
    if problems:
        print("\n".join(f"PROBLEM: {p}" for p in problems), file=sys.stderr)
        raise SystemExit(f"{len(problems)} problem(s): nothing was written. The file of ours stays as it was")
    print("\n".join(report) or "Nothing changed: the file already holds what the sheet holds.")
    if dry_run:
        print("Dry run: nothing was written.")
        return
    of.save(data)
    of.write_register(data)
    rows = data["duas"]
    print(f"Wrote {of.rel(of.OURS_FILE)} ({len(rows)} rows, {sum(r['status'] == of.CHECKED for r in rows)} checked) and the register page.")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--kind", default="short", choices=sorted(of.KINDS), help="which kind of ours: the short duas (default) or the words of the adhan")
    parser.add_argument("--sheet", type=Path, help="the paste sheet (default: the kind's own, in Scratch/Handoff)")
    parser.add_argument("--new-sheet", action="store_true", help="make the paste sheet from the template, never over an existing one")
    parser.add_argument("--dry-run", action="store_true", help="say what the import would do and write nothing")
    parser.add_argument("--approve", nargs="+", metavar="ID", help="mark these rows checked; only on the owner's word")
    parser.add_argument("--owner-said", help="with --approve: the owner's own words that say the rows are read and right")
    parser.add_argument("--on", default=datetime.date.today().isoformat(), help="with --approve: the date of the owner's check (default today)")
    args = parser.parse_args()
    of.select(args.kind)
    args.sheet = args.sheet or of.SHEET

    if args.new_sheet:
        make_sheet(args.sheet)
        return 0
    data = of.load()
    if args.approve:
        if not (args.owner_said or "").strip():
            parser.error('--approve needs --owner-said "<the owner\'s own words>": a row is checked on the owner\'s word, never on the agent\'s')
        if not of.DATE_SHAPE.fullmatch(args.on):
            parser.error(f"--on {args.on!r} is not a date like 2026-11-06")
        if data is None:
            raise SystemExit(f"There is no file of ours yet ({of.rel(of.OURS_FILE)}): import the sheet first")
        report = approve(data, args.approve, args.on)
        print(f"The owner said: {args.owner_said.strip()}")
        finish(data, report, args.dry_run)
        return 0

    if not args.sheet.is_file():
        raise SystemExit(f"The paste sheet {args.sheet} does not exist. Make it with --new-sheet; the owner pastes the Arabic under each \"arabic:\" line")
    blocks, problems = parse_sheet(args.sheet.read_text(encoding="utf-8"))
    rows, waiting, row_problems = build_rows(blocks)
    problems += row_problems
    if problems:
        print("\n".join(f"PROBLEM: {p}" for p in problems), file=sys.stderr)
        raise SystemExit(f"{len(problems)} problem(s) in the sheet: nothing was written")
    if waiting:
        print(f"Still waiting for the owner's paste ({len(waiting)}): {', '.join(waiting)}")
    if not rows:
        print("No block holds a pasted wording yet: nothing to import.")
        return 0
    data, report = merge(data, rows, [block.id for block in blocks])
    finish(data, report, args.dry_run)
    return 0


if __name__ == "__main__":
    sys.exit(main())
