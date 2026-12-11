#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Preflight a short permitted WAV, or explicitly query Cloudflare's documented Whisper turbo output.

Default is offline preflight: no credentials, network, model download or output directory. --execute uploads one
clip using injected CLOUDFLARE_ACCOUNT_ID/CLOUDFLARE_AI_TOKEN. Output contains numeric, unreviewed observations;
Recognized words are never printed or used as Quran source. Owner-authorized raw responses are kept only in
the private paid-response cache; derived proof is numeric. This is not an acoustic aligner.
"""
import argparse
import base64
from datetime import datetime, timezone
import json
import os
from pathlib import Path
import math
import re
import sys
import time
from urllib.error import HTTPError, URLError
from urllib.parse import urlsplit
from urllib.request import HTTPRedirectHandler, Request, build_opener

from audio import clip
from compare import compare
from reference import asset, prepared
from result import timing_audit, word_times, word_units
from Archive.cache import capture, create as create_cache, write as cache_write

REPO = Path(__file__).resolve().parents[4]
MODEL = '@cf/openai/whisper-large-v3-turbo'  # Owner-selected model, 2026-10-27; never silently switch models.
RATE_PER_MINUTE = 0.000513  # Model-page rate checked 2026-10-27; this estimate does not guarantee a future bill.
SETTINGS = {'task': 'transcribe', 'language': 'ar', 'vad_filter': False, 'condition_on_previous_text': False, 'beam_size': 5}


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, request, fp, code, message, headers, newurl):
        raise ValueError('Refusing a redirect of the authenticated Workers AI upload')


def response_info(reply):
    result = reply['result']
    info = result.get('transcription_info')
    if not isinstance(info, dict) or not re.fullmatch(r'[a-z]{2,3}', info.get('language', '')):
        raise ValueError('Turbo response lacks documented language metadata')
    metadata = {'language': info['language'], 'segment_count': len(result['segments'])}
    for key in ('language_probability', 'duration', 'duration_after_vad'):
        value = info.get(key)
        if type(value) not in (int, float) or not math.isfinite(value) or value < 0:
            raise ValueError('Turbo response has missing/invalid numeric metadata: ' + key)
        metadata[key] = value
    return metadata


def request_json(payload, timeout=60, content_length=None, response_directory=None):
    account = os.environ.get('CLOUDFLARE_ACCOUNT_ID', '')
    token = os.environ.get('CLOUDFLARE_AI_TOKEN', '')
    if not re.fullmatch(r'[a-f0-9]{32}', account):
        raise ValueError('Inject a 32-character CLOUDFLARE_ACCOUNT_ID through the explicit fnox configuration')
    if not re.fullmatch(r'[A-Za-z0-9._-]{20,512}', token):
        raise ValueError('Inject CLOUDFLARE_AI_TOKEN with Workers AI scope through fnox; a DNS token is not assumed suitable')
    headers = {'Authorization': f'Bearer {token}', 'Content-Type': 'application/json'}
    if content_length is not None:
        if type(content_length) is not int or not 0 < content_length < 100_000_000:
            raise ValueError('Explicit streamed request body must be below 100,000,000 bytes')
        headers['Content-Length'] = str(content_length)
    request = Request(f'https://api.cloudflare.com/client/v4/accounts/{account}/ai/run/{MODEL}', data=payload,
                      headers=headers, method='POST')
    try:
        with build_opener(NoRedirect()).open(request, timeout=timeout) as response:
            body = capture(response, response_directory) if response_directory else response.read(4 * 1024 * 1024 + 1)
    except HTTPError as error:
        status = error.code
        if response_directory:
            capture(error, response_directory)
        error.close()
        retention = 'raw service response retained privately' if response_directory else 'no raw response retained'
        raise ValueError(f'Workers AI returned HTTP {status}; {retention}; no automatic retry is made') from None
    except (URLError, TimeoutError):
        raise ValueError('Workers AI transport failed; request may have been processed. Inspect usage before retrying') from None
    if len(body) > 4 * 1024 * 1024:
        raise ValueError('Workers AI response exceeds the 4 MiB inspection bound')
    try:
        return json.loads(body)
    except (UnicodeError, json.JSONDecodeError):
        retention = 'raw service bytes retained privately' if response_directory else 'no raw response retained'
        raise ValueError('Workers AI returned malformed JSON; ' + retention) from None


def infer(raw, response_directory=None):
    # Turbo uses JSON/base64, unlike the older Whisper binary endpoint. No source Quran text is sent
    # as a prompt/prefix: compare the unconditioned ASR observations with the unchanged import locally.
    payload = json.dumps({'audio': base64.b64encode(raw).decode('ascii'), **SETTINGS}).encode()
    return request_json(payload, response_directory=response_directory)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--audio', type=Path, required=True)
    parser.add_argument('--rights-reference', required=True, help='reviewed HTTPS permission source or self-generated: fixture description')
    parser.add_argument('--out', type=Path, required=True, help='new directory below Scratch/Audit; created only with --execute')
    parser.add_argument('--input-receipt', type=Path, help='prepare.py provenance for exact, unchanged source comparison')
    parser.add_argument('--maximum-seconds', type=int, choices=(30, 45, 180, 300), default=30)
    parser.add_argument('--comparison-mode', choices=('distances', 'anchors'), default='distances',
                        help='explicit anchors mode skips the quadratic codepoint-distance matrix for longer windows')
    parser.add_argument('--execute', action='store_true', help='explicitly send this one clip; consumes account inference quota')
    args = parser.parse_args()
    reference = args.rights_reference
    url = urlsplit(reference)
    fixture = reference.startswith('self-generated:') and bool(reference.removeprefix('self-generated:').strip())
    public_link = url.scheme == 'https' and bool(url.hostname) and not any((url.username, url.password, url.query, url.fragment))
    if not (fixture or public_link) or any(char in reference for char in '\r\n'):
        parser.error('Use a public HTTPS permission link without credentials/query, or self-generated: with a fixture description')
    output = args.out.resolve()
    audit = (REPO / 'Scratch/Audit').resolve()
    if output == audit or not output.is_relative_to(audit) or args.out.is_symlink() or output.exists():
        parser.error('Unreviewed timing output needs a new directory strictly below Scratch/Audit')
    raw, source = clip(args.audio, args.maximum_seconds)
    context = prepared(args.input_receipt, source) if args.input_receipt else None
    plan = {'model': MODEL, 'source': source, 'rights_reference': args.rights_reference,
            'created_utc': datetime.now(timezone.utc).isoformat(), 'hosted_weight_version': 'not exposed/pinned by this probe',
            'maximum_audio_seconds': args.maximum_seconds, 'comparison_mode': args.comparison_mode,
            'estimated_model_cost_usd': source['duration_seconds'] / 60 * RATE_PER_MINUTE,
            'rate_checked': '2026-10-27', 'network_requested': args.execute,
            'settings': SETTINGS, 'scope': 'unreviewed observations and optional exact reference matching; no app import'}
    if context:
        plan['prepared_recording'] = context[1]['recording']
        plan['reference_source'] = context[1]['reference']['source']
    print(json.dumps(plan, indent=2), flush=True)
    if not args.execute:
        return
    originals = [('API_Inputs', args.audio, source)]
    if context:
        receipt = context[1]
        originals.extend([('Audio', asset(receipt['recording']['path']), receipt['recording']),
                          ('Arabic', asset(receipt['reference']['source']['path']), receipt['reference']['source'])])
        # Per-ayah originals have no publisher boundary labels. Their absence stays explicit rather
        # than borrowing a different recording's timings as supposed acoustic ground truth.
        if receipt['format'] != 'speech-timing-ayah/v1':
            originals.append(('Published_Timings', asset(receipt['published_ayah_timing']['path']), receipt['published_ayah_timing']))
    cached = create_cache(plan, originals)
    if context:
        cache_write(cached / 'Request/input.json', context[1])
    for name in ('cloudflare.py', 'audio.py', 'reference.py', 'compare.py', 'result.py', 'Archive/cache.py'):
        destination = cached / 'Request' / (name.replace('/', '_') + '.source')
        with destination.open('xb') as file:
            file.write((Path(__file__).resolve().parent / name).read_bytes())
            file.flush(); os.fsync(file.fileno())
    print('Uploading one explicit clip; automatic retries are disabled.', flush=True)
    output.mkdir(parents=True)
    def retain_analysis(name, value):
        cache_write(output / name, value)
        cache_write(cached / 'Analysis' / name, value)
    # Keep a safe request receipt even if capability validation fails; never retry a paid call just
    # because its response could not be adopted. Raw output is separate in the private paid cache.
    with (output / 'request.json').open('x') as file:
        file.write(json.dumps(plan, indent=2) + '\n')
    started = time.monotonic()
    reply = infer(raw, cached / 'Response')
    units = word_units(reply)
    audit = timing_audit(units, source['duration_seconds'])
    retain_analysis('timing_audit.json', audit)
    metadata = response_info(reply)
    retain_analysis('response_info.json', {'metadata': metadata, 'request_elapsed_seconds': time.monotonic() - started})
    # Invalid times remain quarantined numeric observations. Lexical analysis may still explain the
    # failure, but cannot promote those intervals to the validated candidate format.
    observations = word_times(units, source['duration_seconds']) if audit['valid'] else audit['observations']
    comparison = compare(*context, units, observations, include_distances=args.comparison_mode == 'distances') if context else None
    if comparison is not None:
        comparison['timing_validation_passed'] = audit['valid']
        retain_analysis('comparison.json', comparison)
    if not audit['valid']:
        raise ValueError('Returned timings were rejected; numeric audit/comparison retained. ' + audit['strict_error'])
    candidate = {'format': 'speech-timing-observations/v1', 'review_required': True, **plan, 'observations': observations}
    candidate['response_info'] = metadata
    candidate['request_elapsed_seconds'] = time.monotonic() - started
    # A fresh directory prevents an interrupted or second run from replacing an earlier candidate.
    retain_analysis('candidate.json', candidate)
    if comparison is not None:
        print(json.dumps({key: comparison[key] for key in ('canonical_word_count', 'observed_word_units',
                                                         'exact_sequence_matches', 'unambiguous_exact_anchors')}, indent=2))
    print(f'Retained {len(observations)} numeric observations; review required. No timing approved for the app.', flush=True)


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError) as error:
        # Do not surface urllib headers, raw model text or a secret-bearing request representation.
        message = str(error) if isinstance(error, ValueError) else f'Local/transport operation failed ({type(error).__name__})'
        sys.exit(f'Timing pilot stopped: {message}')
