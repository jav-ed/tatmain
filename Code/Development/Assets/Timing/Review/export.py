#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Export the existing player format only after all ayahs have explicit, source-bound listening approvals."""
import argparse
import fcntl
import hashlib
import json
import os
from pathlib import Path

from source import DEFAULT_CACHE, ROOT, digest, load
from state import Store, ReviewError, coverage


def validated(sources, state):
    metadata = sources.metadata
    if metadata.get('validation_mode') is True:
        raise ReviewError('Validation decisions cannot be exported; use actual listening reviews in the live review session')
    missing = [number for number in range(1, metadata['ayah_count'] + 1)
               if state['records'].get(str(number), {}).get('status') != 'approved']
    if missing:
        raise ReviewError(f"Export blocked: {len(missing)} ayahs still need actual listening review; first: {missing[:8]}")
    if digest(sources.audio) != metadata['recording_sha256'] or digest(sources.arabic) != metadata['reference_sha256']:
        raise ReviewError('Original recording or Arabic changed after review; export is refused')
    rows, previous = [], 0
    for number in range(1, metadata['ayah_count'] + 1):
        item = state['records'][str(number)]
        if item['recording_sha256'] != metadata['recording_sha256'] or item['reference_sha256'] != metadata['reference_sha256']:
            raise ReviewError('Approved review belongs to a different recording or Arabic source')
        start, end = item['start_ms'], item['end_ms']
        if type(start) is not int or type(end) is not int or not previous <= start < end <= metadata['duration_ms']:
            raise ReviewError('Approved timing bounds are unordered, overlapping or outside the original: ayah ' + str(number))
        if any(item['checks'].get(key) is not True for key in ('heard', 'text', 'edges')) or not item['reviewer'] or not item['reason']:
            raise ReviewError('An approved entry lacks its explicit review confirmations')
        if coverage(item['listened_ranges_ms'], start, end, metadata['duration_ms']) < .95:
            raise ReviewError('An approved entry lacks complete listening evidence')
        if number == 1 and (item['checks'].get('opening') is not True or start > 0 and coverage(item['listened_ranges_ms'], 0, start, metadata['duration_ms']) < .95):
            raise ReviewError('The first ayah lacks its opening review')
        rows.append({'ayah': number, 'start_time': start, 'end_time': end})
        previous = end
    return rows


def package(sources, store):
    if not store.journal.exists():
        validated(sources, store.read())
        raise ReviewError('A completed review requires its retained journal')
    # Keep the review snapshot and journal fingerprint atomic with respect to another tab saving a correction.
    with store.journal.open('rb') as journal:
        fcntl.flock(journal, fcntl.LOCK_SH)
        raw = journal.read()
        return write_package(sources, store.parse(raw.decode('utf-8')), hashlib.sha256(raw).hexdigest())


def write_package(sources, state, journal_sha):
    rows = validated(sources, state)
    raw = (json.dumps(rows, indent=2) + '\n').encode()
    sha = hashlib.sha256(raw).hexdigest()
    timing_name = f"{sources.metadata['surah']:03}.json"  # the native parser's file name for this surah
    target = ROOT / 'Reviewed' / sources.metadata['recording_sha256'] / journal_sha[:16]
    metadata = {'format': 'reviewed-ayah-timing-pack/v1', 'surah': sources.metadata['surah'],
                'ayah_count': len(rows), 'recording_sha256': sources.metadata['recording_sha256'],
                'reference_sha256': sources.metadata['reference_sha256'], 'review_journal_sha256': journal_sha,
                'session_id': sources.metadata['session_id'], 'all_ayahs_manually_reviewed': True,
                'timing': {'file': timing_name, 'bytes': len(raw), 'sha256': sha},
                'publication_state': 'local reviewed export; hosting/catalogue adoption is a separate step'}
    if target.exists():
        if ((target / timing_name).read_bytes() != raw or json.loads((target / 'provenance.json').read_text()) != metadata
                or json.loads((target / 'reviews.json').read_text()) != state):
            raise ReviewError('Existing immutable timing export differs from this reviewed state')
        return target
    target.mkdir(parents=True, mode=0o700)
    for name, data in [(timing_name, raw), ('provenance.json', (json.dumps(metadata, indent=2) + '\n').encode()),
                       ('reviews.json', (json.dumps(state, indent=2) + '\n').encode())]:
        with (target / name).open('xb') as file:
            file.write(data); file.flush(); os.fsync(file.fileno())
    return target


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--cache', type=Path, default=DEFAULT_CACHE)
    parser.add_argument('--execute', action='store_true')
    options = parser.parse_args()
    os.umask(0o077)
    sources = load(options.cache); store = Store(sources); state = store.read()
    if not options.execute:
        print(json.dumps({'approved': state['approved_count'], 'required': sources.metadata['ayah_count'],
                          'ready': state['approved_count'] == sources.metadata['ayah_count'], 'exported': False}, indent=2))
        return
    try:
        print('Reviewed timing pack:', package(sources, store))
    except ReviewError as error:
        parser.exit(1, str(error) + '\n')


if __name__ == '__main__':
    main()
