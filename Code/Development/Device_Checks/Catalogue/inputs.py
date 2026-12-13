"""Opaque catalogue and receipt identities for native preparation measurements; no text/audio contents are inspected."""
import hashlib
from pathlib import Path
import shlex
import subprocess
import sys
import zipfile

# The generic phone tools stay in the app-skills skill; this check is the app's own.
SKILL_CODE = Path(__file__).resolve().parents[4] / ".agents/skills/app-skills/Code"
sys.path.extend([str(SKILL_CODE)])
from machine import ADB, app

PACKAGE = app('android', 'package')
ACTIVITY = app('android', 'activity')
ROOT = f'/sdcard/Android/data/{PACKAGE}/files/Downloads'


def shell(serial, command, check=True):
    return subprocess.run([ADB, '-s', serial, 'shell', command], capture_output=True, timeout=45, check=check)


def catalogue_identity(apk):
    result = {}
    with zipfile.ZipFile(apk) as archive:
        for suffix in ('/files/downloads/recitations.txt', '/files/downloads/surah_recitations.txt'):
            entries = [item for item in archive.infolist() if item.filename.endswith(suffix)]
            if len(entries) != 1 or not 0 < entries[0].file_size <= 32 * 1024 * 1024:
                raise ValueError(f'Expected one bounded recording catalogue: {suffix}')
            result[suffix] = hashlib.sha256(archive.read(entries[0])).hexdigest()
    return result


def inventory(serial):
    found = shell(serial, f'test -d {shlex.quote(ROOT)}', check=False)
    if found.returncode == 1:
        return []
    if found.returncode:
        raise ValueError(f'Cannot inspect download inventory: {found.stderr!r}')
    command = f"find {shlex.quote(ROOT)} -type f -exec stat -c '%n|%s|%Y' {{}} +"
    rows = shell(serial, command).stdout.decode().splitlines()
    result = []
    for row in sorted(rows):
        path, size, modified = row.split('|')
        if not path.startswith(ROOT + '/') or '..' in path.split('/') or not size.isdigit() or not modified.isdigit():
            raise ValueError(f'Unexpected inventory entry: {row!r}')
        item = {'path': path.removeprefix(ROOT + '/'), 'bytes': int(size), 'modified': int(modified)}
        if path.endswith(('.ok', '/files.claim', '/queue.txt')):
            if item['bytes'] > 2 * 1024 * 1024:
                raise ValueError(f'Receipt exceeds the bounded metadata inspection: {path}')
            raw = subprocess.run([ADB, '-s', serial, 'exec-out', 'cat', path], capture_output=True, timeout=30, check=True).stdout
            if len(raw) != item['bytes']:
                raise ValueError(f'Receipt changed or could not be read: {path}')
            item['sha256'] = hashlib.sha256(raw).hexdigest()
            # Startup may atomically republish the identical queue; its exact content is the state identity.
            item.pop('modified')
        result.append(item)
    return result
