# /// script
# requires-python = ">=3.11"
# ///
"""Translate many sentences at once: write what a language still lacks into one sheet, fill the sheet, bring it back into the word files.

    uv run Code/Development/Languages/translate.py sheet tr                 everything Turkish lacks
    uv run Code/Development/Languages/translate.py sheet tr prayer/times    one file or folder
    uv run Code/Development/Languages/translate.py fill tr                  reads the sheet back; an empty line stays missing and shows English
    uv run Code/Development/Languages/translate.py count                    how far every language is

The sheet is Scratch/Languages/<tag>.sheet. A sentence is replaced only by a line that is filled in, so the sheet can be brought back as often as wanted, in parts too.
"""
import json, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
WORDS = ROOT / "shared/src/commonMain/words"
NAME = re.compile(r"\{([a-z][A-Za-z]*)\}")


def languages() -> dict[str, dict]:
    return {row["tag"]: row for row in json.loads((WORDS / "languages.json").read_text("utf-8"))}


def read(tag: str) -> dict[str, dict]:
    """The word files of a language by their path without ending: {"prayer/times": {key: sentence}}."""
    folder = WORDS / tag
    return {p.relative_to(folder).with_suffix("").as_posix(): json.loads(p.read_text("utf-8")) for p in sorted(folder.rglob("*.json"))}


def sheet_of(tag: str) -> Path:
    known = languages()
    if tag == "en" or tag not in known: sys.exit(f"'{tag}' is not a language to translate into. Known: {', '.join(t for t in known if t != 'en')}. A new one starts with its row in {WORDS / 'languages.json'}")
    return ROOT / f"Scratch/Languages/{tag}.sheet"


def write_sheet(tag: str, wanted: str) -> None:
    english, there, target = read("en"), read(tag), sheet_of(tag)
    areas = [a for a in english if not wanted or a == wanted or a.startswith(wanted + "/")]
    if not areas: sys.exit(f"No word file or folder '{wanted}'. There are: {', '.join(english)}")
    lines, count = [], 0
    for area in areas:
        for key, text in english[area].items():
            if key.startswith("//") or key in there.get(area, {}): continue
            count += 1
            lines.append(f"[{area}.{key}]")
            if note := english[area].get(f"// {key}"): lines.append(f"// {note}")
            for form, words in (text.items() if isinstance(text, dict) else [("", text)]):
                label = f" {form}" if form else ""
                lines += [f"en{label}: {words.replace(chr(10), chr(92) + 'n')}", f"{tag}{label}: "]
            lines.append("")
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text("\n".join(lines), "utf-8")
    print(f"{count} sentences to translate in {target.relative_to(ROOT)}")


def fill(tag: str) -> None:
    source = sheet_of(tag)
    if not source.exists(): sys.exit(f"{source} does not exist. Write it first: translate.py sheet {tag}")
    english, there = read("en"), read(tag)
    found: dict[str, dict[str, str]] = {}
    place = ""
    for number, line in enumerate(source.read_text("utf-8").splitlines(), 1):
        if m := re.fullmatch(r"\[([\w/]+\.\w+)\]", line.strip()): place = m[1]
        elif m := re.match(rf"{tag}(?: (\w+))?:(.*)", line):
            if not place: sys.exit(f"{source}:{number}: a translation stands before the first [file.key]")
            if words := m[2].strip(): found.setdefault(place, {})[m[1] or ""] = words.replace("\\n", "\n")
        elif line.strip() and not line.startswith(("en:", "en ", "//")): sys.exit(f"{source}:{number}: neither [file.key], a note, English nor '{tag}:': {line[:80]}")
    faults, changed = [], set()
    for place, forms in found.items():
        area, key = place.split(".")
        text = english.get(area, {}).get(key)
        if text is None: faults.append(f"{place}: English does not have it"); continue
        if isinstance(text, dict) == ("" in forms): faults.append(f"{place}: counted in one language and not in the other"); continue
        names = {n for form in (text.values() if isinstance(text, dict) else [text]) for n in NAME.findall(form)} - {"count"}
        said = {n for form in forms.values() for n in NAME.findall(form)} - {"count"}
        if names != said: faults.append(f"{place}: names in braces are {sorted(names)} in English and {sorted(said)} here"); continue
        there.setdefault(area, {})[key] = forms if isinstance(text, dict) else forms[""]
        changed.add(area)
    if faults: sys.exit("Nothing was written. Correct the sheet first:\n  " + "\n  ".join(faults))
    for area in changed:
        ordered = {key: there[area][key] for key in english[area] if key in there[area]}
        lost = set(there[area]) - set(ordered)
        if lost: sys.exit(f"{tag}/{area}.json has sentences English lacks: {', '.join(sorted(lost))}")
        path = WORDS / tag / f"{area}.json"
        path.parent.mkdir(parents=True, exist_ok=True)
        rows = [f"  {json.dumps(key)}: {json.dumps(value, ensure_ascii=False)}" for key, value in ordered.items()]   # one line per sentence, as in every word file
        path.write_text("{\n" + ",\n".join(rows) + "\n}\n", "utf-8")
    print(f"{len(found)} sentences in {len(changed)} files of words/{tag}. The build checks them again.")


def count() -> None:
    keys = {(a, k) for a, words in read("en").items() for k in words if not k.startswith("//")}
    for tag, row in languages().items():
        have = {(a, k) for a, words in read(tag).items() for k in words}
        print(f"{row['name']}: {len(keys & have)} of {len(keys)}")


match sys.argv[1:]:
    case ["sheet", tag]: write_sheet(tag, "")
    case ["sheet", tag, wanted]: write_sheet(tag, wanted.strip("/").removesuffix(".json"))
    case ["fill", tag]: fill(tag)
    case ["count"]: count()
    case _: sys.exit(__doc__)
