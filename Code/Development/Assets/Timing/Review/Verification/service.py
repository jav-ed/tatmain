#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Check the live local review service without approving anything; negative writes require isolated validation mode."""
import argparse
import hashlib
import json
from urllib.error import HTTPError
from urllib.parse import urlsplit
from urllib.request import Request, urlopen


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--url', required=True)
    options = parser.parse_args()
    origin = options.url.rstrip('/')
    parsed = urlsplit(origin)
    if parsed.scheme != 'http' or parsed.hostname != '127.0.0.1' or not parsed.port or parsed.path:
        raise ValueError('Verification accepts only an explicit loopback review origin')
    report = {}

    def request(path, expected=200, payload=None, headers=None):
        data = json.dumps(payload).encode() if payload is not None else None
        supplied = {'Origin': origin, 'Content-Type': 'application/json', **(headers or {})}
        try:
            response = urlopen(Request(origin + path, data=data, headers=supplied), timeout=30)
        except HTTPError as error:
            response = error
        with response:
            raw = response.read()
            if response.status != expected:
                raise RuntimeError(f'{path}: expected HTTP {expected}, got {response.status}: {raw[:300]!r}')
            return raw, response.headers

    session = json.loads(request('/api/session')[0])
    source = session['source']
    arabic = request('/arabic')[0]
    if hashlib.sha256(arabic).hexdigest() != source['reference_sha256'] or len(session['ayahs']) != source['ayah_count']:
        raise RuntimeError('Original Arabic identity or source row count changed')
    report['source_identity_and_all_rows'] = True
    recognition = json.loads(request('/api/recognition')[0])
    if recognition['available'] != source['raw_recognized_words_available'] or len(recognition['word_units']) != source['recognized_word_count']:
        raise RuntimeError('The displayed recognition evidence differs from the verified source session')
    report['recognized_words_retained'] = len(recognition['word_units'])
    report['agent_text_drafts_available'] = source['agent_text_review_available']
    part, headers = request('/audio', 206, headers={'Range': 'bytes=0-1023'})
    if len(part) != 1024 or not headers['Content-Range'].startswith('bytes 0-1023/'):
        raise RuntimeError('Original audio byte seeking failed')
    report['audio_byte_ranges'] = True
    wave = json.loads(request('/api/waveform?start=20000&end=24000')[0])
    if wave['start_ms'] != 20000 or wave['end_ms'] != 24000 or not wave['peaks']:
        raise RuntimeError('Original-clock waveform could not be decoded')
    report['bounded_waveform'] = True
    request('/api/session', 409, headers={'Host': 'untrusted.invalid'})
    request('/api/session', 409, headers={'Sec-Fetch-Site': 'cross-site'})
    request('/api/waveform?start=0&end=180001', 422)
    request('/audio', 409, headers={'Range': 'bytes=999999999-'})
    request('/api/export', 409)
    report['wrong_host_cross_site_bad_ranges_and_export_blocked'] = True
    if source.get('validation_mode') is True:
        row = session['ayahs'][3]
        payload = {'session_id': source['session_id'], 'expected_revision': session['state']['revision'],
                   'ayah': 4, 'status': 'approved', 'start_ms': row['publisher_start_ms'], 'end_ms': row['publisher_end_ms'],
                   'reviewer': 'Workflow verification', 'reason': 'Validation only; no listening approval',
                   'checks': {}, 'listened_ranges_ms': [], 'draft_origin': 'publisher_reference'}
        request('/api/review', 409, payload, {'Origin': 'http://untrusted.invalid'})
        request('/api/review', 409, payload)
        payload['checks'] = {key: True for key in ('heard', 'text', 'edges')}
        request('/api/review', 409, payload)
        payload.update(status='draft', expected_revision=-1)
        request('/api/review', 409, payload)
        after = json.loads(request('/api/session')[0])['state']
        if after != session['state']:
            raise RuntimeError('A rejected validation write changed review state')
        report['missing_checks_missing_playback_wrong_origin_stale_revision_blocked'] = True
    report['approved'] = session['state']['approved_count']
    report['validation_mode'] = source.get('validation_mode') is True
    print(json.dumps(report, indent=2))


if __name__ == '__main__':
    main()
