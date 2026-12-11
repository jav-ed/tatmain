#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Freeze the previously planned six-reciter/three-ayah cohort using complete, unchanged, already-held originals."""
import argparse
from datetime import datetime, timezone
import json
import os
from pathlib import Path
import re
import subprocess
import sys

HERE = Path(__file__).resolve().parent
TIMING = HERE.parents[1]
sys.path.insert(0, str(TIMING))
from audio import clip
from reference import asset, REPO, verified, words
from Archive.cache import digest, private_directory, write

RECITERS = ('ar.alafasy', 'ar.husary', 'ar.abdurrahmaansudais', 'ar.ahmedajamy', 'ar.hudhaify', 'ar.shaatree')
CASES = ((1, 7, 9), (2, 14, 16), (55, 13, 4))
ROOT = REPO / 'Local_Data/Audio_Timing/Experiments/Cohort'
SOURCE = 'Text/Tanzil/quran-simple-clean.txt'


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--run-id', required=True)
    options = parser.parse_args()
    if not re.fullmatch('[a-zA-Z0-9_-]{1,80}', options.run_id):
        parser.error('Use a plain 1..80-character new cohort name')
    target = ROOT / options.run_id
    if target.exists():
        raise ValueError('Cohort inputs already exist; use the frozen plan instead of replacing them')
    os.umask(0o077)
    private_directory(ROOT)
    target.mkdir(mode=0o700)
    entries = []
    for reciter in RECITERS:
        for surah, ayah, count in CASES:
            name = f'{surah:03d}{ayah:03d}'
            relative = f'Audio/AlQuranCloud/{reciter}-64kbps/{name}.mp3'
            _, original = verified(relative)
            values, source = words(SOURCE, surah, (ayah, ayah))
            if len(values) != count:
                raise ValueError('Cohort source word count differs from the committed plan')
            folder = target / 'Inputs' / reciter / name
            private_directory(folder)
            audio = folder / 'clip.wav'
            # Decode the whole original with no seeking, cut, silence removal or VAD; its clock stays intact.
            subprocess.run(['ffmpeg', '-hide_banner', '-loglevel', 'error', '-nostdin', '-n', '-i',
                            str(asset(relative)), '-map', '0:a:0', '-vn', '-ac', '1', '-ar', '16000',
                            '-c:a', 'pcm_s16le', str(audio)], capture_output=True, check=True, timeout=60)
            _, identity = clip(audio, 45)
            provenance = {'format': 'speech-timing-ayah/v1', 'recording': original, 'reference': source,
                          'clip': identity, 'ayah': ayah, 'original_offset_seconds': 0,
                          'method': 'whole per-ayah recording; no seek, cut, silence removal or VAD',
                          'independent_acoustic_labels_available': False}
            write(folder / 'provenance.json', provenance)
            verified(relative)
            entries.append({'id': reciter + '_' + name, 'reciter': reciter, 'surah': surah, 'ayah': ayah,
                            'source_words': count, 'input': str(audio.relative_to(target)), 'clip': identity,
                            'provenance': str((folder / 'provenance.json').relative_to(target))})
    total = sum(item['clip']['duration_seconds'] for item in entries)
    if len(entries) != 18 or total > 360:
        raise ValueError('Frozen cohort exceeds the original 18-call/360-audio-second authorization')
    plan = {'format': 'whisper-cohort-plan/v1', 'created_utc': datetime.now(timezone.utc).isoformat(),
            'maximum_calls': 18, 'maximum_audio_seconds': 360, 'maximum_clip_seconds': 45,
            'total_audio_seconds': total, 'source': SOURCE, 'entries': entries,
            'receiver_sha256': digest(TIMING / 'cloudflare.py'),
            'rights_reference': 'https://alquran.cloud/terms-and-conditions',
            'first_call_must_verify_raw_retention': True, 'app_adoption': False}
    write(target / 'plan.json', plan)
    print(json.dumps({'plan': str(target / 'plan.json'), 'samples': len(entries),
                      'total_audio_seconds': total, 'network_calls': 0}, indent=2))


if __name__ == '__main__':
    main()
