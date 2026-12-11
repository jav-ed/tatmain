#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Preflight or run the speech of one surah of a held translation with Kokoro, through the TTS repository's generator.

Kokoro (Apache-2.0 weights) runs locally. The generator in the TTS repository owns the model cache and the
requirements (eSpeak NG, CUDA), so this script only hands it the exact text of one ayah at a time, taken from the
manifest-checked translation file, and keeps one WAV per ayah and voice below Local_Data/Speech/Translation_Audio/.
Default is an offline preview that prints what would run. --execute runs the generator; no key, no network once the
model files are cached. The text is never written to the receipt. The generator trims only the whitespace around it.
"""
import argparse
from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path
import subprocess
import wave

from run_folder import OUT_ROOT, new_run_folder
from translation import ayahs, bracket_count

MODEL = 'Kokoro v1.0 (Apache-2.0 weights) through the TTS repository generator'


def clip_facts(path):
    """Sample rate and seconds of a WAV; a format the wave module cannot read is a hard error."""
    with wave.open(str(path)) as handle:
        return handle.getframerate(), handle.getnframes() / handle.getframerate()


def preview(args, digest, found):
    print(f'translation {args.translation} (checksum ok, sha256 {digest[:12]}...) surah {args.surah}: {len(found)} ayahs')
    print(f'voices {", ".join(args.voice)}, language {args.language}, device {args.device}, {len(found) * len(args.voice)} runs, out {args.out}')
    for ayah, text in found:
        print(f'\n{args.surah}:{ayah}  chars={len(text)}  bracket_chars={bracket_count(text)}\n  {text}')
    print(f'\nOffline preview only. Each run is: uv run {args.generator} <ayah text file> <clip.wav> --voice <voice> --language {args.language} --device {args.device}')


def execute(args, digest, found):
    receipt = {'model': MODEL, 'generator_sha256': hashlib.sha256(args.generator.read_bytes()).hexdigest(),
               'language': args.language, 'device': args.device, 'translation': args.translation, 'translation_sha256': digest,
               'surah': args.surah, 'created_utc': datetime.now(timezone.utc).isoformat(timespec='seconds'), 'clips': []}
    inputs = args.out / 'Input'
    inputs.mkdir(parents=True)
    for ayah, text in found:
        # Exactly the imported text, nothing added; the generator is the only reader of these files.
        source = inputs / f'{args.surah:03d}{ayah:03d}.txt'
        source.write_text(text, encoding='utf-8')
        source.chmod(0o444)
    for voice in args.voice:
        (args.out / voice).mkdir()
        for ayah, text in found:
            stem = f'{args.surah:03d}{ayah:03d}'
            clip = args.out / voice / f'{stem}.wav'
            command = ['uv', 'run', str(args.generator), str(inputs / f'{stem}.txt'), str(clip),
                       '--voice', voice, '--language', args.language, '--device', args.device]
            result = subprocess.run(command, capture_output=True, text=True)
            if result.returncode != 0:
                raise RuntimeError(f'Kokoro generator failed for {voice} {args.surah}:{ayah} (exit {result.returncode}): '
                                   f'{(result.stdout + result.stderr).strip()[-900:]}')
            clip.chmod(0o444)
            rate, seconds = clip_facts(clip)
            receipt['clips'].append({'voice': voice, 'ayah': ayah, 'file': f'{voice}/{clip.name}', 'sample_rate': rate,
                                     'seconds': round(seconds, 3), 'audio_sha256': hashlib.sha256(clip.read_bytes()).hexdigest(),
                                     'text_sha256': hashlib.sha256(text.encode('utf-8')).hexdigest(), 'text_chars': len(text),
                                     'bracket_chars': bracket_count(text)})
            # Rewritten after every clip so a stop halfway still leaves a record of what was generated.
            (args.out / 'receipt.json').write_text(json.dumps(receipt, indent=1) + '\n', encoding='utf-8')
            print(f'{voice} {args.surah}:{ayah} -> {clip.name} ({round(seconds, 2)} s at {rate} Hz)')


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--translation', required=True, help='Tanzil id of a held translation, for example en.pickthall')
    parser.add_argument('--surah', type=int, required=True)
    parser.add_argument('--voice', nargs='+', required=True, help='Kokoro voice ids, for example am_michael af_bella; the generator rejects unknown ones')
    parser.add_argument('--generator', type=Path, required=True, help='path to Code/Kokoro/generate_Narration.py in the TTS repository')
    parser.add_argument('--language', default='en-us', help='phonemizer code: en-us for American voices, en-gb for British ones')
    parser.add_argument('--device', choices=('cuda', 'cpu'), default='cuda')
    parser.add_argument('--out', type=Path, required=True, help=f'new folder below {OUT_ROOT}')
    parser.add_argument('--execute', action='store_true', help='run the generator for every ayah and voice')
    args = parser.parse_args()
    args.out = new_run_folder(args.out)
    if not args.generator.is_file():
        raise FileNotFoundError(f'{args.generator} is not a file; point --generator at generate_Narration.py in the TTS repository')
    digest, found = ayahs(args.translation, args.surah)
    (execute if args.execute else preview)(args, digest, found)


if __name__ == '__main__':
    main()
