"""Read verified originals without changing them; reports contain only source identities and byte spans."""
import hashlib
import json
from pathlib import Path
import re

REPO = Path(__file__).resolve().parents[4]
ASSETS = REPO.parent / '02_Quran_Resources'
# The recordings are other providers' files, held in the provider copies folder; the Arabic text we ship is in the assets folder.
COPIES = REPO.parent / '04_Quran_Provider_Copies'
# The records of the media are tracked in the Quran_Resources repo (Manifest/).
MANIFESTS = ASSETS / 'Manifest'


def asset(relative):
    """The path of a recorded original, in the one folder that holds it. Absent from both, or in both, is an error."""
    holders = [root / relative for root in (ASSETS, COPIES) if (root / relative).exists()]
    if len(holders) != 1:
        raise ValueError(f'{relative} must be in exactly one of {ASSETS} and {COPIES}, found in {len(holders)}')
    return holders[0]


def file_sha256(path):
    digest = hashlib.sha256()
    # A long surah is hashed in bounded blocks, never read wholesale.
    with path.open('rb') as file:
        for block in iter(lambda: file.read(1024 * 1024), b''):
            digest.update(block)
    return digest.hexdigest()


def recorded(relative):
    path = asset(relative)
    if path.is_symlink() or not any(path.resolve().is_relative_to(root.resolve()) for root in (ASSETS, COPIES)) or not path.is_file():
        raise ValueError('Pilot source must be a regular recorded asset below 02_Quran_Resources or 04_Quran_Provider_Copies')
    text = json.loads((MANIFESTS / 'assets_manifest.json').read_text())['files']
    audio = json.loads((MANIFESTS / 'audio_manifest.json').read_text())['sets']
    entry = text.get(relative)
    if entry is None:
        folder, name = str(Path(relative).parent), Path(relative).name
        size = audio.get(folder, {}).get('files', {}).get(name)
        if size is None:
            raise ValueError('Pilot asset is absent from the committed manifests: ' + relative)
        entry = {'bytes': size}
    if path.stat().st_size != entry['bytes']:
        raise ValueError('Pilot asset size differs from its manifest: ' + relative)
    if path.stat().st_mode & 0o222:
        raise ValueError('Pilot originals must remain read-only: ' + relative)
    # Other providers' files carry no hash in the manifests (Quran_Resources: Project_Manag/Docs/Decisions/hash_Policy.md). The identity that an analysis cites
    # is then the hash of the exact bytes it reads now, so the evidence still names the recording it was made from.
    return path, {'path': relative, 'sha256': entry.get('sha256') or file_sha256(path), 'bytes': entry['bytes']}


def verified(relative):
    path, identity = recorded(relative)
    if identity['bytes'] > 32 * 1024 * 1024:
        raise ValueError('Use streaming verification for recordings larger than 32 MiB: ' + relative)
    raw = path.read_bytes()
    digest = hashlib.sha256(raw).hexdigest()
    if digest != identity['sha256']:
        raise ValueError('Pilot asset SHA-256 differs from the committed manifest: ' + relative)
    return raw, identity


def verified_recording(relative):
    path, identity = recorded(relative)
    if identity['bytes'] > 512 * 1024 * 1024:
        raise ValueError('Recording exceeds the 512 MiB source-verification bound')
    digest = hashlib.sha256()
    # A long surah is hashed in bounded blocks, never read wholesale into the analysis process.
    with path.open('rb') as file:
        for block in iter(lambda: file.read(1024 * 1024), b''):
            digest.update(block)
    if digest.hexdigest() != identity['sha256']:
        raise ValueError('Original recording differs from its committed manifest: ' + relative)
    return path, identity


def words(relative, surah, ayah_range=None, maximum_words=256):
    raw, identity = verified(relative)
    if not 1 <= surah <= 114:
        raise ValueError('Reference surah must be in 1..114')
    rows = list(re.finditer(rb'(?m)^' + str(surah).encode() + rb'\|([0-9]+)\|([^\r\n]*)', raw))
    if not rows or [int(row[1]) for row in rows] != list(range(1, len(rows) + 1)):
        raise ValueError('Verified reference must contain one complete, ordered surah in pipe-delimited source rows')
    if ayah_range is not None:
        first, last = ayah_range
        if not 1 <= first <= last <= len(rows):
            raise ValueError('Reference ayah range is outside the verified source surah')
        rows = [row for row in rows if first <= int(row[1]) <= last]
    values, spans = [], []
    for row in rows:
        payload = row[2].decode('utf-8', errors='strict')
        # Index the imported bytes in memory. No normalization, trimming or rewritten text is allowed.
        for position, match in enumerate(re.finditer(r'\S+', payload), 1):
            start = row.start(2) + len(payload[:match.start()].encode('utf-8'))
            end = row.start(2) + len(payload[:match.end()].encode('utf-8'))
            values.append(match[0])
            spans.append({'reference_index': len(spans), 'surah': surah, 'ayah': int(row[1]), 'word': position,
                          'byte_start': start, 'byte_end': end})
    if not 0 < len(values) <= maximum_words <= 8192:
        raise ValueError(f'Pilot reference exceeds its {maximum_words}-word explicit bound')
    reference = {'source': identity, 'surah': surah, 'words': spans}
    if ayah_range is not None:
        reference['ayah_range'] = list(ayah_range)
    return values, reference


def window_reference(relative, surah, timing_raw, start, end):
    rows = json.loads(timing_raw)
    if not isinstance(rows, list) or [row.get('ayah') for row in rows] != list(range(1, len(rows) + 1)):
        raise ValueError('Window needs complete ordered published ayah intervals')
    previous = 0
    for row in rows:
        a, b = row.get('start_time'), row.get('end_time')
        if type(a) is not int or type(b) is not int or not previous <= a < b:
            raise ValueError('Published ayah intervals need ordered integer millisecond bounds')
        previous = b
    selected = [row for row in rows if row['end_time'] > start * 1000 and row['start_time'] < end * 1000]
    if not selected:
        raise ValueError('No published ayah interval intersects the analysis window')
    values, reference = words(relative, surah, (selected[0]['ayah'], selected[-1]['ayah']), 1024)
    complete = [row['ayah'] for row in selected if start * 1000 <= row['start_time'] < row['end_time'] <= end * 1000]
    reference.update(complete_ayahs=complete, edge_ayahs=[row['ayah'] for row in selected if row['ayah'] not in complete])
    return values, reference


def prepared(path, audio_identity):
    receipt = json.loads(path.read_text())
    if receipt.get('clip') != audio_identity:
        raise ValueError('Prepared receipt format or WAV identity does not match this pilot input')
    if receipt.get('format') == 'speech-timing-ayah/v1':
        _, recording = verified(receipt['recording']['path'])
        ayah = receipt['ayah']
        values, reference = words(receipt['reference']['source']['path'], receipt['reference']['surah'], (ayah, ayah))
        if recording != receipt['recording'] or reference != receipt['reference'] or receipt['original_offset_seconds'] != 0:
            raise ValueError('Single-ayah provenance differs from its exact original recording/source spans')
        return values, receipt
    if receipt.get('format') == 'speech-timing-window/v1':
        _, recording = verified_recording(receipt['recording']['path'])
        timing_raw, timing = verified(receipt['published_ayah_timing']['path'])
        start = receipt['original_offset_seconds']
        if type(start) not in (int, float) or not 0 <= start <= receipt['recording_duration_seconds']:
            raise ValueError('Invalid original-clock window offset')
        end = start + audio_identity['duration_seconds']
        if end > receipt['recording_duration_seconds'] + 1 / 16000:
            raise ValueError('Analysis window exceeds the original recording clock')
        values, reference = window_reference(receipt['reference']['source']['path'], receipt['reference']['surah'],
                                             timing_raw, start, end)
        if recording != receipt['recording'] or timing != receipt['published_ayah_timing'] or reference != receipt['reference']:
            raise ValueError('Window provenance no longer matches its verified original sources')
        return values, receipt
    if receipt.get('format') != 'speech-timing-input/v1':
        raise ValueError('Unsupported prepared input format; no format is guessed')
    _, recording = verified(receipt['recording']['path'])
    _, timing = verified(receipt['published_ayah_timing']['path'])
    values, reference = words(receipt['reference']['source']['path'], receipt['reference']['surah'])
    if recording != receipt['recording'] or timing != receipt['published_ayah_timing'] or reference != receipt['reference']:
        raise ValueError('Prepared provenance no longer matches the verified originals')
    if receipt.get('original_offset_seconds') != 0:
        raise ValueError('This pilot supports a complete short recording only, with original offset zero')
    return values, receipt
