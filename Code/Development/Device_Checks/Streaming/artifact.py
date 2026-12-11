"""Read only pinned recording metadata (address and size, no hash: the recordings are the providers') from an explicit APK; never read Quran/translation resources."""
import hashlib
from pathlib import Path
import re
import zipfile


def original(apk: Path, reciter: str, surah: int, ayah: int | None = None):
    if apk.is_symlink() or not apk.is_file() or not 0 < apk.stat().st_size <= 256 * 1024 * 1024:
        raise ValueError(f"Expected an explicit regular APK of at most 256 MiB: {apk}")
    if not re.fullmatch(r"[A-Za-z0-9_.-]+", reciter) or not 1 <= surah <= 114:
        raise ValueError("Expected a catalogue reciter ID and surah 1..114")
    if ayah is not None and not 1 <= ayah <= 286:
        raise ValueError('Expected a positive ayah number at most 286')
    with zipfile.ZipFile(apk) as archive:
        name = 'recitations.txt' if ayah is not None else 'surah_recitations.txt'
        names = [row for row in archive.infolist() if row.filename.endswith('/files/downloads/' + name)]
        if len(names) != 1 or not 0 < names[0].file_size <= 32 * 1024 * 1024:
            raise ValueError("Expected one bounded surah recording catalogue in this APK")
        rows = archive.read(names[0]).decode('utf-8').splitlines()
    if ayah is not None:
        return ayah_original(rows, reciter, surah, ayah)
    index = next((i for i, row in enumerate(rows) if row.startswith(f'surah-reciter|{reciter}|')), None)
    if index is None:
        raise ValueError(f"This APK has no selected surah recording {reciter}")
    header = rows[index].split('|')
    if len(header) != 3 or not re.fullmatch(r'[A-Za-z0-9_.-]+', header[2]):
        raise ValueError(f"Malformed recording folder: {header}")
    row = rows[index + surah].split('|')
    if len(row) != 6 or row[:2] != ['surah', str(surah)] or not row[2].isdigit() or not row[4].isdigit():
        raise ValueError(f"Malformed pinned surah record: reciter={reciter}, surah={surah}")
    url, size = row[3], int(row[2])
    if not url.startswith('https://') or not size > 0:
        raise ValueError('The selected original has no HTTPS address or positive length')
    url_digest = hashlib.sha256(url.encode()).hexdigest()
    # A dash stands for the missing hash, as in StreamSource.cacheKey.
    return {'reciter': reciter, 'surah': surah, 'bytes': size, 'url': url,
            'installed_path': f'Audio/{header[2]}/{surah:03d}.mp3',
            'cache_key': f'recitation:-:{size}:{url_digest}',
            'timing_url': row[5] or None, 'timing_bytes': int(row[4])}


def ayah_original(rows, reciter, surah, ayah):
    index = next((i for i, row in enumerate(rows) if row.startswith(f'reciter|{reciter}|')), None)
    if index is None:
        raise ValueError(f'This APK has no selected ayah recording {reciter}')
    header = rows[index].split('|')
    if len(header) != 4 or not re.fullmatch(r'[A-Za-z0-9_.-]+', header[2]):
        raise ValueError(f'Malformed ayah recording folder: {header}')
    filename = f'{surah:03d}{ayah:03d}'
    selected = None
    for line in rows[index + 1:]:
        if line.startswith('reciter|'):
            break
        if line.startswith(filename + '|'):
            selected = line.split('|')
            break
    if selected is None or len(selected) not in (3, 4) or not selected[1].isdigit() or not selected[2].isdigit():
        raise ValueError(f'No valid pinned ayah recording: reciter={reciter}, reference={surah}:{ayah}')
    size = int(selected[2])
    url = selected[3] if len(selected) == 4 else header[3].replace('{n}', selected[1])
    if not size > 0 or not url.startswith('https://') or '{' in url:
        raise ValueError(f'Malformed pinned ayah address/size: {url}, bytes={size}')
    return {'reciter': reciter, 'surah': surah, 'ayah': ayah, 'bytes': size, 'url': url,
            'installed_path': f'Audio/{header[2]}/{filename}.mp3',
            'cache_key': f'recitation:-:{size}:{hashlib.sha256(url.encode()).hexdigest()}',
            'timing_url': None, 'timing_bytes': 0}
