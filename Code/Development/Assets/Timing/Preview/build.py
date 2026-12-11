#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Build a private, read-only owner preview from exact originals and inspected drafts; never emit an approved timing pack."""
import argparse
from datetime import datetime, timezone, timedelta
import hashlib
import json
from pathlib import Path
import sys

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent/'Review'))
from source import load, ROOT
from Archive.cache import digest, private_directory


def encoded(value):
    return (json.dumps(value, ensure_ascii=False, sort_keys=True, indent=2)+'\n').encode()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--provider-receipt', type=Path, required=True)
    parser.add_argument('--out', type=Path, required=True)
    args = parser.parse_args(); sources = load()
    receipt = json.loads(args.provider_receipt.read_text())
    checked = datetime.fromisoformat(receipt['checked_utc'])
    if (receipt['format'] != 'review-provider-identity/v1' or receipt['mirrored'] is not False
            or receipt['sha256'] != sources.metadata['recording_sha256']
            or receipt['bytes'] != sources.audio.stat().st_size
            or receipt['url'] != 'https://cdn.mp3quran.net/audio/raad-kurdi/r1/005.mp3'
            or not timedelta(0) <= datetime.now(timezone.utc)-checked <= timedelta(days=1)):
        raise ValueError('Preview requires a recent, exact recording identity check of the selected direct provider stream')
    if not sources.metadata['agent_text_review_available'] or not sources.recognition['available']:
        raise ValueError('Preview requires the retained model words and completed agent text-inspection report')
    raw = sources.arabic.read_bytes()
    # Copy the complete imported file, including its original copyright notice; display exact byte slices only.
    lines = raw.splitlines(keepends=True); offset = 0; copyright_start = None
    for line in lines:
        if line.startswith(b'114|6|'):
            copyright_start = offset+len(line)
        offset += len(line)
    if copyright_start is None or copyright_start >= len(raw):
        raise ValueError('The exact source file is missing its retained copyright footer')
    data = {'format':'maidah-private-preview/v1', 'source':sources.metadata,
            'audio':receipt, 'status':'agent_text_inspected; listening_unapproved', 'manual_listening_approvals':0,
            'ayahs':sources.ayahs, 'recognition':sources.recognition, 'copyright_byte_start':copyright_start,
            'provider_receipt_sha256':digest(args.provider_receipt)}
    files = {name:(HERE/'Web'/name).read_bytes() for name in ('index.html','app.js','player.js','style.css')}
    for filename in ('playback.js','recognition.js'):
        files[filename] = (HERE.parent/'Review/Web'/filename).read_bytes()
    files['base.css'] = (HERE.parent/'Review/Web/style.css').read_bytes()
    files['arabic.txt'] = raw; files['data.json'] = encoded(data)
    manifest = {'format':'private-preview-files/v1', 'audience':'password_protected_owner_evaluation',
                'approved_app_publication':False,
                'files':{name:{'bytes':len(value),'sha256':hashlib.sha256(value).hexdigest()} for name,value in sorted(files.items())}}
    manifest_bytes = encoded(manifest); revision = hashlib.sha256(manifest_bytes).hexdigest()
    target = args.out.resolve()/revision
    if not target.is_relative_to((ROOT/'Previews').resolve()) or target.exists():
        raise ValueError('Choose a new private output below Local_Data/Audio_Timing/Previews; existing bundles are immutable')
    private_directory(target)
    for name, value in {**files, 'manifest.json':manifest_bytes}.items():
        path = target/name; path.write_bytes(value); path.chmod(0o400)
    print(json.dumps({'bundle':str(target),'revision':revision,'bytes':sum(len(value) for value in files.values())+len(manifest_bytes),
                      'complete_drafts':sum(row['inspection_start_ms'] is not None and row['inspection_end_ms'] is not None for row in sources.ayahs),
                      'listening_approvals':0,'audio_mirrored':False},indent=2))


if __name__ == '__main__': main()
