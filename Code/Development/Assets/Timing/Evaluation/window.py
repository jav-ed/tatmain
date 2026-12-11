#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Prepare a bounded source-clock window from a large verified recording; source Arabic is indexed, never rewritten."""
import argparse
from datetime import datetime, timezone
import json
from pathlib import Path
import subprocess
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from audio import clip
from reference import REPO, verified, verified_recording, window_reference


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--recording', required=True)
    parser.add_argument('--timings', required=True)
    parser.add_argument('--reference', default='Text/Tanzil/quran-simple-clean.txt')
    parser.add_argument('--surah', required=True, type=int)
    parser.add_argument('--start-seconds', type=int, default=0)
    parser.add_argument('--seconds', type=int, required=True, help='explicit window duration in 1..300 seconds')
    parser.add_argument('--out', type=Path, required=True)
    args = parser.parse_args()
    out = args.out.resolve()
    audit = (REPO / 'Scratch/Audit').resolve()
    if out == audit or not out.is_relative_to(audit) or out.exists() or args.out.is_symlink():
        parser.error('Use a new directory strictly below Scratch/Audit')
    if args.start_seconds < 0 or not 1 <= args.seconds <= 300:
        parser.error('Use a nonnegative original-clock start and a duration in 1..300 seconds')
    source, recording = verified_recording(args.recording)
    timing_raw, timing = verified(args.timings)
    duration = float(subprocess.check_output(['ffprobe', '-v', 'error', '-show_entries', 'format=duration', '-of',
                                             'default=noprint_wrappers=1:nokey=1', str(source)], text=True, timeout=30))
    if args.start_seconds + args.seconds > duration:
        raise ValueError('Window extends beyond the original recording; no shorter replacement is chosen')
    out.mkdir(parents=True)
    wav = out / 'clip.wav'
    first, last = args.start_seconds * 16000, (args.start_seconds + args.seconds) * 16000
    # Resample from the original clock before cutting exact samples. Original MP3/text stay read-only.
    audio_filter = f'aresample=16000,atrim=start_sample={first}:end_sample={last},asetpts=PTS-STARTPTS'
    subprocess.run(['ffmpeg', '-hide_banner', '-loglevel', 'error', '-nostdin', '-n', '-i', str(source),
                    '-map', '0:a:0', '-vn', '-af', audio_filter, '-t', str(args.seconds), '-ac', '1', '-ar', '16000',
                    '-c:a', 'pcm_s16le', str(wav)], check=True, capture_output=True, timeout=120)
    _, identity = clip(wav, 300)
    if identity['frames'] != args.seconds * 16000:
        raise ValueError('Decoded window does not contain exactly the requested sample count')
    _, reference = window_reference(args.reference, args.surah, timing_raw, args.start_seconds,
                                     args.start_seconds + identity['duration_seconds'])
    receipt = {'format': 'speech-timing-window/v1', 'created_utc': datetime.now(timezone.utc).isoformat(),
               'recording': recording, 'recording_duration_seconds': duration, 'published_ayah_timing': timing,
               'reference': reference, 'clip': identity, 'original_offset_seconds': args.start_seconds,
               'decoded_start_sample': first, 'decoded_end_sample': last,
               'method': 'resample original playback clock; exact sample window; no VAD or silence removal',
               'ffmpeg': subprocess.check_output(['ffmpeg', '-version'], text=True).splitlines()[0]}
    with (out / 'provenance.json').open('x') as file:
        file.write(json.dumps(receipt, indent=2) + '\n')
    print(json.dumps({'clip': identity, 'reference_words': len(reference['words']),
                      'complete_ayahs': reference['complete_ayahs'], 'edge_ayahs': reference['edge_ayahs']}, indent=2))


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError, subprocess.SubprocessError) as error:
        detail = str(error) if isinstance(error, ValueError) else type(error).__name__
        sys.exit('Window preparation stopped: ' + detail)
