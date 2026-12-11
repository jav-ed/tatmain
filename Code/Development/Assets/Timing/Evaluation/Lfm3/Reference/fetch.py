#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Freeze and acquire the exact original-format LFM3 reference snapshot, never demonstration assets or app data."""
import argparse
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import shutil
import sys
import urllib.request

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
from acquire import check
from Acquisition.transfer import download
from Archive.cache import ROOT, private_directory, write

MODEL = 'LiquidAI/LFM3-Audio-2B'
REVISION = '9d49701c372d6011d900f6abb40c6b296fb706dd'
FOLDER = ROOT / 'Models/Lfm3_Audio' / REVISION
DEFINITION = HERE / 'model.json'
LICENCE = '4d28ca14dedc0b3d0fcc2b3339f0e79931faa33874f3d24f522183a8fc70068c'


def selected(name):
    path = PurePosixPath(name)
    if path.is_absolute() or '..' in path.parts:
        raise ValueError('Reference metadata includes a path outside the model snapshot')
    if len(path.parts) == 1:
        return name in ('LICENSE', 'README.md', 'model.safetensors') or path.suffix in ('.py', '.json', '.jinja')
    return path.parts[0] == 'audio_tokenizer' and path.suffix in ('.safetensors', '.json', '.py')


def resolve():
    if DEFINITION.exists():
        raise ValueError('The reference definition is already frozen; verify or acquire it, never replace it silently')
    private_directory(FOLDER)
    metadata_path = FOLDER / 'metadata.raw.json'
    metadata_url = f'https://huggingface.co/api/models/{MODEL}/revision/{REVISION}?blobs=true'
    if not metadata_path.exists():
        with urllib.request.urlopen(metadata_url, timeout=40) as response:
            raw = response.read(2_000_001)
        metadata_path.write_bytes(raw)
        if len(raw) > 2_000_000:
            raise ValueError('Reference metadata exceeded its bound; captured data may be partial')
    metadata = json.loads(metadata_path.read_bytes())
    if metadata['sha'] != REVISION:
        raise ValueError('Reference metadata does not identify the reviewed immutable base revision')
    entries = []
    for row in metadata['siblings']:
        name = row['rfilename']
        if not selected(name):
            continue
        target = FOLDER / name
        url = f'https://huggingface.co/{MODEL}/resolve/{REVISION}/{name}'
        if 'lfs' in row:
            size, checksum = row['lfs']['size'], row['lfs']['sha256']
            if size != row['size']:
                raise ValueError('LFS and repository size disagree: ' + name)
        else:
            size = row['size']
            if not 0 < size <= 2_000_000:
                raise ValueError('Unusually large non-LFS reference file needs explicit review: ' + name)
            if not target.exists():
                download(url, target, max_bytes=size)
            raw = target.read_bytes()
            git_object = b'blob ' + str(len(raw)).encode('ascii') + b'\0' + raw
            if len(raw) != size or hashlib.sha1(git_object).hexdigest() != row['blobId']:
                raise ValueError('Reference source differs from its immutable Git object: ' + name)
            checksum = hashlib.sha256(raw).hexdigest()
            os.chmod(target, 0o444)
        entries.append({'name': name, 'url': url, 'bytes': size, 'sha256': checksum})
    names = {entry['name'] for entry in entries}
    if not {'LICENSE', 'model.safetensors', 'tokenizer.json', 'audio_tokenizer/model.safetensors'} <= names:
        raise ValueError('Reference snapshot lacks its licence, full weights, tokenizer or codec')
    licence = next(entry for entry in entries if entry['name'] == 'LICENSE')
    if licence['sha256'] != LICENCE:
        raise ValueError('The reference licence differs from the reviewed research licence')
    value = {'format': 'lfm3-native-reference/v1', 'model': MODEL, 'revision': REVISION,
             'licence_scope': 'private noncommercial research comparison only', 'licence_sha256': LICENCE,
             'files': entries, 'metadata_source': metadata_url, 'weight_checksum_source': 'pinned Hugging Face LFS SHA-256',
             'source_checksum_source': 'pinned Git object identity plus retained SHA-256'}
    write(DEFINITION, value)
    return value


def definition():
    value = json.loads(DEFINITION.read_text())
    if value.get('format') != 'lfm3-native-reference/v1' or value['model'] != MODEL or value['revision'] != REVISION:
        raise ValueError('Unexpected native model definition; no different checkpoint is selected')
    if value['licence_sha256'] != LICENCE or value['licence_scope'] != 'private noncommercial research comparison only':
        raise ValueError('Reference definition does not preserve the reviewed licence/scope')
    if sum(item['bytes'] for item in value['files']) > 6_000_000_000:
        raise ValueError('Reference snapshot exceeds its reviewed 6 GB download bound')
    for item in value['files']:
        if not selected(item['name']) or not item['url'].startswith(f'https://huggingface.co/{MODEL}/resolve/{REVISION}/'):
            raise ValueError('Reference definition includes an unreviewed path or source URL')
    return value


def verify(value):
    for item in value['files']:
        check(FOLDER / item['name'], item)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    actions = parser.add_mutually_exclusive_group()
    actions.add_argument('--resolve', action='store_true', help='freeze exact upstream identities and small source files; no weights')
    actions.add_argument('--execute', action='store_true', help='acquire/reuse and checksum-verify the explicit original-format snapshot')
    actions.add_argument('--verify', action='store_true', help='verify every pinned file offline')
    args = parser.parse_args()
    os.umask(0o077)
    value = resolve() if args.resolve else definition()
    print(json.dumps({'model': MODEL, 'revision': REVISION, 'directory': str(FOLDER),
                      'files': len(value['files']), 'total_bytes': sum(item['bytes'] for item in value['files'])}, indent=2), flush=True)
    if args.execute:
        private_directory(FOLDER)
        remaining = sum(item['bytes'] for item in value['files'] if not (FOLDER / item['name']).exists())
        if shutil.disk_usage(FOLDER).free < remaining + 2_000_000_000:
            raise ValueError('Insufficient disk space for reference acquisition and runtime headroom')
        for item in value['files']:
            target = FOLDER / item['name']
            if not target.exists():
                download(item['url'], target, max_bytes=item['bytes'])
            check(target, item)
            with target.open('rb') as file:
                os.fsync(file.fileno())
            os.chmod(target, 0o444)
            print('Verified ' + item['name'], flush=True)
        receipt = {'format': 'lfm3-native-acquisition/v1', 'definition': value}
        acquisition = FOLDER / 'acquisition.json'
        if acquisition.exists():
            if json.loads(acquisition.read_text()) != receipt:
                raise ValueError('Existing acquisition receipt differs from the pinned reference definition')
        else:
            write(acquisition, receipt)
    if args.verify:
        verify(value)
        print('All original-format model files verified offline', flush=True)


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError) as error:
        sys.exit('LFM3 reference acquisition stopped: ' + str(error))
