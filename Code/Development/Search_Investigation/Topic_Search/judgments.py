"""Read only researcher questions and numeric reference judgments from the pinned release."""
import hashlib
import re
from collections import defaultdict
from pathlib import Path
from urllib.request import urlopen

REVISION = "24bce063cd52087e62e42d0e5cb7abee26aa2845"
ROOT = f"https://gitlab.com/bigirqu/quran-qa-2023/-/raw/{REVISION}/Task-A/data"
PARTS = ("train", "dev", "test")
HERE = Path(__file__).resolve().parent


def download(folder):
    for part in PARTS:
        files = {
            "tsv": f"QQA23_TaskA_ayatec_v1.2_{part}.tsv",
            "gold": f"qrels/verse_based_answers/ayatec_v1.2_qrels_over_verse_answers_{part}.gold",
            "qpc": f"qrels/QQA23_TaskA_ayatec_v1.2_qrels_{part}.gold",
        }
        for ext, filename in files.items():
            with (folder/f"{part}.{ext}").open("xb") as target, urlopen(f"{ROOT}/{filename}", timeout=40) as source:
                target.write(source.read())


def fingerprints(work):
    files = [work/f"{p}.{ext}" for p in PARTS for ext in ("tsv", "gold", "qpc")]
    files.extend([HERE/"topics.tsv", HERE/"everyday.tsv"])
    return {f.name: hashlib.sha256(f.read_bytes()).hexdigest() for f in files}


def load(work: Path, keys):
    positions = {key: i for i, key in enumerate(keys)}
    queries, split, negative = {}, {}, set()
    spans = defaultdict(list)
    for part in PARTS:
        for line in (work/f"{part}.tsv").read_text().splitlines():
            key, text = line.split("\t")
            if key in queries or not text:
                raise ValueError(f"{part}: duplicate or empty query {key}")
            queries[key], split[key] = text, part
        for line in (work/f"{part}.qpc").read_text().splitlines():
            if not line:
                continue
            key, _, passage, _ = line.split()
            if split[key] != part:
                raise ValueError(f"Unexpected passage judgment in {part} for {key}")
            if passage == "-1":
                negative.add(key)
        for line in (work/f"{part}.gold").read_text().splitlines():
            key, ref, grade = line.split()
            if grade not in ("1", "2") or split[key] != part:
                raise ValueError(f"{part}: unexpected relevance grade or split for {key}")
            if grade == "1":
                continue
            surah, start, end = map(int, re.split("[:-]", ref))
            if start > end:
                raise ValueError(f"Reversed span in {part}, {key}, {ref}")
            spans[key].append({positions[(surah, n)] for n in range(start, end+1)})
    missing = queries.keys() - spans.keys() - negative
    if missing != {"504"} or (len(queries), len(spans), len(negative)) != (251, 213, 37) or negative & spans.keys():
        raise ValueError(f"AyaTEC v1.2 expected 213 positives, 37 negatives and unjudged 504, found {missing=}")
    del queries["504"]
    return queries, split, dict(spans)


def prompts(file, language):
    columns, *rows = (HERE/file).read_text().splitlines()
    column = columns.split("\t").index(language)
    result = {}
    for row in rows:
        fields = row.split("\t")
        key = fields[0]
        if key in result or len(fields) != len(columns.split("\t")) or not fields[column]:
            raise ValueError(f"{file}: inconsistent prompt at ID {key}")
        result[key] = fields[column]
    return result


if __name__ == "__main__":
    import sys
    download(Path(sys.argv[1]))
