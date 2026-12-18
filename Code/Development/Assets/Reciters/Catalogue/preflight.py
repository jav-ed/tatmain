#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Confirm that a generated surah pack can still be downloaded with the original sizes the list names (a hand-run tool: it contacts the provider).

Uses an explicit disposable cache, not the held assets; never adopts a changed provider response.
"""
import argparse
from pathlib import Path
import sys
import urllib.request

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
import assets_library  # noqa: F401  (puts the tools of Quran_Resources on the import path)
from Acquisition.transfer import download, discard_verified_cache


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--catalogue", type=Path, required=True)
    parser.add_argument("--reciter", required=True)
    parser.add_argument("--surah", required=True, type=int)
    parser.add_argument("--cache", required=True, type=Path)
    args = parser.parse_args()
    current, selected = None, None
    for line in args.catalogue.read_text().splitlines():
        fields = line.split('|')
        if fields[0] == "surah-reciter":
            current = fields[1]
        elif current == args.reciter and int(fields[1]) == args.surah:
            selected = fields
            break
    if selected is None:
        raise ValueError(f"Generated catalogue has no {args.reciter}, surah={args.surah}")
    _, _, size, url, timing_size, timing_url = selected
    path = args.cache / "audio.mp3"
    receipt = download(url, path)
    # The recordings are the provider's and carry no hash: the listed size is what the app accepts, so it is what is checked.
    if receipt["bytes"] != int(size):
        raise ValueError(f"Provider no longer supplies the listed original audio size: {args.reciter}, surah={args.surah}, listed={size}, received={receipt['bytes']}")
    print(f"Listed original audio available: {receipt['bytes']} bytes")
    discard_verified_cache(path)
    if timing_url:
        with urllib.request.urlopen(urllib.request.Request(timing_url, headers={"User-Agent": "Tatmain-source-preflight/1.0"}), timeout=60) as response:
            raw = response.read(4_000_001)
        if len(raw) != int(timing_size):
            raise ValueError(f"Provider no longer supplies the listed original timing size: {args.reciter}, surah={args.surah}, listed={timing_size}, received={len(raw)}")
        print(f"Listed original timings available: {len(raw)} bytes")


if __name__ == "__main__":
    main()
