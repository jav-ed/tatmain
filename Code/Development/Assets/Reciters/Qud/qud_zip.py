"""Reading one recitation zip of QUD's release, for the scripts of this folder. It only reads: QUD's data stays in Scratch and never enters git (its license, 6a).

The zip holds `catalog.json` (which recordings were timed) and `verse_timestamps.json.gz` (schema 3, a row `[ref, start, end, canonical, silence]` for each recited span; an ayah
the reciter repeats has several rows, one of them canonical). The app reads the same two files (QudTimesParser).
"""
import gzip
import json
import zipfile
from collections import defaultdict


def open_zip(path):
    """(catalog, times) of the zip at [path]: the recitation's catalog and the whole times file with its `_meta` and `rows`."""
    with zipfile.ZipFile(path) as zipped:
        catalog = json.loads(zipped.read("catalog.json"))
        times = json.loads(gzip.decompress(zipped.read("verse_timestamps.json.gz")))
    return catalog.get("recitation", catalog), times


def canonical(times):
    """{surah: [(ayah, start ms, end ms), ...]} of the canonical rows, in the order of the file."""
    found = defaultdict(list)
    for ref, start, end, is_canonical, _ in times["rows"]:
        if is_canonical:
            surah, ayah = map(int, ref.split(":"))
            found[surah].append((ayah, start, end))
    return found


def missing(times, surah, count):
    """The ayat of [surah] (of [count] ayat) that have no canonical row: the ones QUD left out."""
    listed = {ayah for ayah, _, _ in canonical(times)[surah]}
    return sorted(set(range(1, count + 1)) - listed)
