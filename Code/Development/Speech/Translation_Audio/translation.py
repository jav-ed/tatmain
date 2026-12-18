"""Read one surah of a held Tanzil translation exactly as published.

The file is checked against the tracked manifest first, so a changed byte stops the run before any speech
request exists. A line is split at its two `|` separators and the text after them is taken as is: it is never
trimmed, normalized or edited. Nothing here writes translation text anywhere.
"""
from pathlib import Path
import sys

ASSETS_DEVELOPMENT = Path(__file__).resolve().parents[2] / 'Assets'
sys.path.insert(0, str(ASSETS_DEVELOPMENT))
from assets_manifest import DEFAULT_ASSETS, DEFAULT_PROVIDER_COPIES, load, locate, sha256_file  # noqa: E402  (shared checksum code, one place)

BRACKETS = '[](){}'


def translation_path(translation_id):
    """Path of a held translation, verified against assets_manifest.json, and the SHA-256 of its bytes as the identity of the source.

    A translation of Tanzil's is not hashed in the manifest (Quran_Resources: Project_Manag/Docs/Decisions/hash_Policy.md), so its size is checked
    against the manifest and the hash is taken from the file now. Any mismatch is a hard error."""
    relative = f'Translations/Tanzil/{translation_id}.txt'
    record = load()['files'].get(relative)
    if record is None:
        raise ValueError(f'{relative} is not in assets_manifest.json; held translations are listed in Quran_Resources: Project_Manag/Docs/Internal/Categories/translations.md')
    path = locate(relative, DEFAULT_ASSETS, DEFAULT_PROVIDER_COPIES)
    if not path.is_file():
        raise FileNotFoundError(f'{path} is missing; restore it with Code/fetch_tanzil.py of Quran_Resources, never by hand')
    found = sha256_file(path)
    if path.stat().st_size != record['bytes'] or ('sha256' in record and found != record['sha256']):
        raise ValueError(f'{path} differs from its manifest record. Change nothing and tell the owner.')
    return path, found


def ayahs(translation_id, surah):
    """Return (translation sha256, [(ayah number, exact text)]) for one surah, in file order."""
    path, digest = translation_path(translation_id)
    raw = path.read_bytes().decode('utf-8')
    if '\r' in raw:
        raise ValueError(f'{path} contains a carriage return; the parser expects the manifest-checked LF file')
    found = []
    for line in raw.split('\n'):
        if not line or line.startswith('#'):
            continue
        number, ayah, text = line.split('|', 2)
        if int(number) == surah:
            found.append((int(ayah), text))
    if not found:
        raise ValueError(f'{translation_id} has no lines for surah {surah}')
    if [ayah for ayah, _ in found] != list(range(1, len(found) + 1)):
        raise ValueError(f'{translation_id} surah {surah}: ayah numbers are not 1..{len(found)} in order')
    if any(text == '' for _, text in found):
        raise ValueError(f'{translation_id} surah {surah}: an ayah has no text')
    return digest, found


def bracket_count(text):
    """How many bracket characters an ayah holds. Only reported, the text itself is never changed."""
    return sum(text.count(character) for character in BRACKETS)
