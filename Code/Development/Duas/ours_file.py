"""What the scripts about the short duas of ours share: where the file is, the shape of its rows and the rules a row must hold.

Not run by itself: ours_check.py, ours_import.py and ours_selftest.py import it (Project_Manag/Docs/Dua/Short_Duas/marking_Ours.md). The rules are the ones of OwnDuaRules.kt and OwnDuasParser.kt in the
app, which stop a bad file when it is loaded; these scripts stop it before it is committed, and add what the app does not check on every platform: the fingerprint of a checked wording. The wording
is never typed here. This module only moves what the owner pasted, and the fingerprint (SHA-256 of its UTF-8 bytes) shows when it changed after the owner's check.
"""
import collections
import hashlib
import json
import re
import unicodedata
from pathlib import Path

REPO = Path(__file__).resolve().parents[3]
OURS_FILE = REPO / "shared/src/commonMain/composeResources/files/dua/short_duas.json"
# The held assets live beside this repository (the same rule as dua_facts.py in this folder).
PROVIDER_FILE = REPO.parent / "02_Quran_Resources" / "Duas" / "duas.json"
REGISTER = REPO / "Project_Manag/Docs/Dua/Short_Duas/register.md"
SHEET = REPO / "Scratch/Handoff/short_duas_wording.txt"
MARKER = "ORIGIN: ours"
VERSION = 1
CATEGORY = {"id": "short", "title": "Short duas"}
NOTICE = (
    "Our own choice and words. The wording of each row is the phrase as the hadith named in the row gives it, pasted by the owner; an agent never types or changes it. "
    "Numbers are those of sunnah.com. Rules: Project_Manag/Docs/Dua/Short_Duas/marking_Ours.md"
)
DRAFT, CHECKED = "draft", "checked"
# Who supplied a wording: the owner's paste, or (the words of the adhan only, owner 2026-12-03) a script that cut it from a named published text (adhan_source.py).
OWNER, SOURCE = "owner", "source"

# Two kinds of ours keep these rules (owner, 2026-12-03: the words of the adhan come in like the duas and are checked on the owner's word; their Arabic is imported from
# a published text by adhan_source.py rather than pasted). Each kind
# has its own data file, register page, paste sheet and template; the scripts take --kind and the short duas stay the default. select() sets the names below for the kind.
HERE = Path(__file__).resolve().parent
KINDS = {
    "short": {
        "file": OURS_FILE, "register": REGISTER, "sheet": SHEET, "template": HERE / "ours_sheet_template.txt", "category": CATEGORY, "notice": NOTICE,
        "noun": "short dua", "plural": "short duas", "provider": PROVIDER_FILE, "docs": REPO / "Project_Manag/Docs/Dua/Short_Duas",
        "title": "Short duas",
        "rules": "One row for each dua of ours: the hadith its wording comes from and the state of the owner's check. What the file is and why it is kept apart from a provider's: [marking ours](marking_Ours.md).",
    },
    "adhan": {
        "file": REPO / "shared/src/commonMain/composeResources/files/adhan/adhan_words.json",
        "register": REPO / "Project_Manag/Docs/Azan/Adhan/Words/register.md",
        "sheet": REPO / "Scratch/Handoff/adhan_words_wording.txt",
        "template": HERE / "ours_sheet_template_adhan.txt",
        "category": {"id": "adhan", "title": "The adhan"},
        "notice": (
            "Our own transliteration and meaning beside the words of the adhan. The Arabic of each phrase is cut by script, word by word, from the published text of the hadith "
            "named in the row (wording.from.text); an agent never types or changes it. Numbers are those of sunnah.com. Rules: Project_Manag/Docs/Azan/Adhan/Words/linker_Words.md"
        ),
        "noun": "phrase of the adhan", "plural": "phrases of the adhan", "provider": None, "docs": REPO / "Project_Manag/Docs/Azan/Adhan/Words",
        "title": "Words of the adhan",
        "rules": "One row for each phrase of the adhan: the hadith its Arabic comes from and the state of the owner's check. What the file is and its rules: [the words of the adhan](linker_Words.md).",
    },
}
KIND = "short"
NOUN, PLURAL, TEMPLATE, DOCS, TITLE, RULES = "short dua", "short duas", HERE / "ours_sheet_template.txt", KINDS["short"]["docs"], "Short duas", KINDS["short"]["rules"]


def select(kind: str) -> None:
    """Point every name of this module at one kind of ours. An unknown kind stops: nothing is guessed."""
    global KIND, OURS_FILE, REGISTER, SHEET, TEMPLATE, CATEGORY, NOTICE, NOUN, PLURAL, PROVIDER_FILE, DOCS, TITLE, RULES
    if kind not in KINDS:
        raise SystemExit(f"There is no kind of ours called {kind!r}; the kinds are {', '.join(KINDS)}")
    k = KINDS[kind]
    KIND = kind
    OURS_FILE, REGISTER, SHEET, TEMPLATE, CATEGORY, NOTICE = k["file"], k["register"], k["sheet"], k["template"], k["category"], k["notice"]
    NOUN, PLURAL, PROVIDER_FILE, DOCS, TITLE, RULES = k["noun"], k["plural"], k["provider"], k["docs"], k["title"], k["rules"]

ID_SHAPE = re.compile(r"[a-z0-9]+(-[a-z0-9]+)*")
DATE_SHAPE = re.compile(r"(\d{4})-(\d{2})-(\d{2})")
FINGERPRINT_SHAPE = re.compile(r"[0-9a-f]{64}")
# The Arabic blocks of Unicode as code point ranges, so that no Arabic letter is typed into this file (the guard in ours_check.py finds any that is).
ARABIC_BLOCKS = ((0x0600, 0x06FF), (0x0750, 0x077F), (0x08A0, 0x08FF), (0xFB50, 0xFDFF), (0xFE70, 0xFEFC))

# The form is strict like the reader in the app: a field it does not know is a mistake, not a comment.
TOP_KEYS = {"version", "origin", "notice", "category", "duas"}
ROW_KEYS = {"id", "status", "ours", "wording"}
OURS_KEYS = {"title", "meaning", "virtue", "count"}
WORDING_KEYS = {"arabic", "from", "supplied_by", "checked_on", "checked_sha256"}
# text and words: the published text a script cut the wording from, and the word positions of the cut (SOURCE rows only).
FROM_KEYS = {"collection", "number", "grading", "text", "words"}


def rel(path: Path, root: Path = REPO) -> str:
    try:
        return str(path.relative_to(root))
    except ValueError:
        return str(path)


def arabic_chars(text: str) -> list[str]:
    """The characters of the text that lie in an Arabic block of Unicode: letters, marks and digits alike."""
    return [ch for ch in text if any(first <= ord(ch) <= last for first, last in ARABIC_BLOCKS)]


def fingerprint(arabic: str) -> str:
    """The checked wording is exactly these letters; a retype, or a tool that normalises the text, gives another fingerprint."""
    return hashlib.sha256(arabic.encode("utf-8")).hexdigest()


def load(path: Path | None = None) -> dict | None:
    path = path or OURS_FILE
    """The file of ours, or None while nothing has been imported yet. A file that is not JSON stops here: nothing is guessed."""
    if not path.is_file():
        return None
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except json.JSONDecodeError as error:
        raise SystemExit(f"{path} is not JSON ({error}). Restore it from git; the wording in it is the owner's paste and is never rewritten by hand.")


def save(data: dict, path: Path | None = None) -> None:
    path = path or OURS_FILE
    path.parent.mkdir(parents=True, exist_ok=True)
    # ensure_ascii=False keeps the Arabic as the letters the owner pasted and never as escapes; nothing is normalised anywhere.
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def new_file() -> dict:
    return {"version": VERSION, "origin": "ours", "notice": NOTICE, "category": dict(CATEGORY), "duas": []}


def paste_problems(text: str) -> list[str]:
    """What is wrong with a pasted wording as a piece of text, as endings of a sentence that starts with the name of the row."""
    out = []
    if text != text.strip():
        out.append("starts or ends with a space: remove it in the sheet (the app keeps the wording exactly as it is pasted)")
    if text and "Cf" in (unicodedata.category(text[0]), unicodedata.category(text[-1])):
        out.append("starts or ends with an invisible mark that a copy from a page can bring along: remove it in the sheet")
    if re.search(r"[A-Za-z]", text):
        out.append("has Latin letters in it: did the paste bring a translation, a number or a page title along? Paste the Arabic of the phrase only")
    if not arabic_chars(text):
        out.append("has no Arabic letters in it")
    return out


def _unknown(out: list[str], name: str, where: str, block: dict, allowed: set[str]) -> None:
    extra = sorted(set(block) - allowed)
    if extra:
        out.append(f"{name} has the fields {extra} in {where}, which the form of the file does not know (it has {sorted(allowed)})")


def row_problems(row: object, release: bool) -> list[str]:
    if not isinstance(row, dict):
        return [f"A row of the file is not an object: {row!r}"]
    id_ = row.get("id")
    if not isinstance(id_, str) or not ID_SHAPE.fullmatch(id_):
        return [f"A row has the id {id_!r}, which is not lower case words joined by dashes"]
    name = f"The {NOUN} {id_}"
    out: list[str] = []
    _unknown(out, name, "the row", row, ROW_KEYS)
    status = row.get("status")
    if status not in (DRAFT, CHECKED):
        out.append(f'{name} has the status {status!r}: it is "{DRAFT}" or "{CHECKED}"')
    ours, wording = row.get("ours"), row.get("wording")
    if not isinstance(ours, dict):
        out.append(f'{name} has no "ours" block: its title, its plain meaning, its line on the worth and its count')
        ours = {}
    if not isinstance(wording, dict):
        out.append(f'{name} has no "wording" block: the Arabic as the hadith gives it, which hadith, who supplied it')
        wording = {}
    _unknown(out, name, "ours", ours, OURS_KEYS)
    _unknown(out, name, "wording", wording, WORDING_KEYS)

    if not str(ours.get("title") or "").strip():
        out.append(f"{name} has no title (ours.title)")
    if not str(ours.get("meaning") or "").strip():
        out.append(f"{name} has no plain meaning (ours.meaning): the reader needs it beside the Arabic")
    virtue = ours.get("virtue")
    if virtue is not None and not str(virtue).strip():
        out.append(f"{name} has an empty line on its worth (ours.virtue): leave it out or write it")
    count = ours.get("count")
    if count is not None and (not isinstance(count, int) or isinstance(count, bool) or count < 1):
        out.append(f"{name} is said {count!r} times (ours.count): a whole number from 1, or null where the hadith names none")

    arabic = wording.get("arabic")
    if not isinstance(arabic, str) or not arabic.strip():
        out.append(f"{name} has no Arabic wording (wording.arabic): the owner pastes it, an agent never types it")
    else:
        out.extend(f"The wording of {id_} {problem}" for problem in paste_problems(arabic))
    source = wording.get("from")
    if not isinstance(source, dict) or not source.get("collection") or not source.get("number"):
        out.append(f"The wording of the {NOUN} {id_} does not say which hadith it comes from (wording.from needs a collection and a number)")
    else:
        _unknown(out, name, "wording.from", source, FROM_KEYS)
    supplied = wording.get("supplied_by")
    if supplied == SOURCE and KIND != "adhan":
        out.append(f"The wording of the {NOUN} {id_} says a script cut it from a source: only the words of the adhan come in that way, a dua's wording is pasted by the owner")
    elif supplied == SOURCE and not (isinstance(source, dict) and source.get("text") and source.get("words")):
        out.append(f"The wording of the {NOUN} {id_} was cut from a source but does not name it: wording.from needs the text and the word positions")
    elif supplied not in (OWNER, SOURCE):
        out.append(f"The wording of the {NOUN} {id_} says it was supplied by {supplied!r}: the owner pastes it, or a script cuts it from a named text; an agent never types it")

    checked_on, sha = wording.get("checked_on"), wording.get("checked_sha256")
    if sha is not None and not FINGERPRINT_SHAPE.fullmatch(str(sha)):
        out.append(f"{name} has a fingerprint that is not 64 lower case hex digits")
    if status == DRAFT:
        if checked_on is not None or sha is not None:
            out.append(f"{name} is a draft but carries the date or the fingerprint of a check: a draft has neither, a row the owner checked is \"{CHECKED}\"")
        if release:
            out.append(f"{name} is still a draft, and a public build holds only checked rows. The owner reads its wording and its lines, then marks it checked: ours_import.py --approve {id_}")
    elif status == CHECKED:
        match = DATE_SHAPE.fullmatch(str(checked_on)) if checked_on else None
        if match is None or not (1 <= int(match[2]) <= 12 and 1 <= int(match[3]) <= 31):
            out.append(f"{name} is checked but has no date of the owner's check, written 2026-11-06 (wording.checked_on is {checked_on!r})")
        if sha is None:
            out.append(f"{name} is checked but has no fingerprint (wording.checked_sha256): a row is checked only through ours_import.py --approve {id_}")
        elif isinstance(arabic, str) and sha != fingerprint(arabic):
            out.append(
                f"The wording of {id_} changed after the owner's check (the approved fingerprint starts {str(sha)[:12]}, the wording in the file has {fingerprint(arabic)[:12]}). "
                "Only the owner's paste may change a wording: import the sheet again, which makes the row a draft, and approve it after the owner has read it"
            )
    return out


def problems(data: object, release: bool = False) -> list[str]:
    """Every way the file of ours does not add up, as sentences that name the row and the way out. Empty when it is in order."""
    if not isinstance(data, dict):
        return ["The file of ours is not a JSON object"]
    out: list[str] = []
    _unknown(out, "The file", "its top level", data, TOP_KEYS)
    if data.get("version") != VERSION:
        out.append(f"The file is version {data.get('version')!r}, these scripts and the app read version {VERSION}")
    if data.get("origin") != "ours":
        out.append(f'The file says its origin is {data.get("origin")!r}: the file of ours says "origin": "ours"')
    if not str(data.get("notice") or "").strip():
        out.append("The file has no notice: the notice says whose choice the words are and who may change them")
    category = data.get("category")
    if not isinstance(category, dict) or not category.get("id") or not category.get("title"):
        out.append("The file has no category with an id and a title")
    rows = data.get("duas")
    if not isinstance(rows, list) or not rows:
        return out + [f"The file has no {NOUN}"]
    ids = collections.Counter(row.get("id") for row in rows if isinstance(row, dict))
    out.extend(f"The {NOUN} id {id_} is used {count} times in the file" for id_, count in ids.items() if count > 1)
    for row in rows:
        out.extend(row_problems(row, release))
    return out


def register_text(data: dict | None) -> str:
    """The register page, written from the file and never by hand: the script that checks it fails when the page and the file differ."""
    head = (
        f"# {TITLE}: the register\n\n"
        f"*Written by `Code/Development/Duas/ours_check.py{'' if KIND == 'short' else ' --kind ' + KIND} --write-register` from the file of ours and never by hand: the script fails when this page and the file differ. "
        f"{RULES}*\n\n"
        f"The file: `{rel(OURS_FILE)}`.\n\n"
    )
    if data is None:
        return head + f"No {NOUN} has been imported yet: the file does not exist. The owner pastes the Arabic into the sheet and `ours_import.py` writes the rows as drafts.\n"
    lines = ["| Id | Phrase | Status | The wording comes from | Checked on |", "| --- | --- | --- | --- | --- |"]
    for row in data["duas"]:
        source = row["wording"]["from"]
        lines.append(f"| {row['id']} | {row['ours']['title']} | {row['status']} | {source['collection']} {source['number']} | {row['wording'].get('checked_on') or 'not yet'} |")
    return head + "\n".join(lines) + "\n"


def write_register(data: dict | None, path: Path | None = None) -> None:
    path = path or REGISTER
    path.write_text(register_text(data), encoding="utf-8")
