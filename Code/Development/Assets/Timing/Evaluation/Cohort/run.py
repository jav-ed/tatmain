#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Execute independently planned cohort inputs once, with a one-call raw-retention gate and no automatic retries."""
import argparse
import json
import os
from pathlib import Path
import subprocess
import sys

from prepare import HERE, TIMING, REPO, ROOT, RECITERS, CASES
from audio import clip
from reference import prepared
from result import word_units
from Archive.cache import digest, key, load, location, private_directory, write
from cloudflare import MODEL, SETTINGS


def inspect_cache(request):
    target = location(request)
    reply = load(request)
    units = word_units(reply)
    result = reply['result']
    receipt = json.loads((target / 'Response/receipt.json').read_text())
    if not units or not all(isinstance(item['word'], str) and item['word'] for item in units):
        raise ValueError('Raw-retention gate lacks original recognized word strings')
    return {'raw_cache': str(target.relative_to(REPO)), 'raw_bytes': receipt['bytes'],
            'raw_sha256': receipt['sha256'], 'raw_complete': receipt['complete'],
            'recognized_word_strings_retained': len(units),
            'full_text_field_retained': isinstance(result.get('text'), str),
            'all_returned_fields_preserved': True, 'app_adoption': False}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--plan', type=Path, required=True)
    parser.add_argument('--maximum-calls', type=int, choices=(1, 18), default=1)
    parser.add_argument('--execute', action='store_true', help='perform up to the selected number of new planned requests')
    options = parser.parse_args()
    target = options.plan.resolve().parent
    if not target.is_relative_to(ROOT):
        raise ValueError('Choose a frozen private cohort plan')
    plan = json.loads(options.plan.read_text())
    expected = [(reciter, surah, ayah) for reciter in RECITERS for surah, ayah, _ in CASES]
    if plan['format'] != 'whisper-cohort-plan/v1' or [(e['reciter'], e['surah'], e['ayah']) for e in plan['entries']] != expected:
        raise ValueError('Cohort differs from the original fixed six-reciter/three-ayah plan')
    if plan['receiver_sha256'] != digest(TIMING / 'cloudflare.py'):
        raise ValueError('Receiver changed after plan freeze; inspect the change before a paid request')
    total = 0
    for item in plan['entries']:
        _, identity = clip(target / item['input'], 45)
        if identity != item['clip']:
            raise ValueError('Frozen cohort WAV identity changed: ' + item['id'])
        prepared(target / item['provenance'], identity)
        total += identity['duration_seconds']
    if len(plan['entries']) != 18 or total != plan['total_audio_seconds'] or total > 360:
        raise ValueError('Cohort exceeds its fixed audio/call limits')
    print(json.dumps({'execute': options.execute, 'samples': 18, 'total_audio_seconds': total,
                      'maximum_new_calls': options.maximum_calls, 'no_automatic_retries': True}, indent=2), flush=True)
    if not options.execute: return
    os.umask(0o077)
    private_directory(target / 'Results')
    calls = 0
    for item in plan['entries']:
        result_path = target / 'Results' / (item['id'] + '.json')
        if result_path.exists():
            prior = json.loads(result_path.read_text())
            request = json.loads((REPO / prior['raw_cache'] / 'Request/request.json').read_text())
            inspect_cache(request)
            continue
        if calls >= options.maximum_calls: break
        fingerprint_plan = {'source': item['clip'], 'model': MODEL, 'settings': SETTINGS}
        if location(fingerprint_plan).exists():
            raise ValueError('This planned input already has a paid cache; inspect/replay it offline, never resubmit: ' + item['id'])
        out = REPO / 'Scratch/Audit' / ('Cloudflare_Cohort_' + target.name) / item['id']
        args = [sys.executable, str(TIMING / 'cloudflare.py'), '--audio', str(target / item['input']),
                '--input-receipt', str(target / item['provenance']), '--maximum-seconds', '45',
                '--rights-reference', plan['rights_reference'], '--out', str(out), '--execute']
        print('Requesting planned sample ' + item['id'], flush=True)
        result = subprocess.run(args, capture_output=True, timeout=90)
        calls += 1
        cache = location(fingerprint_plan)
        if not cache.is_dir():
            raise ValueError('Receiver failed before creating its private request cache; no automatic retry')
        (cache / 'Analysis/receiver.stdout').write_bytes(result.stdout)
        (cache / 'Analysis/receiver.stderr').write_bytes(result.stderr)
        # Prove full original words/segments survive the real receiver before any subsequent request.
        evidence = inspect_cache(fingerprint_plan)
        row = {**item, **evidence, 'receiver_exit_code': result.returncode, 'review_required': True}
        for filename in ('comparison.json', 'timing_audit.json', 'response_info.json'):
            path = cache / 'Analysis' / filename
            if path.is_file():
                data = json.loads(path.read_text())
                if filename == 'comparison.json':
                    row.update({name: data[name] for name in ('canonical_word_count', 'observed_word_units',
                                                             'exact_sequence_matches', 'unambiguous_exact_anchors')})
                elif filename == 'timing_audit.json': row['timing_validation_passed'] = data['valid']
                else: row['request_elapsed_seconds'] = data['request_elapsed_seconds']
        write(result_path, row)
        if not (target / 'raw_retention_verified.json').exists():
            write(target / 'raw_retention_verified.json', {'sample': item['id'], **evidence})
        print(json.dumps({name: row[name] for name in ('id', 'raw_bytes', 'recognized_word_strings_retained',
                                                       'receiver_exit_code')}, indent=2), flush=True)
    print('Finished this bounded cohort stage; newly requested samples: ' + str(calls), flush=True)


if __name__ == '__main__':
    main()
