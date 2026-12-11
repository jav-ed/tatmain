#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Preflight or generate one bounded local three-language speech batch using the checked original-weight LFM3 runtime."""
import argparse
from datetime import datetime, timezone
import json
import os
from pathlib import Path
import re
import subprocess
import sys

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[3]
REFERENCE = REPO / 'Code/Development/Assets/Timing/Evaluation/Lfm3/Reference'
# Reuse the existing verified acquisition and raw-output watchdog; synthesis owns its texts and private results.
sys.path.insert(0, str(REFERENCE))
from fetch import FOLDER, definition, verify
from run import available_memory, execute
from Archive.cache import digest, private_directory, write

ROOT = REPO / 'Local_Data/Speech/Lfm3'
WORKER = HERE / 'worker.py'
RUNTIME = REFERENCE / 'infer.py'
LOCK = REFERENCE / 'infer.py.lock'
SAMPLES = HERE / 'samples.json'


def environment():
    return dict(os.environ, HF_HUB_OFFLINE='1', TRANSFORMERS_OFFLINE='1', CUDA_VISIBLE_DEVICES='',
                TOKENIZERS_PARALLELISM='false', OMP_NUM_THREADS='4', MKL_NUM_THREADS='4',
                HF_HOME=str(REPO / 'Local_Data/Audio_Timing/Runtimes/Lfm3_Reference/HuggingFace'))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--run-id', required=True, help='new private batch name; existing results are never overwritten')
    parser.add_argument('--execute', action='store_true', help='generate exactly the three ordinary samples locally')
    options = parser.parse_args()
    if not re.fullmatch('[a-zA-Z0-9_-]{1,80}', options.run_id):
        parser.error('Run ID must be a plain 1..80-character name')
    value = definition()
    verify(value)
    samples = json.loads(SAMPLES.read_text(encoding='utf-8'))
    if samples['format'] != 'lfm3-ordinary-speech-samples/v1' or samples['voice'] != 'male':
        raise ValueError('This pilot requires the authored ordinary-text manifest and generic male voice')
    if [(item['id'], item['language']) for item in samples['samples']] != [
            ('Arabic', 'Arabic'), ('German', 'German'), ('English', 'American English')]:
        raise ValueError('This pilot requires exactly one Arabic, German and American English sample')
    if any(not isinstance(item['text'], str) or not 1 <= len(item['text']) <= 250 for item in samples['samples']):
        raise ValueError('Each ordinary speech input must contain 1..250 authored characters')
    if not LOCK.is_file() or available_memory() < 16 * 1024**3:
        raise ValueError('Local float32 speech requires the checked runtime lock and at least 16 GiB available RAM')
    target = ROOT / options.run_id
    if target.exists():
        raise ValueError('Speech run already exists; inspect its retained results without repeating generation')
    plan = {'format': 'lfm3-local-speech-request/v1', 'created_utc': datetime.now(timezone.utc).isoformat(),
            'model': value['model'], 'revision': value['revision'], 'model_directory': str(FOLDER),
            'model_definition_sha256': digest(REFERENCE / 'model.json'), 'samples_sha256': digest(SAMPLES),
            'worker_sha256': digest(WORKER), 'runtime_spec_sha256': digest(RUNTIME), 'runtime_lock_sha256': digest(LOCK),
            'device': 'cpu', 'dtype': 'torch.float32', 'attention_implementation': 'eager', 'threads': 4,
            'maximum_generated_slots_per_sample': 256, 'do_sample': False, 'text_repetition_penalty': 1.0,
            'audio_temperature': 1.0, 'audio_top_k': 128, 'audio_repetition_penalty': 1.1,
            'audio_repetition_window': 4096, 'seed_per_sample': samples['seed'], 'voice': samples['voice'],
            'sample_rate': 24000, 'rss_limit_bytes': 14 * 1024**3, 'wall_clock_limit_seconds': 900,
            'sample_count': 3, 'canonical_text_used': False, 'app_adoption': False}
    print(json.dumps({'run': str(target), 'execute': options.execute, 'samples': 3,
                      'available_ram_gib': round(available_memory() / 1024**3, 2)}, indent=2), flush=True)
    if not options.execute:
        return
    os.umask(0o077)
    private_directory(ROOT)
    target.mkdir(mode=0o700)
    for name in ('Request', 'Response', 'Analysis', 'Reviews', 'Request/Runtime', 'Request/Model'):
        private_directory(target / name)
    write(target / 'Request/preflight.json', plan)
    write(target / 'Request/samples.json', samples)
    write(target / 'Request/Model/definition.json', value)
    for source, destination in ((WORKER, 'worker.py'), (Path(__file__).resolve(), 'generate.py'),
                                (RUNTIME, 'Runtime/reference_worker.py'), (LOCK, 'Runtime/reference_worker.py.lock')):
        (target / 'Request' / destination).write_bytes(source.read_bytes())
    env = environment()
    setup = subprocess.run(['uv', 'run', '--locked', '--python', '3.12', '--script', str(RUNTIME), '--runtime-info'],
                           env=env, capture_output=True, timeout=600)
    (target / 'Request/Runtime/setup.stdout').write_bytes(setup.stdout)
    (target / 'Request/Runtime/setup.stderr').write_bytes(setup.stderr)
    if setup.returncode:
        raise ValueError('Pinned CPU runtime preparation failed; setup logs retained and generation not started')
    runtime = json.loads(setup.stdout)
    if runtime['packages']['torch'] != '2.15.0+cpu' or runtime['packages']['transformers'] != '5.20.2':
        raise ValueError('Speech runtime does not match the checked CPU reference packages')
    write(target / 'Request/Runtime/runtime.json', runtime)
    if available_memory() < 16 * 1024**3:
        raise ValueError('Available RAM fell below the selected 16 GiB launch gate; preflight evidence retained')
    args = [runtime['python'], str(WORKER), '--run', str(target)]
    plan['command'] = args
    write(target / 'Request/request.json', plan)
    result = execute(args, env, target, False, timeout=900, rss_limit_bytes=plan['rss_limit_bytes'])
    report = json.loads((target / 'Response/summary.json').read_text())
    if len(report['samples']) != 3 or any(not item['complete'] for item in report['samples']):
        raise ValueError('Speech batch did not complete all three samples; inspect retained data without automatic retry')
    for name, identity in result['outputs'].items():
        path = target / 'Response' / name
        if path.stat().st_size != identity['bytes'] or digest(path) != identity['sha256']:
            raise ValueError('Retained speech output identity mismatch: ' + name)
    if digest(SAMPLES) != plan['samples_sha256']:
        raise ValueError('Authored speech inputs changed during this run; inspect retained request')
    verify(value)
    write(target / 'Analysis/integrity.json', {'verified_model_and_inputs_unchanged': True,
                                             'response_files_verified': len(result['outputs']),
                                             'canonical_text_read_or_modified': False})
    print(json.dumps({'retained_run': str(target), 'elapsed_seconds': result['elapsed_seconds'],
                      'peak_child_rss_bytes': result['peak_child_rss_bytes'], 'samples': report['samples']}, indent=2))


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError, subprocess.SubprocessError) as error:
        sys.exit('Local LFM3 speech generation stopped: ' + str(error))
