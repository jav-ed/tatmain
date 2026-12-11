#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Preflight or run the original-weight CPU float32 reference, reusing the existing retained-output pipeline."""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess
import sys

from fetch import HERE, FOLDER, definition, verify
from Archive.cache import ROOT, digest, pin, private_directory, write
from audio import clip
from reference import asset, prepared
from run import available_memory, execute

WORKER = HERE / 'infer.py'
LOCK = HERE / 'infer.py.lock'
CLIP_SHA = '98d06e302126905393a77dcdb5a47f6df9362d95e0aa9193189f72d3d81d2c9c'


def runtime_environment():
    env = dict(os.environ)
    env.update({'HF_HUB_OFFLINE': '1', 'TRANSFORMERS_OFFLINE': '1', 'CUDA_VISIBLE_DEVICES': '',
                'TOKENIZERS_PARALLELISM': 'false', 'OMP_NUM_THREADS': '4', 'MKL_NUM_THREADS': '4',
                'HF_HOME': str(ROOT / 'Runtimes/Lfm3_Reference/HuggingFace')})
    return env


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--audio', type=Path, default=ROOT / 'Originals/API_Inputs' / CLIP_SHA / 'clip.wav')
    parser.add_argument('--input-receipt', type=Path,
                        default=ROOT / 'Liquid/Lfm3_Audio/same_clip_cpu_v2_20261028/Request/input.json')
    parser.add_argument('--run-id', required=True)
    parser.add_argument('--execute', action='store_true', help='perform one local original-weight reference inference')
    options = parser.parse_args()
    if not re.fullmatch('[a-zA-Z0-9_-]{1,80}', options.run_id):
        parser.error('Run ID must be a plain 1..80-character name')
    value = definition()
    verify(value)
    _, audio_identity = clip(options.audio.resolve())
    _, receipt = prepared(options.input_receipt.resolve(), audio_identity)
    if audio_identity['sha256'] != CLIP_SHA:
        raise ValueError('The reference comparison requires the exact same complete permitted Raad clip')
    if not LOCK.is_file():
        raise ValueError('Lock the explicit reference CPU dependencies before preparing a run')
    if available_memory() < 16 * 1024**3:
        raise ValueError('CPU float32 reference requires at least 16 GiB available RAM before launch; no smaller model is substituted')
    target = ROOT / 'Liquid/Lfm3_Audio' / options.run_id
    if target.exists():
        raise ValueError('Reference run already exists; inspect its retained output rather than replacing it')
    plan = {'format': 'lfm3-native-reference-request/v1', 'model': value['model'], 'revision': value['revision'],
            'model_definition_sha256': digest(HERE / 'model.json'), 'worker_sha256': digest(WORKER),
            'runtime_lock_sha256': digest(LOCK), 'clip': audio_identity, 'source': receipt['recording'],
            'backend': 'cpu-reference', 'precision': 'torch.float32', 'threads': 4,
            'attention_implementation': 'eager', 'maximum_generated_tokens': 256, 'do_sample': False,
            'repetition_penalty': 1.0, 'suppress_mixed': True, 'suppress_audio_out': True,
            'template_mode': 'upstream AutoProcessor full Jinja', 'no_source_text_in_prompt': True,
            'rss_limit_bytes': 14 * 1024**3, 'wall_clock_limit_seconds': 600, 'app_adoption': False}
    print(json.dumps({'run': str(target), 'execute': options.execute, 'model': value['model'],
                      'precision': plan['precision'], 'duration_seconds': audio_identity['duration_seconds'],
                      'available_ram_gib': round(available_memory() / 1024**3, 2)}, indent=2), flush=True)
    if not options.execute:
        return
    os.umask(0o077)
    private_directory(target.parent)
    target.mkdir(mode=0o700)
    for name in ('Request', 'Response', 'Analysis', 'Reviews'):
        private_directory(target / name)
    write(target / 'Request/preflight.json', plan)
    write(target / 'Request/model_definition.json', value)
    write(target / 'Request/input.json', receipt)
    # Keep the executed worker and lock beside their fingerprints, so later tooling edits cannot
    # erase the exact implementation needed to inspect or reproduce this run.
    (target / 'Request/worker.py').write_bytes(WORKER.read_bytes())
    (target / 'Request/worker.py.lock').write_bytes(LOCK.read_bytes())
    originals = {'API_Inputs': pin(options.audio.resolve(), audio_identity, 'API_Inputs')}
    for category, key in (('Audio', 'recording'), ('Published_Timings', 'published_ayah_timing')):
        item = receipt[key]
        originals[category] = pin(asset(item['path']), item, category)
    item = receipt['reference']['source']
    originals['Arabic'] = pin(asset(item['path']), item, 'Arabic')
    write(target / 'Request/originals.json', originals)
    env = runtime_environment()
    # Resolve the locked environment first, then launch its Python directly so the RSS guard watches
    # the actual model process rather than an uv wrapper while a large child goes unobserved.
    setup = subprocess.run(['uv', 'run', '--locked', '--python', '3.12', '--script', str(WORKER), '--runtime-info'],
                           env=env, capture_output=True, timeout=600)
    (target / 'Request/runtime_setup.stdout').write_bytes(setup.stdout)
    (target / 'Request/runtime_setup.stderr').write_bytes(setup.stderr)
    if setup.returncode:
        raise ValueError('Reference runtime preparation failed; retained setup logs, no inference was started')
    runtime = json.loads(setup.stdout)
    if runtime['packages']['torch'] != '2.15.0+cpu' or runtime['packages']['transformers'] != '5.20.2':
        raise ValueError('Prepared runtime does not match the selected CPU/reference packages')
    write(target / 'Request/runtime.json', runtime)
    if available_memory() < 16 * 1024**3:
        raise ValueError('Available RAM fell below the 16 GiB reference launch gate; preflight evidence retained')
    args = [runtime['python'], str(WORKER), '--model-dir', str(FOLDER), '--audio', str(options.audio.resolve()),
            '--run', str(target)]
    plan['command'] = args
    write(target / 'Request/request.json', plan)
    result = execute(args, env, target, False, timeout=600, rss_limit_bytes=plan['rss_limit_bytes'])
    required = ('generation_output.safetensors', 'generation_output.json', 'full_sequence_decoded.txt',
                'transcript.txt', 'generation_summary.json')
    if any(not (target / 'Response' / name).is_file() for name in required):
        raise ValueError('Reference worker exited without retaining all required returned-output artifacts')
    if (target / 'Response/transcript.txt').read_bytes() != (target / 'Response/stdout.raw').read_bytes():
        raise ValueError('Reference transcript differs from its native stdout; no alternate text is selected')
    _, after = clip(options.audio.resolve())
    prepared(options.input_receipt.resolve(), after)
    verify(value)
    write(target / 'Analysis/input_integrity.json', {'verified_unchanged': True, 'clip': after,
                                                   'recording': receipt['recording'], 'arabic': item})
    print(json.dumps({'retained_run': str(target), 'elapsed_seconds': result['elapsed_seconds'],
                      'peak_child_rss_bytes': result['peak_child_rss_bytes'], 'all_returned_fields_retained': True}, indent=2))


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError, subprocess.SubprocessError) as error:
        sys.exit('LFM3 reference comparison stopped: ' + str(error))
