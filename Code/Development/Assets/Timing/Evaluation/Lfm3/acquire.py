#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Acquire the reviewed, pinned local LFM3 pilot files; reuse the project's resumable transfer pipeline."""
import argparse
import json
import os
from pathlib import Path
import platform
import re
import shutil
import subprocess
import sys
import tarfile

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parents[1]))
sys.path.insert(0, str(HERE.parents[2]))
import assets_library  # noqa: F401  (puts the tools of Quran_Resources on the import path)
from Acquisition.transfer import download
from Acquisition.state import write_json
from Archive.cache import ROOT, digest, private_directory


def manifest():
    value = json.loads((HERE / 'model.json').read_text())
    if value.get('format') != 'lfm3-local-comparison/v1' or not re.fullmatch('[0-9a-f]{40}', value['revision']):
        raise ValueError('LFM3 acquisition requires the reviewed manifest format and an immutable model revision')
    if value['licence'].get('approved_scope') != 'private noncommercial research comparison only':
        raise ValueError('This acquisition command is approved only for private noncommercial research')
    if {file['role'] for file in value['files']} != {'licence', 'model', 'projector', 'runtime'}:
        raise ValueError('The pinned manifest must identify the licence, model, projector and runtime')
    for file in value['files']:
        if Path(file['name']).name != file['name'] or not re.fullmatch('[0-9a-f]{64}', file['sha256']):
            raise ValueError('Pinned file needs a plain filename and full SHA-256: ' + file['name'])
        if not file['url'].startswith('https://') or not 0 < file['bytes'] < 2_000_000_000:
            raise ValueError('Pinned file exceeds the HTTPS/size contract: ' + file['name'])
    return value


def location(value):
    return ROOT / 'Models/Lfm3_Audio' / value['revision']


def check(path, entry):
    if path.is_symlink() or not path.is_file():
        raise ValueError('Pinned pilot artifact is absent or a symlink: ' + str(path))
    if path.stat().st_size != entry['bytes'] or digest(path) != entry['sha256']:
        raise ValueError('Pinned pilot artifact differs from its upstream size/SHA-256; refusing use: ' + str(path))


def installed(folder):
    receipt = folder / 'runtime.json'
    if not receipt.is_file():
        raise ValueError('The local llama.cpp runtime has no verified installation receipt')
    value = json.loads(receipt.read_text())
    for item in value['files']:
        path = folder / 'Runtime' / item['path']
        if path.is_symlink() or not path.is_file() or digest(path) != item['sha256']:
            raise ValueError('Installed runtime file is missing or changed: ' + str(path))
    binary = folder / 'Runtime' / value['binary']
    if binary.is_symlink() or not binary.is_file() or not os.access(binary, os.X_OK):
        raise ValueError('Verified runtime lacks an executable llama-mtmd-cli')
    return binary, value


def extract(folder, archive):
    target = folder / 'Runtime'
    if target.exists():
        return installed(folder)
    stage = folder / 'Runtime.partial'
    if stage.exists():
        raise ValueError('Interrupted runtime extraction retained for inspection; no automatic deletion/replacement: ' + str(stage))
    private_directory(stage)
    # Only the checksum-verified official archive is unpacked, into a fresh private directory.
    with tarfile.open(archive) as source:
        members = source.getmembers()
        if sum(member.size for member in members) > 1_000_000_000:
            raise ValueError('Runtime archive exceeds its 1 GB extracted-size bound')
        source.extractall(stage, members=members, filter='data')
    binaries = [path for path in stage.rglob('llama-mtmd-cli') if path.is_file() and not path.is_symlink()]
    if len(binaries) != 1:
        raise ValueError('Runtime archive must contain exactly one regular llama-mtmd-cli')
    files = []
    for path in sorted(stage.rglob('*')):
        if path.is_file() and not path.is_symlink():
            files.append({'path': str(path.relative_to(stage)), 'bytes': path.stat().st_size, 'sha256': digest(path)})
    value = {'format': 'lfm3-runtime-installation/v1', 'binary': str(binaries[0].relative_to(stage)), 'files': files}
    stage.rename(target)
    write_json(folder / 'runtime.json', value)
    return installed(folder)


def environment(binary):
    env = dict(os.environ)
    # The official release's sibling shared libraries stay local; no global install or driver changes.
    env['LD_LIBRARY_PATH'] = str(binary.parent)
    env['HF_HUB_OFFLINE'] = '1'
    return env


def probe(binary, env):
    results = {}
    for name, flag in (('version', '--version'), ('devices', '--list-devices'), ('help', '--help')):
        result = subprocess.run([str(binary), flag], env=env, capture_output=True, check=True, timeout=30)
        results[name] = {'stdout': result.stdout, 'stderr': result.stderr}
    return results


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--execute', action='store_true', help='download and verify the explicit pinned artifacts')
    parser.add_argument('--verify', action='store_true', help='verify all retained files without network requests')
    parser.add_argument('--probe', action='store_true', help='inspect the verified local runtime flags/devices without inference')
    args = parser.parse_args()
    if args.execute and args.verify:
        parser.error('Choose acquisition or offline verification, not both')
    value = manifest()
    folder = location(value)
    print(json.dumps({'model': value['model'], 'revision': value['revision'], 'directory': str(folder),
                      'total_download_bytes': sum(item['bytes'] for item in value['files']),
                      'licence_scope': value['licence']['approved_scope']}, indent=2), flush=True)
    if not args.execute and not args.verify and not args.probe:
        return
    if platform.system() != 'Linux' or platform.machine() != 'x86_64':
        raise ValueError('This pinned runtime is specifically Linux x86_64; no alternate binary is selected')
    os.umask(0o077)
    private_directory(folder)
    if args.execute and shutil.disk_usage(folder).free < sum(item['bytes'] for item in value['files']) + 1_000_000_000:
        raise ValueError('Insufficient free space for the pinned acquisition plus extraction headroom')
    for item in value['files']:
        target = folder / item['name']
        if not target.exists() and args.execute:
            download(item['url'], target, max_bytes=item['bytes'])
        check(target, item)
        with target.open('rb') as file:
            os.fsync(file.fileno())
        os.chmod(target, 0o444)
        print('Verified ' + item['name'], flush=True)
    runtime = next(item for item in value['files'] if item['role'] == 'runtime')
    binary, receipt = extract(folder, folder / runtime['name']) if args.execute else installed(folder)
    write_json(folder / 'acquisition.json', {'format': 'lfm3-acquisition/v1', 'manifest': value,
                                           'runtime_binary': str(binary), 'runtime_file_count': len(receipt['files'])})
    if args.probe:
        results = probe(binary, environment(binary))
        for name, result in results.items():
            for stream, raw in result.items():
                (folder / f'probe_{name}.{stream}').write_bytes(raw)
        print((results['version']['stdout'] + results['version']['stderr'] + results['devices']['stdout']).decode('utf-8'))
        print('Full runtime help retained in probe_help.stdout / probe_help.stderr', flush=True)
    print('Acquisition verified; no inference was performed', flush=True)


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError, tarfile.TarError, subprocess.SubprocessError) as error:
        sys.exit('LFM3 acquisition stopped: ' + str(error))
