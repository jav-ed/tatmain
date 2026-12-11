"""Persistent local paid-response cache and read-only input vault, separate from canonical Quran assets and Scratch."""
import hashlib
import json
import os
from pathlib import Path
import re
import shutil

REPO = Path(__file__).resolve().parents[5]
ROOT = REPO / 'Local_Data/Audio_Timing'


def digest(path):
    value = hashlib.sha256()
    with path.open('rb') as file:
        for block in iter(lambda: file.read(1024 * 1024), b''): value.update(block)
    return value.hexdigest()


def write(path, value):
    with path.open('x', encoding='utf-8') as file:
        os.chmod(path, 0o600)
        file.write(json.dumps(value, indent=2, allow_nan=False) + '\n')
        file.flush(); os.fsync(file.fileno())


def private_directory(path):
    path.mkdir(parents=True, exist_ok=True, mode=0o700)
    os.chmod(path, 0o700)


def pin(path, identity, category):
    if category not in ('Audio', 'Arabic', 'Published_Timings', 'API_Inputs'):
        raise ValueError('Unknown timing-vault input category')
    if path.is_symlink() or not path.is_file() or path.stat().st_size != identity['bytes']:
        raise ValueError('Review input is missing, a symlink or has changed size')
    folder = ROOT / 'Originals' / category / identity['sha256']
    private_directory(folder)
    target = folder / path.name
    if target.exists():
        if target.is_symlink() or digest(target) != identity['sha256']:
            raise ValueError('Existing content-addressed review original is corrupt; refusing replacement')
    else:
        temporary = folder / (path.name + '.partial')
        with path.open('rb') as source, temporary.open('xb') as output:
            os.chmod(temporary, 0o600)
            shutil.copyfileobj(source, output, 1024 * 1024)
            output.flush(); os.fsync(output.fileno())
        if digest(temporary) != identity['sha256']:
            raise ValueError('Review snapshot SHA-256 differs from the verified original')
        os.chmod(temporary, 0o444)
        os.link(temporary, target); temporary.unlink()
    return {'path': str(target.relative_to(ROOT)), 'sha256': identity['sha256'], 'bytes': identity['bytes']}


def key(plan):
    audio = plan.get('source') or plan.get('recording')
    if not isinstance(audio, dict) or not re.fullmatch('[0-9a-f]{64}', audio.get('sha256', '')):
        raise ValueError('Paid cache requires an exact input-audio hash')
    request = {'audio_sha256': audio['sha256'], 'model': plan['model'], 'settings': plan['settings']}
    if 'segmentation_sha256' in plan:
        if not re.fullmatch('[0-9a-f]{64}', plan['segmentation_sha256']):
            raise ValueError('Chunked cache requires its exact frozen segmentation identity')
        request['segmentation_sha256'] = plan['segmentation_sha256']
    if 'recovery_of' in plan:
        if not isinstance(plan['recovery_of'], str) or not re.fullmatch('[0-9a-f]{64}', plan['recovery_of']):
            raise ValueError('Explicit recovery requires an exact legacy cache fingerprint')
        request['manual_missing_raw_recovery_of'] = plan['recovery_of']
    return hashlib.sha256(json.dumps(request, sort_keys=True, separators=(',', ':')).encode()).hexdigest()


def location(plan):
    return ROOT / 'Cloudflare/Whisper_Turbo' / key(plan)


def create(plan, originals):
    if 'recovery_of' in plan:
        from .recovery import validate
        validate(plan, ROOT, key)
    private_directory(ROOT)
    target = location(plan)
    private_directory(target.parent)
    if target.exists():
        raise ValueError('This paid input/model/settings already has a cache entry. Reanalyse offline; do not resubmit: ' + str(target))
    target.mkdir(mode=0o700)
    for name in ('Request', 'Response', 'Analysis', 'Reviews'): private_directory(target / name)
    references = {category: pin(path, identity, category) for category, path, identity in originals}
    write(target / 'Request/request.json', plan)
    write(target / 'Request/originals.json', {'format': 'timing-review-originals/v1', 'inputs': references})
    return target


def capture(response, target, maximum_bytes=4 * 1024 * 1024):
    """Durably save untrusted HTTP bytes before parsing; partial/oversized bodies remain marked incomplete."""
    partial = target / 'response.partial'
    received, checksum, complete = 0, hashlib.sha256(), False
    try:
        with partial.open('xb') as file:
            os.chmod(partial, 0o600)
            while True:
                block = response.read(min(65536, maximum_bytes + 1 - received))
                if not block:
                    complete = True
                    break
                received += len(block); checksum.update(block); file.write(block)
                file.flush(); os.fsync(file.fileno())
                if received > maximum_bytes:
                    raise ValueError('Cloudflare response exceeded its bound; incomplete raw cache retained')
    finally:
        receipt = {'format': 'cloudflare-response-cache/v1', 'complete': complete, 'bytes': received,
                   'sha256': checksum.hexdigest(), 'http_status': response.code,
                   'headers': {key: response.headers[key] for key in ('date', 'content-type', 'cf-ray', 'content-length')
                               if key in response.headers}, 'classification': 'untrusted model/service output; never Quran source text'}
        write(target / 'receipt.json', receipt)
    final = target / 'response.raw'
    os.link(partial, final); partial.unlink()
    return final.read_bytes()


def load(plan):
    target = location(plan)
    receipt_path, raw = target / 'Response/receipt.json', target / 'Response/response.raw'
    if not receipt_path.is_file() or not raw.is_file():
        raise ValueError('Paid cache has no complete raw response; never silently resubmit this input')
    receipt = json.loads(receipt_path.read_text())
    if receipt.get('complete') is not True or raw.stat().st_size != receipt['bytes'] or digest(raw) != receipt['sha256']:
        raise ValueError('Paid-response cache is incomplete/corrupt; no substitute or automatic request is allowed')
    return json.loads(raw.read_bytes())
