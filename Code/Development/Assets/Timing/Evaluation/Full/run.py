#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Explicit full-recording Turbo experiment; default preflight uploads nothing. All ayah results require manual review."""
import argparse
import base64
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import time

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from report import safe_proof, save
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from cloudflare import MODEL, RATE_PER_MINUTE, SETTINGS, request_json, response_info
from reference import asset, REPO, verified, verified_recording, words
from result import timing_audit, word_units
from Archive.cache import ROOT, create as create_cache, key as cache_key, load as load_cache, write as cache_write
from Archive.recovery import validate as validate_recovery
from align import align


def payload(path, identity, prefix, suffix):
    yield prefix
    digest, sent, progress = hashlib.sha256(), 0, 1
    with path.open('rb') as file:
        # Multiples of three preserve base64 across blocks; only the final block receives padding.
        for block in iter(lambda: file.read(3 * 1024 * 1024), b''):
            digest.update(block); sent += len(block)
            yield base64.b64encode(block)
            if sent / identity['bytes'] >= progress / 4:
                print(f'Wrote {sent}/{identity["bytes"]} original bytes to the upload transport.', flush=True)
                progress += 1
    if sent != identity['bytes'] or digest.hexdigest() != identity['sha256']:
        raise ValueError('Original recording changed during upload; request is not retried')
    yield suffix


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--recording', required=True)
    parser.add_argument('--timings', required=True)
    parser.add_argument('--surah', type=int, required=True)
    parser.add_argument('--reference', default='Text/Tanzil/quran-simple-clean.txt')
    parser.add_argument('--out', type=Path, required=True)
    parser.add_argument('--execute', action='store_true')
    parser.add_argument('--recover-missing-raw', help='explicit one-time owner-authorized recovery of this legacy cache fingerprint')
    args = parser.parse_args()
    out, audit = args.out.resolve(), (REPO / 'Scratch/Audit').resolve()
    if out == audit or not out.is_relative_to(audit) or out.exists() or args.out.is_symlink():
        parser.error('Use a new result directory strictly below Scratch/Audit')
    path, recording = verified_recording(args.recording)
    if path.suffix != '.mp3' or recording['bytes'] > 72_000_000:
        raise ValueError('Full test is limited to an original MP3 of at most 72,000,000 bytes')
    seconds = float(subprocess.check_output(['ffprobe', '-v', 'error', '-show_entries', 'format=duration', '-of',
                                            'default=noprint_wrappers=1:nokey=1', str(path)], text=True, timeout=30))
    if not 0 < seconds <= 4500:
        raise ValueError('Full test is limited to 4500 seconds; no shorter input is substituted')
    values, reference = words(args.reference, args.surah, maximum_words=8192)
    timing_raw, timing_identity = verified(args.timings)
    published = json.loads(timing_raw)
    ayahs = sorted({row['ayah'] for row in reference['words']})
    if [row.get('ayah') for row in published] != ayahs:
        raise ValueError('Published comparison intervals do not cover the complete reference surah')
    prefix, suffix = b'{"audio":"', b'",' + json.dumps(SETTINGS, separators=(',', ':')).encode()[1:]
    wire_bytes = len(prefix) + 4 * ((recording['bytes'] + 2) // 3) + len(suffix)
    if wire_bytes >= 100_000_000:
        raise ValueError('Full request exceeds the explicit 100,000,000-byte wire bound')
    plan = {'format': 'speech-full-request/v1', 'recording': recording, 'recording_seconds': seconds,
            'reference': reference, 'published_timing': timing_identity, 'model': MODEL, 'settings': SETTINGS,
            'created_utc': datetime.now(timezone.utc).isoformat(), 'network_requested': args.execute,
            'request_wire_bytes': wire_bytes, 'timeout_seconds': 900, 'automatic_retries': False,
            'estimated_model_cost_usd': seconds / 60 * RATE_PER_MINUTE, 'rate_checked': '2026-10-27',
            'review_required': True, 'hosted_weight_version': 'not exposed/pinned'}
    if args.recover_missing_raw:
        plan['recovery_of'] = args.recover_missing_raw
        validate_recovery(plan, ROOT, cache_key)
    print(json.dumps({key: value for key, value in plan.items() if key != 'reference'}, indent=2), flush=True)
    print(f'Source: {len(values)} imported words, {len(ayahs)} ayahs. Manual review approvals: zero.', flush=True)
    if not args.execute: return
    cached = create_cache(plan, [('Audio', path, recording),
                                 ('Arabic', asset(reference['source']['path']), reference['source']),
                                 ('Published_Timings', asset(timing_identity['path']), timing_identity)])
    out.mkdir(parents=True)
    safe_proof(plan); save(out / 'request.json', plan)
    # Pin the executed receiver and helpers before upload; a later code edit cannot erase how this run captured its words.
    timing = Path(__file__).resolve().parents[2]
    for name in ('Evaluation/Full/run.py', 'Evaluation/Full/align.py', 'cloudflare.py', 'result.py', 'reference.py', 'Archive/cache.py', 'Archive/recovery.py'):
        with (cached / 'Request' / (name.replace('/', '_') + '.source')).open('xb') as file:
            file.write((timing / name).read_bytes()); file.flush(); os.fsync(file.fileno())
    def retain(name, value):
        safe_proof(value)
        cache_write(cached / 'Analysis' / name, value)
        cache_write(out / name, value)
    print('Uploading one explicit full request; complete raw bytes are retained before analysis. Automatic retries are disabled.', flush=True)
    started = time.monotonic()
    try:
        request_json(payload(path, recording, prefix, suffix), timeout=900, content_length=wire_bytes,
                     response_directory=cached / 'Response')
        reply = load_cache(plan)
        units = word_units(reply)
        audit_report = timing_audit(units, seconds)
        retain('timing_audit.json', audit_report)
        metadata = response_info(reply)
        retain('response_info.json', {'metadata': metadata, 'elapsed_seconds': time.monotonic() - started})
        opening, _ = words(args.reference, 1, (1, 1))
        opening_count = len(opening) if values[:len(opening)] == opening else 0
        report = align(values, reference, units, seconds, opening_count)
        report.update(recording=recording, reference_source=reference['source'],
                      word_timing_validation_passed=audit_report['valid'])
        # Published bounds are attached only after phrase alignment, keeping comparison independent.
        provider = {row['ayah']: row for row in published}
        for row in report['ayahs']:
            bounds = provider[row['ayah']]
            row.update(published_start_seconds=bounds['start_time'] / 1000, published_end_seconds=bounds['end_time'] / 1000)
            if 'candidate_start_seconds' in row:
                row['start_delta_seconds'] = round(row['candidate_start_seconds'] - row['published_start_seconds'], 6)
            if 'candidate_end_seconds' in row:
                row['end_delta_seconds'] = round(row['candidate_end_seconds'] - row['published_end_seconds'], 6)
        retain('ayah_review.json', report)
        print(json.dumps({key: report[key] for key in ('ayah_count', 'ayahs_with_phrase_evidence',
                                                      'ayahs_with_both_candidate_bounds', 'manual_review_approvals')}, indent=2))
        # Verify the original after the long request as well as before/during transport.
        _, final_identity = verified_recording(args.recording)
        if final_identity != recording: raise ValueError('Original recording identity changed during full test')
    except (ValueError, OSError) as error:
        detail = str(error) if isinstance(error, ValueError) else type(error).__name__
        retain('failure.json', {'status': 'failed', 'detail': detail, 'elapsed_seconds': time.monotonic() - started,
                               'automatic_retry': False, 'usage_may_have_been_consumed': True})
        raise


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError, subprocess.SubprocessError) as error:
        detail = str(error) if isinstance(error, ValueError) else type(error).__name__
        sys.exit('Full-recording pilot stopped: ' + detail)
