#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Prepare one complete <=30-second recording and a reference-only receipt from manifest-verified originals."""
import argparse
from datetime import datetime, timezone
import json
from pathlib import Path
import subprocess
import sys

from audio import clip
from reference import asset, REPO, verified, words


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--recording', required=True, help='manifest path relative to 02_Quran_Resources')
    parser.add_argument('--timings', required=True, help='manifest path of recording-matched ayah timings')
    parser.add_argument('--reference', required=True, help='manifest path of the unchanged imported pipe-delimited Arabic')
    parser.add_argument('--surah', required=True, type=int)
    parser.add_argument('--out', required=True, type=Path, help='new directory strictly below Scratch/Audit')
    args = parser.parse_args()
    out = args.out.resolve()
    audit = (REPO / 'Scratch/Audit').resolve()
    if out == audit or not out.is_relative_to(audit) or args.out.is_symlink() or out.exists():
        parser.error('Use a new directory strictly below Scratch/Audit; existing pilot inputs are never replaced')
    _, recording = verified(args.recording)
    timing_raw, timing = verified(args.timings)
    _, reference = words(args.reference, args.surah)
    timings = json.loads(timing_raw)
    ayahs = sorted({word['ayah'] for word in reference['words']})
    if not isinstance(timings, list) or [row.get('ayah') for row in timings] != ayahs:
        raise ValueError('Published timing rows must match the complete reference surah')
    previous = 0
    for row in timings:
        start, end = row.get('start_time'), row.get('end_time')
        if type(start) is not int or type(end) is not int or not previous <= start < end:
            raise ValueError('Published timing rows need ordered, non-overlapping integer millisecond bounds')
        previous = end
    duration_result = subprocess.run(['ffprobe', '-v', 'error', '-show_entries', 'format=duration', '-of',
                                      'default=noprint_wrappers=1:nokey=1', str(asset(args.recording))],
                                     check=True, capture_output=True, text=True, timeout=30)
    duration = float(duration_result.stdout)
    if not 0 < duration <= 30 or previous / 1000 > duration:
        raise ValueError('Choose a complete recording <=30 seconds with all published ayah bounds inside it')
    out.mkdir(parents=True)
    wav = out / 'clip.wav'
    # Decode a separate analysis copy. No seek/cut, VAD or silence removal may change its source clock.
    subprocess.run(['ffmpeg', '-hide_banner', '-loglevel', 'error', '-nostdin', '-n', '-i', str(asset(args.recording)),
                    '-map', '0:a:0', '-vn', '-ac', '1', '-ar', '16000', '-c:a', 'pcm_s16le', str(wav)],
                   check=True, capture_output=True, timeout=60)
    _, identity = clip(wav)
    receipt = {'format': 'speech-timing-input/v1', 'created_utc': datetime.now(timezone.utc).isoformat(),
               'recording': recording, 'published_ayah_timing': timing, 'reference': reference, 'clip': identity,
               'original_offset_seconds': 0, 'method': 'whole-recording decode; no cut, silence removal or VAD',
               'ffmpeg': subprocess.check_output(['ffmpeg', '-version'], text=True).splitlines()[0],
               'published_bounds_are_not_word_ground_truth': True}
    with (out / 'provenance.json').open('x') as file:
        file.write(json.dumps(receipt, indent=2) + '\n')
    print(json.dumps({'recording': recording, 'clip': identity, 'reference_words': len(reference['words']),
                      'reference_ayahs': len(ayahs), 'provenance': str(out / 'provenance.json')}, indent=2))


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError, subprocess.SubprocessError) as error:
        detail = str(error) if isinstance(error, ValueError) else type(error).__name__
        sys.exit('Timing preparation stopped: ' + detail)
