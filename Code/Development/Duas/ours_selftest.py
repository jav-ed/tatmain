#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Prove that the scripts of the short duas of ours keep the rule the owner set: the wording is stored exactly as pasted and is checked only on the owner's word.

    uv run Code/Development/Duas/ours_selftest.py

Run it after any change to ours_file.py or ours_import.py. It touches no real file: it works on made-up rows in a temporary folder. The "Arabic" below is a few letters
and marks put together from code points, in alphabetical order. It is no word and no phrase, only something that the checks accept as Arabic.
"""
import copy
import hashlib
import sys
import tempfile
from pathlib import Path

import ours_file as of
import ours_import as imp

PLACEHOLDER = "".join(chr(code) for code in (0x0628, 0x064E, 0x062A, 0x0652, 0x062B))


def sheet(first_arabic: str = "", second_arabic: str = "") -> str:
    return f"""# words before the first block belong to the sheet
# ---- first ----
title: First
meaning: Plain words.
virtue: A line.
count: 33
hadith: A Book 7
arabic:
{first_arabic}
# ---- second ----
title: Second
meaning: More plain words.
count: none
hadith: A Book 8
arabic:
{second_arabic}
"""


def rows_of(text: str) -> tuple[list[dict], list[str]]:
    blocks, problems = imp.parse_sheet(text)
    rows, waiting, bad = imp.build_rows(blocks)
    expect(not problems and not bad, f"the sheet should read without problems: {problems + bad}")
    return rows, waiting


def expect(condition: bool, message: str) -> None:
    if not condition:
        raise AssertionError(message)


def mentions(problems: list[str], part: str) -> bool:
    return any(part in problem for problem in problems)


def test_template_reads_and_waits() -> None:
    blocks, problems = imp.parse_sheet(of.TEMPLATE.read_text(encoding="utf-8"))
    rows, waiting, bad = imp.build_rows(blocks)
    expect(not problems and not bad and not rows, f"the template must read without problems and hold no wording: {problems + bad}")
    expect(len(waiting) == len(blocks) >= 1, "every block of the template must wait for the owner's paste")


def test_wording_is_stored_exactly_as_pasted() -> None:
    rows, waiting = rows_of(sheet(PLACEHOLDER))
    expect(waiting == ["second"], f"the empty block must wait, got {waiting}")
    data, report = imp.merge(None, rows, ["first", "second"])
    expect(report == ["added first as a draft"], f"unexpected report {report}")
    expect(not of.problems(data), f"a clean draft must pass: {of.problems(data)}")
    with tempfile.TemporaryDirectory() as folder:
        path = Path(folder) / "short_duas.json"
        of.save(data, path)
        expect(PLACEHOLDER in path.read_text(encoding="utf-8"), "the wording must stand in the file as letters, not as escapes")
        expect(of.load(path)["duas"][0]["wording"]["arabic"] == PLACEHOLDER, "the wording must come back exactly as it went in")
    expect(of.fingerprint(PLACEHOLDER) == hashlib.sha256(PLACEHOLDER.encode("utf-8")).hexdigest(), "the fingerprint is the SHA-256 of the UTF-8 bytes")


def test_a_wording_that_is_not_a_clean_paste_is_refused() -> None:
    for pasted, part in ((PLACEHOLDER + " ", "starts or ends with a space"), (PLACEHOLDER + "x", "Latin letters"), ("x y", "no Arabic letters")):
        rows, _ = rows_of(sheet(pasted))
        data, _ = imp.merge(None, rows, ["first"])
        expect(mentions(of.problems(data), part), f"a paste {pasted!r} must be refused with a word about \"{part}\", got {of.problems(data)}")
    _, _, bad = imp.build_rows(imp.parse_sheet(sheet(PLACEHOLDER, PLACEHOLDER + "\n" + PLACEHOLDER))[0])
    expect(mentions(bad, "2 lines"), f"two lines of Arabic in one block must be refused, got {bad}")
    _, problems = imp.parse_sheet(sheet().replace("arabic:\n", f"arabic: {PLACEHOLDER}\n", 1))
    expect(mentions(problems, "line below"), f"the paste on the line of \"arabic:\" must be refused, got {problems}")


def test_a_row_is_checked_only_by_approval_and_a_changed_wording_undoes_it() -> None:
    rows, _ = rows_of(sheet(PLACEHOLDER, PLACEHOLDER + chr(0x0651)))
    data, _ = imp.merge(None, rows, ["first", "second"])
    expect(mentions(of.problems(data, release=True), "still a draft"), "a public build must refuse a draft")
    imp.approve(data, ["first", "second"], "2026-11-06")
    expect(not of.problems(data, release=True), f"checked rows must pass the public gate: {of.problems(data, release=True)}")

    again, report = imp.merge(data, rows, ["first", "second"])
    expect(not report and again == data, f"importing the same sheet again must change nothing, got {report}")

    changed = copy.deepcopy(rows)
    changed[0]["wording"]["arabic"] += chr(0x064E)
    reset, report = imp.merge(data, changed, ["first", "second"])
    expect(any(line.startswith("RESET TO DRAFT first") for line in report), f"a changed wording of a checked row must reset it loudly, got {report}")
    expect(reset["duas"][0]["status"] == of.DRAFT and "checked_sha256" not in reset["duas"][0]["wording"], "the reset row must lose the marks of the check")
    expect(reset["duas"][1]["status"] == of.CHECKED, "the other row stays checked")

    tampered = copy.deepcopy(data)
    tampered["duas"][0]["wording"]["arabic"] += chr(0x064E)
    expect(mentions(of.problems(tampered), "changed after the owner's check"), "a wording changed by hand after the check must be found")


def test_register_follows_the_file() -> None:
    rows, _ = rows_of(sheet(PLACEHOLDER))
    data, _ = imp.merge(None, rows, ["first"])
    text = of.register_text(data)
    expect("| first | First | draft | A Book 7 | not yet |" in text, f"the register row is missing in:\n{text}")
    expect("No short dua has been imported yet" in of.register_text(None), "the register of no file must say so")


def main() -> int:
    tests = [value for name, value in sorted(globals().items()) if name.startswith("test_")]
    for test in tests:
        test()
        print(f"ok  {test.__name__}")
    print(f"OK: {len(tests)} checks of the scripts of the short duas of ours")
    return 0


if __name__ == "__main__":
    sys.exit(main())
