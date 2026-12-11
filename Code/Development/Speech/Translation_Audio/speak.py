#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Preflight or run the speech of one surah of a held translation through OpenRouter's HeyGen Voice Turbo (free).

Default is an offline preflight: no key, no network, no output folder. It prints the exact text each request
would carry, so the owner can see it before anything is sent. --execute sends one request per ayah and voice,
with OPENROUTER_API_KEY injected by fnox, and keeps each answer as `<voice>/<SSS><AAA>.pcm` (the raw bytes the
service sent), a playable `<SSS><AAA>.wav` copy of the same samples, and a receipt.
The translation text is sent exactly as imported (brackets included) and is never written to the receipt.
"""
import argparse
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import re
import time
from urllib.error import HTTPError, URLError
from urllib.request import HTTPRedirectHandler, Request, build_opener
import wave

from run_folder import OUT_ROOT, new_run_folder
from translation import ayahs, bracket_count

ENDPOINT = 'https://openrouter.ai/api/v1/audio/speech'
# Owner-chosen 2026-10-29: the FREE listing. The same id without ":free" is the paid one ($4 per million input tokens),
# and OpenRouter's llms.txt page for the model shows that id under a "(free)" title, so never drop the suffix.
MODEL = 'heygen/heygen-voice-1-turbo:free'
VOICES = ('nadine', 'tabitha', 'bram', 'gareth', 'noelle', 'meredith', 'sabrina', 'lucian', 'weston', 'vincent')
# The service accepts only pcm (it answers 400 to mp3 although the doc lists it). Header seen 2026-10-29; the docs say
# 16-bit little-endian. The rate is read from the answer's own header and must match, a different one is a hard error.
PCM_CONTENT_TYPE = 'audio/pcm;rate=44100;channels=1'
SAMPLE_RATE = 44100
MAX_AUDIO_BYTES = 20 * 1024 * 1024
PAUSE_SECONDS = 1  # Gentle on the free allowance (50 free-model requests a day on this key).


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, request, fp, code, message, headers, newurl):
        raise ValueError('Refusing a redirect of the authenticated speech request')


def error_detail(error):
    try:
        return json.loads(error.read(4096))['error']['message']
    except (ValueError, KeyError, TypeError):
        return 'the error body was not the documented {"error": {"message": ...}} JSON'


def synthesize(key, text, voice):
    """One request, no retry. Returns (raw pcm bytes, generation id). Anything unexpected is a hard error."""
    body = json.dumps({'model': MODEL, 'input': text, 'voice': voice, 'response_format': 'pcm'}).encode()
    request = Request(ENDPOINT, data=body, method='POST',
                      headers={'Authorization': f'Bearer {key}', 'Content-Type': 'application/json'})
    try:
        with build_opener(NoRedirect()).open(request, timeout=120) as response:
            audio = response.read(MAX_AUDIO_BYTES + 1)
            content_type = response.headers.get('Content-Type')
            generation = response.headers.get('X-Generation-Id')
    except HTTPError as error:
        status, detail = error.code, error_detail(error)
        error.close()
        raise ValueError(f'OpenRouter returned HTTP {status}: {detail}. Failed generations are not billed; no automatic retry is made') from None
    except (URLError, TimeoutError):
        raise ValueError('OpenRouter transport failed; the request may have been processed. Look at the activity page before retrying') from None
    if len(audio) > MAX_AUDIO_BYTES:
        raise ValueError('The audio answer exceeds the 20 MiB bound for one ayah')
    if content_type != PCM_CONTENT_TYPE:
        raise ValueError(f'Expected Content-Type {PCM_CONTENT_TYPE}, the service sent {content_type}')
    # 16-bit samples come in pairs of bytes; an odd or empty answer is not audio we can play.
    if not audio or len(audio) % 2:
        raise ValueError(f'The pcm answer has {len(audio)} bytes, not a whole number of 16-bit samples')
    if not generation:
        raise ValueError('The answer carries no X-Generation-Id, so it cannot be found in the billing activity')
    return audio, generation


def write_wav(path, pcm):
    """The same samples with a WAV header so any player opens them. The raw .pcm stays the original."""
    with wave.open(str(path), 'wb') as handle:
        handle.setnchannels(1)
        handle.setsampwidth(2)
        handle.setframerate(SAMPLE_RATE)
        handle.writeframes(pcm)
    path.chmod(0o444)


def injected_key():
    key = os.environ.get('OPENROUTER_API_KEY', '')
    if not re.fullmatch(r'\S{20,512}', key):
        raise ValueError('Inject OPENROUTER_API_KEY through fnox: fnox exec -c Code/Secrets/openrouter.toml -- <this command>')
    return key


def preflight(args, digest, found):
    print(f'translation {args.translation} (checksum ok, sha256 {digest[:12]}...) surah {args.surah}: {len(found)} ayahs')
    print(f'model {MODEL}, voices {", ".join(args.voice)}, format pcm, {len(found) * len(args.voice)} requests, out {args.out}')
    for ayah, text in found:
        print(f'\n{args.surah}:{ayah}  chars={len(text)}  bracket_chars={bracket_count(text)}\n  {text}')
    print('\nOffline preflight only. Nothing was sent. Add --execute with the key injected to send these requests.')


def execute(args, digest, found):
    key = injected_key()
    receipt = {'model': MODEL, 'content_type': PCM_CONTENT_TYPE, 'translation': args.translation, 'translation_sha256': digest,
               'surah': args.surah, 'created_utc': datetime.now(timezone.utc).isoformat(timespec='seconds'), 'clips': []}
    first = True
    for voice in args.voice:
        for ayah, text in found:
            if not first:
                time.sleep(PAUSE_SECONDS)
            first = False
            audio, generation = synthesize(key, text, voice)
            stem = args.out / voice / f'{args.surah:03d}{ayah:03d}'
            # The folder appears with the first clip, so a rejected first request leaves nothing behind to rename.
            stem.parent.mkdir(parents=True, exist_ok=True)
            with open(stem.with_suffix('.pcm'), 'xb') as handle:  # never overwrites
                handle.write(audio)
            stem.with_suffix('.pcm').chmod(0o444)
            write_wav(stem.with_suffix('.wav'), audio)
            receipt['clips'].append({
                'voice': voice, 'ayah': ayah, 'file': f'{voice}/{stem.name}.pcm', 'bytes': len(audio),
                'seconds': round(len(audio) / 2 / SAMPLE_RATE, 3), 'audio_sha256': hashlib.sha256(audio).hexdigest(),
                'generation_id': generation, 'text_sha256': hashlib.sha256(text.encode('utf-8')).hexdigest(),
                'text_chars': len(text), 'bracket_chars': bracket_count(text)})
            # Rewritten after every clip so a stop halfway still leaves a record of what was generated.
            (args.out / 'receipt.json').write_text(json.dumps(receipt, indent=1) + '\n', encoding='utf-8')
            print(f'{voice} {args.surah}:{ayah} -> {stem.name}.wav ({receipt["clips"][-1]["seconds"]} s, generation {generation})')


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--translation', required=True, help='Tanzil id of a held translation, for example en.sahih')
    parser.add_argument('--surah', type=int, required=True)
    parser.add_argument('--voice', nargs='+', choices=VOICES, required=True, help='one or more voices; each gets its own folder')
    parser.add_argument('--out', type=Path, required=True, help=f'new folder below {OUT_ROOT}')
    parser.add_argument('--execute', action='store_true', help='send the requests; needs the key and uses the free allowance')
    args = parser.parse_args()
    args.out = new_run_folder(args.out)
    digest, found = ayahs(args.translation, args.surah)
    (execute if args.execute else preflight)(args, digest, found)


if __name__ == '__main__':
    main()
