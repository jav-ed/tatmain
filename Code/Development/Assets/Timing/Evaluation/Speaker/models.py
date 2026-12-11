"""Pinned speaker-embedding models. A missing or changed file is a hard error; nothing downloads implicitly."""
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from Archive.cache import ROOT, digest

FOLDER = ROOT / 'Models/Speaker'

# The upstream release tag really is spelled "recongition".
BASE = 'https://github.com/k2-fsa/sherpa-onnx/releases/download/speaker-recongition-models/'

# Sizes and SHA-256 values come from that release's checksum.txt, read 2026-10-29. Two different
# designs on purpose: if both agree about a voice, one model's quirks on chanting cannot explain it.
# WeSpeaker and 3D-Speaker are Apache-2.0; the models are used for research comparisons, never shipped.
MODELS = {
    'wespeaker_resnet34': {
        'file': 'wespeaker_en_voxceleb_resnet34_LM.onnx',
        'bytes': 26530550,
        'sha256': 'e9848563da86f263117134dfd7ad63c92355b37de492b55e325400c9d9c39012',
    },
    'eres2net': {
        'file': '3dspeaker_speech_eres2net_sv_en_voxceleb_16k.onnx',
        'bytes': 26485263,
        'sha256': 'c59158379255ad66e161679cca6af8d52d51e389e3224ab7d7a7baae295c2db5',
    },
}


def model_path(name):
    if name not in MODELS:
        raise ValueError('Unknown speaker model: ' + name)
    item = MODELS[name]
    path = FOLDER / item['file']
    if not path.is_file() or path.is_symlink():
        raise ValueError(f'Speaker model {name} is missing; run Evaluation/Speaker/fetch.py once')
    if path.stat().st_mode & 0o222:
        raise ValueError(f'Speaker model {name} must stay read-only: {path}')
    if path.stat().st_size != item['bytes'] or digest(path) != item['sha256']:
        raise ValueError(f'Speaker model {name} differs from its pinned size or SHA-256: {path}')
    return path
