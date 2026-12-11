#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Retain bounded public adapter discovery and pinned source configuration without downloading weights or running ASR."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import urllib.parse
import urllib.request

from acquire import HERE
from Archive.cache import ROOT, private_directory, write

BASE_REVISION = '9d49701c372d6011d900f6abb40c6b296fb706dd'
SOURCE_FILES = ('generation_config.json', 'preprocessor_config.json', 'processor_config.json',
                'tokenizer_config.json', 'chat_template.jinja', 'configuration_lfm3_audio.py',
                'feature_extraction_lfm3_audio.py', 'processing_lfm3_audio.py', 'modeling_lfm3_audio.py')
QUERIES = {'audio_models': {'search': 'LFM3-Audio', 'full': 'true', 'limit': 100},
           'declared_adapters': {'filter': 'base_model:adapter:LiquidAI/LFM3-Audio-2B', 'full': 'true', 'limit': 100},
           'lfm3_peft': {'search': 'LFM3', 'filter': 'peft', 'full': 'true', 'limit': 100}}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--audit-id', required=True, help='new private audit directory name')
    options = parser.parse_args()
    if not re.fullmatch('[a-zA-Z0-9_-]{1,80}', options.audit_id):
        parser.error('Audit ID must be a plain 1..80-character name')
    target = ROOT / 'Liquid/Lfm3_Audio/Audits' / options.audit_id
    if target.exists():
        raise ValueError('Audit already retained; inspect it offline or choose an explicit new snapshot')
    source = HERE.parents[5] / 'Repos/lfm3-audio'
    revision = subprocess.check_output(['git', '-C', str(source), 'rev-parse', 'HEAD'], text=True).strip()
    if revision != BASE_REVISION or subprocess.check_output(['git', '-C', str(source), 'status', '--porcelain']):
        raise ValueError('Source configuration audit requires the clean pinned upstream reference checkout')
    os.umask(0o077)
    private_directory(target)
    private_directory(target / 'Source')
    private_directory(target / 'Discovery')
    summary = {'format': 'lfm3-configuration-audit/v1', 'checked_utc': datetime.now(timezone.utc).isoformat(),
               'base_revision': revision, 'source_files': {}, 'discovery': {},
               'limitation': 'bounded public Hub listing; absence here does not establish that no adapter exists elsewhere'}
    for name in SOURCE_FILES:
        path = source / name
        if path.is_symlink() or not path.is_file():
            raise ValueError('Pinned configuration source is absent or a symlink: ' + name)
        raw = path.read_bytes()
        with (target / 'Source' / name).open('xb') as file:
            file.write(raw)
            file.flush(); os.fsync(file.fileno())
        summary['source_files'][name] = {'bytes': len(raw), 'sha256': hashlib.sha256(raw).hexdigest()}
    for name, query in QUERIES.items():
        url = 'https://huggingface.co/api/models?' + urllib.parse.urlencode(query)
        with urllib.request.urlopen(url, timeout=40) as response:
            raw = response.read(2_000_001)
        with (target / 'Discovery' / (name + '.raw.json')).open('xb') as file:
            file.write(raw)
            file.flush(); os.fsync(file.fileno())
        if len(raw) > 2_000_000:
            raise ValueError('Public model listing exceeded the audit bound; retained bytes may be partial')
        models = json.loads(raw)
        if not isinstance(models, list):
            raise ValueError('Public model listing did not return a model array')
        summary['discovery'][name] = {'url': url, 'count': len(models), 'possibly_limited': len(models) == 100,
                                      'sha256': hashlib.sha256(raw).hexdigest(), 'models': [item['id'] for item in models]}
    write(target / 'summary.json', summary)
    print(json.dumps({'audit': str(target), 'base_revision': revision,
                      'discovery_counts': {key: value['count'] for key, value in summary['discovery'].items()}}, indent=2))


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError, subprocess.SubprocessError) as error:
        sys.exit('LFM3 configuration audit stopped: ' + str(error))
