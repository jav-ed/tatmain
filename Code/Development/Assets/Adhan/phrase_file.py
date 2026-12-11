# /// script
# requires-python = ">=3.11"
# ///
"""Move the phrase times that phrase_times.py measured into the app's file, and mark a voice checked on the owner's word.

    uv run Code/Development/Assets/Adhan/phrase_file.py --write [--dry-run]
    uv run Code/Development/Assets/Adhan/phrase_file.py --approve adam-synagda [...] --owner-said "..." [--on 2026-12-03]

The app's file (shared/src/commonMain/composeResources/files/adhan/phrase_times.json) holds the voices whose cut is plausible, each as a
draft until the owner has heard it (owner, 2026-12-03: until then the adhan screen shows the whole adhan as a quiet list). A doubtful cut,
a voice with no times and an Islamweb candidate (not ours to use before Islamweb's yes) never go in. A checked voice stays checked only
while its times stay the same: new times make it a draft again. Times count from the start of the file, not from where the app starts playing it.
"""
import argparse
import datetime
import json
import re
from pathlib import Path

REPO = Path(__file__).resolve().parents[4]
MEASURED = REPO / "Scratch/Audit/Adhan_Phrases/times.json"
APP_FILE = REPO / "shared/src/commonMain/composeResources/files/adhan/phrase_times.json"
WORDS = REPO / "shared/src/commonMain/composeResources/files/adhan/adhan_words.json"
NOTICE = ("Our own measure: when each phrase of the adhan begins and ends in each voice, cut at the muezzin's breaths by "
          "Code/Development/Assets/Adhan/phrase_times.py. Milliseconds from the start of the file. A voice is a draft until the owner has heard it. "
          "Rules: Project_Manag/Docs/Azan/Adhan/Words/linker_Words.md")
DATE = re.compile(r"\d{4}-\d{2}-\d{2}")


def load(path):
    if not path.is_file():
        return None
    return json.loads(path.read_text(encoding="utf-8"))


def phrase_ids():
    words = load(WORDS)
    if words is None:
        raise SystemExit(f"{WORDS} is missing: the phrases are named by its ids. Import the words first (Code/Development/Duas/adhan_source.py)")
    return {row["id"] for row in words["duas"]}


def check(data):
    """Every way the file does not add up; empty when it is in order."""
    known, out = phrase_ids(), []
    for voice, entry in data["voices"].items():
        last = -1
        for p in entry["phrases"]:
            if p["phrase"] not in known:
                out.append(f"{voice}: the phrase {p['phrase']!r} is not one of the words of the adhan ({sorted(known)})")
            if not (last <= p["start_ms"] < p["end_ms"]):
                out.append(f"{voice}: the phrase at {p['start_ms']} ms does not follow the one before it or ends before it begins")
            last = p["end_ms"]
        if entry["status"] == "checked" and not DATE.fullmatch(str(entry.get("checked_on"))):
            out.append(f"{voice} is checked but has no date of the owner's check")
        if entry["status"] == "draft" and "checked_on" in entry:
            out.append(f"{voice} is a draft but carries the date of a check")
    return out


def write(dry_run):
    measured = load(MEASURED)
    if measured is None:
        raise SystemExit(f"{MEASURED} is missing: run phrase_times.py first")
    old = (load(APP_FILE) or {}).get("voices", {})
    voices, report = {}, []
    for voice, entry in measured.items():
        if entry["doubtful"] or voice.startswith("islamweb-"):
            report.append(f"left out {voice} ({'doubtful' if entry['doubtful'] else 'Islamweb, not ours to use yet'})")
            continue
        phrases = [{"phrase": p["phrase"], "start_ms": p["start_ms"], "end_ms": p["end_ms"]} for p in entry["phrases"]]
        before = old.get(voice)
        if before and before["phrases"] == phrases:
            voices[voice] = before
            continue
        voices[voice] = {"status": "draft", "phrases": phrases}
        report.append(("RESET TO DRAFT " if before and before["status"] == "checked" else "draft ") + voice)
    data = {"version": 1, "origin": "ours", "notice": NOTICE, "voices": voices}
    finish(data, report, dry_run)


def approve(ids, said, on, dry_run):
    data = load(APP_FILE)
    if data is None:
        raise SystemExit(f"{APP_FILE} is missing: --write first")
    report = []
    for voice in ids:
        if voice not in data["voices"]:
            raise SystemExit(f"There is no voice {voice} in the file. The voices are: {', '.join(data['voices'])}")
        data["voices"][voice].update(status="checked", checked_on=on)
        report.append(f"{voice} is checked on {on}")
    print(f"The owner said: {said}")
    finish(data, report, dry_run)


def finish(data, report, dry_run):
    problems = check(data)
    if problems:
        raise SystemExit("Nothing was written:\n  " + "\n  ".join(problems))
    print("\n".join(report) or "Nothing changed.")
    if dry_run:
        print("Dry run: nothing was written.")
        return
    APP_FILE.write_text(json.dumps(data, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    entries = data["voices"].values()
    print(f"Wrote {APP_FILE.relative_to(REPO)}: {len(data['voices'])} voices, {sum(e['status'] == 'checked' for e in entries)} checked")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--write", action="store_true", help="move the measured times into the app's file")
    parser.add_argument("--approve", nargs="+", metavar="VOICE", help="mark these voices checked; only on the owner's word")
    parser.add_argument("--owner-said", help="with --approve: the owner's own words that say the phrases are right")
    parser.add_argument("--on", default=datetime.date.today().isoformat())
    parser.add_argument("--dry-run", action="store_true")
    args = parser.parse_args()
    if args.approve:
        if not (args.owner_said or "").strip():
            parser.error('--approve needs --owner-said "<the owner\'s own words>"')
        approve(args.approve, args.owner_said.strip(), args.on, args.dry_run)
    elif args.write:
        write(args.dry_run)
    else:
        parser.error("say --write or --approve")


if __name__ == "__main__":
    main()
