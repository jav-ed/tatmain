# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""List the reciters of QUD and of MP3Quran side by side: in both, only at QUD (and where that recording lies), only at MP3Quran.

Two reciters are the same when QUD names a recording of that MP3Quran reciter by its address, or when their Arabic names are
the same after spelling differences are set aside. A close name is listed as "maybe the same", for a person to look at.

The list is written to Scratch only: QUD's catalogue is under its license and no list made from it goes into git.

    uv run Code/Development/Assets/Reciters/Qud/list_reciters.py --folder Scratch/Audit/Qud/Zip --out Scratch/Audit/Qud/reciters.md

The folder holds QUD's `catalog.json` and MP3Quran's reciters in Arabic and English (`mp3quran_ar.json`, `mp3quran_eng.json`),
see Quran_Resources, Project_Manag/Docs/External/Providers/qud_Technologies.md, "How to get it".
"""
import argparse
import json
import re
from collections import Counter, defaultdict
from difflib import SequenceMatcher
from pathlib import Path
from urllib.parse import urlparse

CLOSE = 0.78


def plain(name):
    """The name without marks, hamza forms, the article and spaces, so that two spellings of one name meet."""
    name = re.sub(r"[ً-ْٰـ]", "", name or "")
    name = re.sub(r"[إأآٱ]", "ا", name).replace("ى", "ي").replace("ة", "ه").replace("ؤ", "و").replace("ئ", "ي").replace("ی", "ي").replace("ک", "ك")
    name = re.sub(r"عبد\s*ال", "عبد", name)
    words = [re.sub(r"^ال(?=.{3})", "", word) for word in name.split() if word not in ("بن", "ابن", "الشيخ", "شيخ")]
    return "".join(words)


def folder(address):
    """The reciter's own folder at MP3Quran, for example raad-kurdi; None for another host."""
    parsed = urlparse(address)
    if parsed.netloc != "cdn.mp3quran.net":
        return None
    parts = parsed.path.strip("/").split("/")
    return parts[1] if parts[0] == "audio" else parts[2] if parts[1:2] == ["audio"] else None


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--folder", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    if "Scratch" not in args.out.resolve().parts:
        parser.error("--out must lie in Scratch: a list made from QUD's catalogue stays out of git")

    qud = defaultdict(list)
    for recitation in json.loads((args.folder / "catalog.json").read_text())["recitations"]:
        qud[recitation["reciter_id"]].append(recitation)
    english = {r["id"]: r["name"] for r in json.loads((args.folder / "mp3quran_eng.json").read_text())["reciters"]}
    mp3 = json.loads((args.folder / "mp3quran_ar.json").read_text())["reciters"]
    by_folder = {folder(m["server"]): r["id"] for r in mp3 for m in r["moshaf"] if folder(m["server"])}
    by_name = {plain(r["name"]): r["id"] for r in mp3}

    both, maybe, only_qud, found = [], [], [], set()
    for reciter_id, recitations in sorted(qud.items()):
        folders = {folder(a) for r in recitations if r["channel"] == "mp3quran" for a in r["audio"]["chapter_urls"].values()}
        ids = {by_folder[f] for f in folders if f in by_folder}
        how = "address"
        if not ids:
            name = plain(recitations[0]["name_ar"])
            ids, how = ({by_name[name]}, "Arabic name") if name in by_name else (set(), "")
            if not ids:
                best = max(mp3, key=lambda r: SequenceMatcher(None, name, plain(r["name"])).ratio())
                score = SequenceMatcher(None, name, plain(best["name"])).ratio()
                if score >= CLOSE:
                    maybe.append((recitations, best["id"], best["name"], score))
                    continue
        if ids:
            found |= ids
            both.append((recitations, sorted(ids), how))
        else:
            only_qud.append(recitations)
    maybe_ids = {entry[1] for entry in maybe}
    only_mp3 = [r for r in mp3 if r["id"] not in found and r["id"] not in maybe_ids]

    def recorded(recitations):
        return "; ".join(f"{r['riwayah'].split('_')[0]} {r['style']} at {r['channel']}, {r['coverage']['surahs']} surahs, {r['quality'].replace('_', ' ')}" for r in recitations)

    lines = ["# Reciters of QUD and of MP3Quran", "", "Made by `list_reciters.py` from QUD's `catalog.json` and MP3Quran's reciters API. Stays in Scratch (QUD's license).", ""]
    extra = [entry for entry in both if any(r["channel"] != "mp3quran" for r in entry[0])]
    lines += [f"QUD: {len(qud)} reciters. MP3Quran: {len(mp3)} reciters. In both: {len(both)}. Maybe the same: {len(maybe)}. Only at QUD: {len(only_qud)}. Only at MP3Quran: {len(only_mp3)}.", ""]
    lines += ["## Only at QUD", "", "| Reciter | Arabic | Recordings |", "| --- | --- | --- |"]
    lines += [f"| {r[0]['name_en']} | {r[0]['name_ar']} | {recorded(r)} |" for r in only_qud]
    lines += ["", "## Maybe the same (close names, look at them)", "", "| QUD | MP3Quran | Likeness | Recordings of QUD |", "| --- | --- | --- | --- |"]
    lines += [f"| {r[0]['name_en']} ({r[0]['name_ar']}) | {english.get(i, '')} ({n}) | {s:.2f} | {recorded(r)} |" for r, i, n, s in maybe]
    lines += ["", "## In both", "", "| Reciter | Arabic | Found by | Recordings of QUD |", "| --- | --- | --- | --- |"]
    lines += [f"| {r[0]['name_en']} | {r[0]['name_ar']} | {how} | {recorded(r)} |" for r, _, how in both]
    lines += ["", "## Only at MP3Quran", "", "| Reciter | Arabic | Recordings |", "| --- | --- | --- |"]
    lines += [f"| {english.get(r['id'], '')} | {r['name']} | {'; '.join(m['name'] + ', ' + str(m['surah_total']) + ' surahs' for m in r['moshaf'])} |" for r in sorted(only_mp3, key=lambda r: english.get(r["id"], ""))]
    args.out.write_text("\n".join(lines) + "\n")

    print(lines[4])
    print("found by", dict(Counter(how for _, _, how in both)), "; in both but QUD also (or only) uses another site:", len(extra),
          "; of these without any MP3Quran recording at QUD:", sum(all(r["channel"] != "mp3quran" for r in entry[0]) for entry in both))
    print("only at QUD, by site:", dict(Counter(r["channel"] for rs in only_qud for r in rs)), "complete Hafs:", sum(any(r["coverage"]["surahs"] == 114 and r["riwayah"].startswith("hafs") for r in rs) for rs in only_qud))
    hafs_only = [r for r in only_mp3 if any(m["rewaya_id"] == 1 for m in r["moshaf"])]
    print("only at MP3Quran with Hafs:", len(hafs_only), ", complete:", sum(any(m["rewaya_id"] == 1 and m["surah_total"] == 114 for m in r["moshaf"]) for r in only_mp3))


if __name__ == "__main__":
    main()
