#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Audit native streaming against an explicit APK; read only, nothing on the device is changed.

catalogue --apk FILE --reciter ID --surah N: read pinned audio metadata (address and size), no device or network.
status: additionally verify installed APK bytes and report permanent-file presence and temporary cache payload sizes.
The recordings are the providers' and carry no hash, so they are held by size; the byte-flip integrity check was removed on 2026-11-01.
The workflow and limitations live in Project_Manag/Docs/Setup/App_Skills/Device_Checks/recitation_Streaming.md.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import shlex
import subprocess
import sys

# The generic phone tools stay in the app-skills skill; this check is the app's own.
SKILL_CODE = Path(__file__).resolve().parents[4] / ".agents/skills/app-skills/Code"
sys.path.extend([str(SKILL_CODE), str(SKILL_CODE / "Device")])
from adb_tools import adb, pick_serial, verify_installed_apk
from machine import ADB, app
from artifact import original

PACKAGE = app('android', 'package')
BLOB = re.compile(r'cache/recitation-audio/(?:[0-9]+/)?[0-9]+\.[0-9]+\.[0-9]+\.v3\.exo')


def private(serial, command, *, check=True):
    # shell -T preserves binary bytes and the remote exit status; exec-out reports zero even for a failed test.
    result = subprocess.run([ADB, '-s', serial, 'shell', '-T', 'run-as', PACKAGE, 'sh', '-c', shlex.quote(command)],
                            capture_output=True, timeout=45)
    if check and result.returncode:
        raise ValueError(f'Private cache command failed: exit={result.returncode}, error={result.stderr[:2048]!r}')
    return result


def blobs(serial):
    present = private(serial, 'test -d cache/recitation-audio', check=False)
    if present.returncode == 1:
        return []
    if present.returncode:
        raise ValueError(f'Cannot inspect native cache: {present.stderr[:2048]!r}')
    rows = private(serial, "find cache/recitation-audio -type f -name '*.v3.exo' -exec stat -c '%n|%s' {} +").stdout.decode().splitlines()
    result = []
    for row in rows:
        path, size = row.split('|')
        if not BLOB.fullmatch(path) or not size.isdigit():
            raise ValueError(f'Unexpected temporary audio blob: {row}')
        result.append({'path': path, 'bytes': int(size)})
    return result


def status(serial, source, verify_original=False):
    path = f'/sdcard/Android/data/{PACKAGE}/files/{source["installed_path"]}'
    found = subprocess.run([ADB, '-s', serial, 'shell', 'test', '-f', path], capture_output=True, timeout=20)
    if found.returncode not in (0, 1) or found.stderr:
        raise ValueError(f'Cannot inspect permanent audio: exit={found.returncode}, error={found.stderr[:2048]!r}')
    cached = blobs(serial)
    result = {'installed_original_exists': found.returncode == 0, 'cache_payload_bytes': sum(row['bytes'] for row in cached),
              'cache_blobs': cached, 'source': source}
    if source['timing_url'] is not None:
        size = source['timing_bytes']
        if not 0 < size <= 4 * 1024 * 1024:
            raise ValueError('Timing cache inspection needs a bounded pinned size')
        # The app names a cached response by the hash of its address and size (StreamTimings.nameOf), with a leading "u".
        name = 'u' + hashlib.sha256(f"{source['timing_url']}|{size}".encode()).hexdigest()
        timing_path = f'cache/recitation-times/{name}.json'
        present = private(serial, f'test -f {timing_path}', check=False)
        if present.returncode not in (0, 1):
            raise ValueError(f'Cannot inspect timing cache: {present.stderr!r}')
        result['timing_cache_exists'] = present.returncode == 0
        if present.returncode == 0:
            raw = private(serial, f'cat {timing_path}').stdout
            if len(raw) != size:
                raise ValueError(f'Cached timing size differs: expected={size}, received={len(raw)}')
            result['timing_cache_bytes'] = len(raw)
    if verify_original:
        if found.returncode:
            raise ValueError('The explicit permanent-original verification requires an existing original')
        size = subprocess.run([ADB, '-s', serial, 'shell', 'stat', '-c', '%s', shlex.quote(path)], capture_output=True, timeout=30)
        if size.returncode or int(size.stdout.strip() or -1) != source['bytes']:
            raise ValueError(f'Installed original differs from its pinned size: path={path}, expected={source["bytes"]}, received={size.stdout.strip()!r}')
        result['installed_original_bytes'] = source['bytes']
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('action', choices=['catalogue', 'status'])
    parser.add_argument('--apk', required=True, type=Path)
    parser.add_argument('--reciter', required=True)
    parser.add_argument('--surah', required=True, type=int)
    parser.add_argument('--ayah', type=int, help='inspect one pinned original from a per-ayah reciter')
    parser.add_argument('--device')
    parser.add_argument('--verify-installed-original', action='store_true', help='status only: require this existing permanent original and compare its size')
    parser.add_argument('--out', type=Path)
    args = parser.parse_args()
    if args.verify_installed_original and args.action != 'status':
        parser.error('--verify-installed-original requires status')
    source = original(args.apk, args.reciter, args.surah, args.ayah)
    result = {'source': source}
    if args.action != 'catalogue':
        serial = pick_serial(args.device)
        installed = verify_installed_apk(serial, args.apk, PACKAGE)
        result = status(serial, source, args.verify_installed_original)
        result.update(device=serial, installed_apk_sha256=installed)
    if args.out:
        args.out.parent.mkdir(parents=True, exist_ok=True)
        args.out.write_text(json.dumps(result, indent=2) + '\n')
    print(json.dumps(result, indent=2))


if __name__ == '__main__':
    main()
