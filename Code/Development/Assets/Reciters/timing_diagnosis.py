#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = ["numpy"]
# ///
"""Say where the published ayah times of ONE surah stop fitting its recording, without changing or inventing a time.

verify.py rejects a surah whose times do not fit and keeps only the verdict. This script is for looking at such a surah by hand, with the owner's yes for the download of that one file
(2026-11-04, set 259, surah 2). It never writes a time, never reads or writes Quran text (only the loudness of the sound and the numbers of the table), and the disposable cache is its own empty
folder outside the repository.

  timing_diagnosis.py fetch   --recording mp3quran.259 --surah 2 --cache DIR   downloads the audio and the published times, checks both against the retained evidence of verify.py
  timing_diagnosis.py explain --recording mp3quran.259 --surah 2 --cache DIR   the length rule, the standard pause gate without it, then stretch by stretch where the times fit and where they do not
  timing_diagnosis.py explain ... --without-lead-in                            the same without the first row of the table, when that row is a lead-in numbered 0 (set 53, 2026-11-04): a look, never a verdict
  timing_diagnosis.py discard --recording mp3quran.259 --surah 2 --cache DIR   deletes the audio, its receipt, the times and the loudness

Run it from the repository root (never from inside the cache). Needs ffmpeg for decoding. What explain prints is evidence for a decision about the source, never a correction: a shift that fits a stretch
is a finding to report to the provider or to the owner, and the app keeps playing such a surah whole until a verified table exists.
"""
import argparse
import hashlib
import json
import math
import sys
import urllib.request
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import assets_library  # noqa: F401  (puts the tools of Quran_Resources on the import path)
from Acquisition.transfer import download
from check_timings import CONTROL_SHIFTS, HOP, assess, loudness
from Reciters.lead_in_row import without_lead_in
from timing_scan import LEAST_MEASURED, affine_share, best_cells, best_place, dip_grid, dip_matrix, grid_agreement, shares

VERIFIED = Path(__file__).resolve().parent / "Verified"

# verify.py refuses a table whose last end lies further than this from the end of the recording (seconds).
GAP_LOW, GAP_HIGH = -2, 30
# A stretch is this many boundaries between ayat, and the next stretch starts this many boundaries after the start of the one before.
STRETCH, STRETCH_STEP = 30, 15
# How far a stretch is moved, in both directions, to find the place where it does fit, and the step: a pause must lie inside 1.3 s around a boundary, so no fitting place falls between two half seconds.
SCAN_SECONDS, SCAN_STEP = 800, 0.5
# The whole table stretched and moved (place = scale * time + offset): first only its first PREFIX_SECONDS, where a wrong scale cannot have grown far, over a coarse scale and a range of offsets (from, to, step), then
# the whole table around the best maps (fine steps around each: scale, offset). A pause must lie inside 1.3 s around a boundary, so at the last boundary the scale step must stay below about 1e-4 and the offset step below half a second.
PREFIX_SECONDS = 900
SCALES, OFFSETS = (0.80, 1.30, 3e-4), (-300.0, 300.0, 0.5)
REFINE_SCALE, REFINE_OFFSET = (1e-3, 2e-5), (6.0, 0.1)
MAPS = 4
# The sound before the first ayah and after the last one is listed in blocks of this many seconds.
BLOCK_SECONDS = 60
# A 20 ms frame is "sound" when it is louder than this share of the usual loudness of the recitation.
SOUND_SHARE = 0.25


def evidence(recording, surah):
    """The row verify.py kept for this surah: hashes, size, duration and the verdict on the times."""
    path = VERIFIED / f"{recording}.json"
    if not path.is_file():
        sys.exit(f"No verified evidence for {recording}: {path} does not exist")
    row = json.loads(path.read_bytes())["surahs"].get(str(surah))
    if row is None:
        sys.exit(f"{path.name} holds no evidence for surah {surah}")
    return row


def sha256_file(path):
    digest = hashlib.sha256()
    with path.open("rb") as source:
        while chunk := source.read(1024 * 1024):
            digest.update(chunk)
    return digest.hexdigest()


def set_lead_in_aside(times):
    """The table without its lead-in row, by the rule the pipeline and the app use. A table that has none stops here with its numbers, so the look never differs from the verdict unnoticed."""
    rest = without_lead_in(times)
    if len(rest) == len(times):
        sys.exit(f"The first row is not a lead-in (numbered 0, from 0 ms to the start of ayah 1): {times[:2]}. Nothing is set aside")
    return rest


def files_of(cache, surah):
    """The disposable files of one surah: audio, the receipt of its download, the published times, the loudness."""
    audio = cache / f"{surah:03d}.mp3"
    return audio, audio.with_name(audio.name + ".response.json"), cache / f"{surah:03d}.times.json", cache / f"{surah:03d}.envelope.npy"


def fetch(row, surah, cache):
    audio, _, times, _ = files_of(cache, surah)
    print(f"Source: {row['audio_url']}\nRetained evidence: {row['bytes']} bytes, sha256 {row['sha256'][:16]}..., {row['seconds']:.3f} s, verified {row['verified_utc']}", flush=True)
    receipt = download(row["audio_url"], audio)
    got = sha256_file(audio)
    print(f"Received {receipt['bytes']} bytes, etag {receipt['etag']}, sha256 {got[:16]}...", flush=True)
    print("The file is " + ("exactly the one that verify.py inspected." if got == row["sha256"] and receipt["bytes"] == row["bytes"] else "NOT the one that verify.py inspected: the source changed since then."), flush=True)
    request = urllib.request.Request(row["timing_url"], headers={"User-Agent": "Tatmain-recording-verification/1.0"})
    with urllib.request.urlopen(request, timeout=90) as response:
        raw = response.read(4_000_001)
    if len(raw) > 4_000_000:
        sys.exit("The published times exceed 4 MB")
    json.loads(raw)
    times.write_bytes(raw)
    print(f"Published times: {len(raw)} bytes, " + ("the same table that verify.py inspected." if hashlib.sha256(raw).hexdigest() == row["timing_sha256"] else "a DIFFERENT table from the one verify.py inspected: the source changed it since then."), flush=True)


def clock(seconds):
    return f"{int(seconds // 60)}:{int(seconds % 60):02d}"


def percent(value):
    return "  - " if value is None or np.isnan(value) else f"{value:4.0%}"


def loudness_of(audio, kept):
    """The loudness every 20 ms, decoded once and kept next to the audio."""
    if kept.is_file():
        return np.load(kept, allow_pickle=False)
    envelope = loudness(audio)
    np.save(kept, envelope)
    return envelope


def sound_lines(envelope, start, end, level):
    """One line per block of the file between [start] and [end] seconds: how much of it is sound."""
    lines = []
    for first in np.arange(start, end, BLOCK_SECONDS):
        last = min(first + BLOCK_SECONDS, end)
        frames = envelope[int(first / HOP):int(last / HOP)]
        if len(frames):
            lines.append(f"  {clock(first)}-{clock(last)}  {np.mean(frames > SOUND_SHARE * level):4.0%} sound")
    return lines


def stretched(envelope, boundaries):
    """Does one scale and one offset for the whole table bring its boundaries onto pauses? Prints the best maps of the early table and what they give over all boundaries, next to the controls of the gate."""
    grid = dip_grid(envelope)
    agreement = grid_agreement(envelope, grid)
    if agreement < 0.99:
        sys.exit(f"The grid of pauses agrees with check_timings.has_dip on only {agreement:.1%} of random places: it must not be used")
    early = [boundary for boundary in boundaries if boundary < PREFIX_SECONDS]
    scales, offsets = (np.arange(low, high + step / 2, step) for low, high, step in (SCALES, OFFSETS))
    found = affine_share(grid, early, scales, offsets)
    print(f"\nThe whole table stretched by a scale and moved by an offset (place = scale x time + offset). The grid of pauses agrees with check_timings.has_dip on {agreement:.1%} of random places.")
    print(f"First {PREFIX_SECONDS} s of the table ({len(early)} boundaries), scales {SCALES[0]}-{SCALES[1]}, offsets {OFFSETS[0]:+.0f} to {OFFSETS[1]:+.0f} s: share over all maps tried, median {percent(np.nanmedian(found))}, highest {percent(np.nanmax(found))}. The best maps, each refined over all {len(boundaries)} boundaries:")
    print("  scale      offset      at the map  at the controls   (the scale that puts the end of the table on the end of the recording is shown below)")
    for _, scale, offset in best_cells(found, scales, offsets, MAPS):
        fine_scales = scale + np.arange(-REFINE_SCALE[0], REFINE_SCALE[0] + REFINE_SCALE[1] / 2, REFINE_SCALE[1])
        fine_offsets = offset + np.arange(-REFINE_OFFSET[0], REFINE_OFFSET[0] + REFINE_OFFSET[1] / 2, REFINE_OFFSET[1])
        share, scale, offset = best_cells(affine_share(grid, boundaries, fine_scales, fine_offsets), fine_scales, fine_offsets, 1)[0]
        around = [affine_share(grid, boundaries, [scale], [offset + move])[0, 0] for move in CONTROL_SHIFTS]
        print(f"  {scale:.5f}  {offset:+8.1f} s  {percent(share)}        {percent(np.nanmean(around))}")


def explain(row, surah, cache, scan, aside):
    audio, _, table, kept = files_of(cache, surah)
    for needed in (audio, table):
        if not needed.is_file():
            sys.exit(f"{needed} is missing: run the fetch command first")
    times = json.loads(table.read_bytes())
    if aside:
        times = set_lead_in_aside(times)
        print("The first row of the table (a lead-in numbered 0) is set aside for this look; the rest is exactly as published.")
    envelope = loudness_of(audio, kept)
    seconds = len(envelope) * HOP
    if abs(seconds - row["seconds"]) > 1:
        sys.exit(f"The decoded sound lasts {seconds:.1f} s but verify.py measured {row['seconds']:.1f} s: this is not the recording it inspected")
    first_start, table_end = times[0]["start_time"] / 1000, times[-1]["end_time"] / 1000
    gap = row["seconds"] - table_end
    print(f"Recording {row['seconds']:.1f} s ({clock(row['seconds'])}), the table runs from {first_start:.1f} s to {table_end:.1f} s ({clock(table_end)}): the last end lies {gap:.1f} s before the end of the recording, the rule of verify.py allows {GAP_LOW} to {GAP_HIGH} s.")
    _, count, real, control, verdict = assess(envelope, times, surah)
    print(f"The pause gate without the length rule, over all {count} boundaries: pauses at the times {percent(real)}, at the controls {percent(control)}, verdict {verdict}.")

    boundaries = [entry["end_time"] / 1000 for entry in times[:-1]]
    # A short recording is scanned no further than half its length, in whole steps.
    scan = min(scan, math.floor(row["seconds"] / 2 / SCAN_STEP) * SCAN_STEP)
    shifts = np.arange(-scan, scan + SCAN_STEP / 2, SCAN_STEP)
    matrix = dip_matrix(envelope, boundaries, shifts)
    at = lambda shift: int(round((shift + scan) / SCAN_STEP))
    whole = shares(matrix, slice(None))[at(0.0)]
    if real is None or abs(whole - real) > 1e-9:
        sys.exit(f"The scan and the standard gate disagree on the share at the times: scan {whole}, gate {real}. The scan must be fixed before its numbers are read")

    # A surah with fewer boundaries than a stretch is one stretch.
    stretch = min(STRETCH, len(boundaries))
    starts = list(range(0, len(boundaries) - stretch + 1, STRETCH_STEP))
    if starts[-1] + stretch < len(boundaries):
        starts.append(len(boundaries) - stretch)
    print(f"\nStretches of {stretch} boundaries. 'Best shift' moves the whole stretch by that many seconds (the smallest move on a tie; a shift that takes more than {1 - LEAST_MEASURED:.0%} of the stretch off the recording does not count), 'other' is the median share at the shifts more than 3 s away from it, in a scan of +-{scan} s.")
    print("  ayat      from-to         at times  controls  gate        best shift  share  other")
    for first in starts:
        entries = times[first:first + stretch + 1]
        _, _, here, around, gate = assess(envelope, entries, surah)
        columns = slice(first, first + stretch)
        shift, top, other = best_place(shares(matrix, columns), shifts)
        print(f"  {entries[0]['ayah']:3d}-{entries[stretch - 1]['ayah']:3d}  {clock(entries[0]['start_time'] / 1000):>7}-{clock(entries[stretch - 1]['end_time'] / 1000):<7}  {percent(here)}      {percent(around)}      {gate:<10}  {shift:+8.1f} s  {percent(top)}  {percent(other)}")

    stretched(envelope, boundaries)
    print(f"For comparison, the scale that puts the end of the table on the end of the recording is {row['seconds'] / table_end:.5f}.")

    level = float(np.median(envelope[int(first_start / HOP):int(table_end / HOP)]))
    print(f"\nSound before the first ayah ({clock(0)}-{clock(first_start)}) and after the last one ({clock(table_end)}-{clock(row['seconds'])}), blocks of {BLOCK_SECONDS} s, sound = louder than {SOUND_SHARE:.0%} of the usual loudness of the recitation:")
    print("\n".join(sound_lines(envelope, 0, first_start, level) + ["  ..."] + sound_lines(envelope, table_end, row["seconds"], level)))


def discard(surah, cache):
    for path in files_of(cache, surah):
        if path.exists():
            path.unlink()
            print(f"Deleted {path}")
    left = sorted(item.name for item in cache.iterdir())
    if left:
        print(f"Left in {cache}: {', '.join(left)}")
    else:
        cache.rmdir()
        print(f"Removed the empty folder {cache}")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("command", choices=["fetch", "explain", "discard"])
    parser.add_argument("--recording", required=True, help="the id of the recording in Verified/, for example mp3quran.259")
    parser.add_argument("--surah", required=True, type=int)
    parser.add_argument("--cache", required=True, type=Path, help="an empty folder outside the repository for the disposable download")
    parser.add_argument("--scan", type=float, default=SCAN_SECONDS, help=f"explain: how far a stretch is moved in both directions, in seconds (default {SCAN_SECONDS})")
    parser.add_argument("--without-lead-in", action="store_true", help="explain: set aside the first row of the table when it is a lead-in numbered 0 (anything else stops with its numbers)")
    args = parser.parse_args()
    if args.cache.resolve().is_relative_to(Path.cwd().resolve()) or args.cache.resolve() == Path(__file__).resolve().parent:
        parser.error("Run this from the repository root and keep the cache outside it: a downloaded file never sits where a script runs from")
    if set(CONTROL_SHIFTS) - {s for s in np.arange(-args.scan, args.scan + SCAN_STEP / 2, SCAN_STEP)}:
        parser.error(f"The scan must reach every control shift of the gate {CONTROL_SHIFTS} in steps of {SCAN_STEP} s")
    row = evidence(args.recording, args.surah)
    if args.command == "fetch":
        fetch(row, args.surah, args.cache)
    elif args.command == "explain":
        explain(row, args.surah, args.cache, args.scan, args.without_lead_in)
    else:
        discard(args.surah, args.cache)


if __name__ == "__main__":
    main()
