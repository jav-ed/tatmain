#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Remove only this investigation's downloaded models, clean reference clones and isolated environment; preserve evidence."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess

REPO = Path(__file__).resolve().parents[4]
PRIVATE = REPO / 'Local_Data'
BASELINE = PRIVATE / 'Speech/Lfm3/ordinary_ar_de_en_20261028'
AUDIT = PRIVATE / 'Speech/Lfm3/Audits/removal_20261028'


def digest(path):
    result = hashlib.sha256()
    with path.open('rb') as file:
        for block in iter(lambda: file.read(1024 * 1024), b''): result.update(block)
    return result.hexdigest()


def write(path, value):
    with path.open('x') as file:
        json.dump(value, file, indent=2, allow_nan=False)
        file.write('\n'); file.flush(); os.fsync(file.fileno())


def evidence():
    roots = [PRIVATE / 'Audio_Timing/Cloudflare', PRIVATE / 'Audio_Timing/Originals',
             PRIVATE / 'Audio_Timing/Liquid/Lfm3_Audio', BASELINE]
    return {str(path.relative_to(REPO)): {'bytes': path.stat().st_size, 'sha256': digest(path)}
            for root in roots for path in sorted(root.rglob('*')) if path.is_file()}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--execute', action='store_true', help='perform the owner-requested bounded removal')
    options = parser.parse_args()
    runtime = json.loads((BASELINE / 'Request/Runtime/runtime.json').read_text())
    env = Path(runtime['python']).parent.parent
    expected = Path.home() / '.cache/uv/environments-v2'
    if env.parent != expected or not env.name.startswith('infer-'):
        raise ValueError('Saved runtime is outside the exact isolated LFM3 environment boundary')
    targets = [PRIVATE / 'Audio_Timing/Models/Lfm3_Audio',
               PRIVATE / 'Audio_Timing/Runtimes/Lfm3_Reference', REPO / 'Repos/lfm3-audio',
               REPO / 'Repos/llama.cpp', env]
    for target in targets:
        if target.is_symlink() or not target.is_dir():
            raise ValueError('Removal target is absent, a symlink or not a directory: ' + str(target))
    for target in targets[2:4]:
        state = subprocess.run(['git', '-C', str(target), 'status', '--porcelain'],
                               capture_output=True, check=True, text=True)
        if state.stdout.strip():
            raise ValueError('Reference clone contains changes; preserve them before removal: ' + str(target))
    for entry in Path('/proc').iterdir():
        if not entry.name.isdigit(): continue
        try: command = (entry / 'cmdline').read_bytes()
        except (FileNotFoundError, PermissionError, ProcessLookupError): continue
        if any(str(target).encode() in command for target in targets):
            raise ValueError('A process still refers to a removal target; no files removed, PID ' + entry.name)
    print(json.dumps({'execute': options.execute, 'targets': list(map(str, targets)),
                      'preserve': 'all originals, Cloudflare evidence, LFM3 outputs, authored text, code and docs',
                      'shared_python_and_package_caches': 'preserved'}, indent=2), flush=True)
    if not options.execute: return
    os.umask(0o077)
    AUDIT.mkdir(mode=0o700)
    before = evidence()
    write(AUDIT / 'preserved_before.json', before)
    write(AUDIT / 'request.json', {'owner_requested': True, 'utc': datetime.now(timezone.utc).isoformat(),
                                  'targets': list(map(str, targets)), 'script_sha256': digest(Path(__file__))})
    manifests = AUDIT / 'Model_Manifests'
    manifests.mkdir(mode=0o700)
    # Keep identities/licences/transfer receipts after weights disappear; model outputs and originals
    # remain in their existing private locations and are checked byte-for-byte after deletion.
    model_root = targets[0]
    for path in sorted(model_root.glob('*/*')):
        if path.is_file() and (path.suffix == '.json' or path.name == 'LICENSE'):
            destination = manifests / (path.parent.name + '_' + path.name)
            shutil.copyfile(path, destination)
    free_before = shutil.disk_usage(REPO).free
    for target in targets:
        shutil.rmtree(target)
        with (AUDIT / 'removed.jsonl').open('a') as file:
            file.write(json.dumps({'path': str(target), 'absent_after': not target.exists()}) + '\n')
            file.flush(); os.fsync(file.fileno())
    after = evidence()
    if before != after:
        raise ValueError('Protected evidence changed during cleanup; inspect retained manifests immediately')
    result = {'complete': True, 'preserved_files_verified': len(after),
              'freed_bytes_observed': shutil.disk_usage(REPO).free - free_before,
              'all_requested_targets_absent': all(not path.exists() for path in targets),
              'shared_python_and_package_caches': 'preserved'}
    write(AUDIT / 'result.json', result)
    print(json.dumps(result, indent=2))


if __name__ == '__main__':
    main()
