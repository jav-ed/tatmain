#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Run one bounded local LFM3 ASR comparison; preserve the native output bytes before any analysis."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import re
import resource
import subprocess
import sys
import time

from acquire import HERE, manifest, location, check, installed, environment, probe
from Archive.cache import ROOT, digest, pin, private_directory, write
from audio import clip
from reference import asset, prepared


def identity(path):
    return {'bytes': path.stat().st_size, 'sha256': digest(path)}


def available_memory():
    match = re.search(r'^MemAvailable:\s+(\d+) kB$', Path('/proc/meminfo').read_text(), re.M)
    if match is None:
        raise ValueError('Cannot establish available RAM before the bounded local run')
    return int(match[1]) * 1024


def gpu_sample():
    args = ['nvidia-smi', '--query-gpu=timestamp,index,memory.total,memory.used,memory.free,utilization.gpu',
            '--format=csv,noheader,nounits']
    result = subprocess.run(args, capture_output=True, check=True, timeout=10)
    return result.stdout


def command(binary, folder, value, audio, backend, device, jinja=True, verbose=False):
    files = {item['role']: folder / item['name'] for item in value['files']}
    result = [str(binary), '-m', str(files['model']), '--mmproj', str(files['projector']),
            '--audio', str(audio), '-sys', 'Perform ASR in Arabic.', '-p', '<__media__>',
            '--temp', '0', '--seed', '0', '-n', '256', '-c', '4096', '-t', '4', '-tb', '4',
            '--device', device, '-ngl', '0' if backend == 'cpu' else '12', '--no-mmproj-offload']
    # The GGUF disables automatic BOS insertion. Its full template supplies the required start token;
    # compatibility ChatML omitted it in the initial pilot and materially reduced exact source matches.
    result.append('--jinja' if jinja else '--no-jinja')
    if verbose:
        result.extend(['--log-verbosity', '5'])
    return result


def execute(args, env, target, gpu, timeout=600, rss_limit_bytes=6 * 1024**3):
    output = target / 'Response'
    began, peak_rss, interrupted = time.monotonic(), 0, None
    native_out, native_err = output / 'stdout.raw', output / 'stderr.raw'
    process = None
    gpu_path = output / 'gpu.csv'
    # Preserve the native byte stream. Do not reserialize individual token fragments before retention.
    with native_out.open('xb', buffering=0) as out, native_err.open('xb', buffering=0) as err, gpu_path.open('xb', buffering=0) as monitor:
        try:
            if gpu:
                monitor.write(gpu_sample())
            process = subprocess.Popen(args, env=env, stdin=subprocess.DEVNULL, stdout=out, stderr=err,
                                       start_new_session=True)
            next_report = 15
            while process.poll() is None:
                elapsed = time.monotonic() - began
                try:
                    status = Path(f'/proc/{process.pid}/status').read_text()
                    match = re.search(r'^VmRSS:\s+(\d+) kB$', status, re.M)
                    if match:
                        peak_rss = max(peak_rss, int(match[1]) * 1024)
                except FileNotFoundError:
                    if process.poll() is None:
                        raise ValueError('Inference process status vanished before a recorded exit')
                if peak_rss > rss_limit_bytes or elapsed > timeout:
                    interrupted = f'{rss_limit_bytes / 1024**3:g} GiB RSS guard' if peak_rss > rss_limit_bytes else f'{timeout}-second wall-clock guard'
                    process.terminate()
                    break
                if gpu:
                    monitor.write(gpu_sample())
                if elapsed >= next_report:
                    print(f'Local inference: {elapsed:.0f}s elapsed, peak sampled RSS {peak_rss / 1024**2:.0f} MiB', flush=True)
                    next_report += 15
                time.sleep(1)
            process.wait(timeout=10)
        except BaseException:
            interrupted = 'runner interrupted; retained output may be partial'
            if process is not None and process.poll() is None:
                process.kill()
                process.wait(timeout=10)
            raise
        finally:
            for handle in (out, err, monitor):
                os.fsync(handle.fileno())
            elapsed = time.monotonic() - began
            usage = resource.getrusage(resource.RUSAGE_CHILDREN)
            receipt = {'format': 'lfm3-native-output/v1', 'elapsed_seconds': elapsed,
                       'exit_code': process.returncode if process else None,
                       'complete': process is not None and process.returncode == 0 and interrupted is None,
                       'interruption': interrupted, 'peak_sampled_rss_bytes': peak_rss,
                       'peak_child_rss_bytes': usage.ru_maxrss * 1024,
                       'classification': 'untrusted model/runtime output; never Quran source text',
                       'rss_limit_bytes': rss_limit_bytes,
                       # Speech batches group each language's returned fields and audio under its own folder.
                       'outputs': {path.relative_to(output).as_posix(): identity(path) for path in sorted(output.rglob('*'))
                                   if path.is_file() and path != output / 'receipt.json'}}
            write(output / 'receipt.json', receipt)
    if receipt['complete'] is not True:
        raise ValueError('Local inference failed or was interrupted; inspect its retained native output, no automatic retry')
    return receipt


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--audio', type=Path, required=True)
    parser.add_argument('--input-receipt', type=Path, required=True)
    parser.add_argument('--backend', choices=('cpu', 'nvidia-vulkan'), required=True)
    parser.add_argument('--gpu-device', help='explicit enumerated NVIDIA device, e.g. Vulkan0')
    parser.add_argument('--run-id', required=True, help='new private run directory name')
    templates = parser.add_mutually_exclusive_group()
    templates.add_argument('--jinja', action='store_true', dest='jinja', default=True,
                           help='render the embedded full Jinja chat template (default)')
    templates.add_argument('--compatibility-template', action='store_false', dest='jinja',
                           help='explicitly reproduce the initial compatibility-template diagnostic only')
    parser.add_argument('--verbose', action='store_true', help='retain detailed native tokenizer/prompt/runtime diagnostics')
    parser.add_argument('--execute', action='store_true', help='perform one local ASR inference, never a Cloudflare request')
    options = parser.parse_args()
    if not re.fullmatch('[a-zA-Z0-9_-]{1,80}', options.run_id):
        parser.error('Run ID must be a plain 1..80-character name')
    if (options.backend == 'cpu' and options.gpu_device) or (options.backend != 'cpu' and not options.gpu_device):
        parser.error('CPU has no GPU device; nvidia-vulkan requires an explicit --gpu-device')
    value, audio = manifest(), options.audio.resolve()
    _, audio_identity = clip(audio)
    _, input_receipt = prepared(options.input_receipt.resolve(), audio_identity)
    if audio_identity['sha256'] != '98d06e302126905393a77dcdb5a47f6df9362d95e0aa9193189f72d3d81d2c9c':
        raise ValueError('This authorized comparison requires the exact complete Raad clip from the Whisper pilot')
    folder = location(value)
    for entry in value['files']:
        check(folder / entry['name'], entry)
    binary, installation = installed(folder)
    env = environment(binary)
    # Ignore ambient llama CLI overrides; credentials and other environment values are never printed or retained.
    env = {key: item for key, item in env.items() if not key.startswith('LLAMA_ARG_') and key != 'MTMD_TEST_RESPONSE_MARKER'}
    runtime_probe = probe(binary, env)
    device = 'none' if options.backend == 'cpu' else options.gpu_device
    if options.backend != 'cpu':
        names = runtime_probe['devices']['stdout'].decode('utf-8', errors='strict')
        if not any(line.strip().startswith(device + ': NVIDIA ') for line in names.splitlines()):
            raise ValueError('Requested GPU is not an enumerated NVIDIA Vulkan device; no CPU substitution is allowed')
        columns = gpu_sample().decode('utf-8', errors='strict').strip().splitlines()
        if len(columns) != 1 or int(columns[0].split(',')[4].strip()) < 1200:
            raise ValueError('This partial-offload pilot requires one NVIDIA GPU with at least 1200 MiB reported free')
    if available_memory() < 6 * 1024**3:
        raise ValueError('Local inference requires at least 6 GiB available RAM; refusing to compete with current workloads')
    target = ROOT / 'Liquid/Lfm3_Audio' / options.run_id
    if target.exists():
        raise ValueError('Local run already exists; analyse its retained output instead of replacing it: ' + str(target))
    args = command(binary, folder, value, audio, options.backend, device, options.jinja, options.verbose)
    help_text = runtime_probe['help']['stdout'].decode('utf-8', errors='strict')
    for flag in (item for item in args[1:] if item.startswith('-')):
        if not re.search(r'(?<![\w-])' + re.escape(flag) + r'(?![\w-])', help_text):
            raise ValueError('Pinned runtime does not document the requested flag; refusing inference: ' + flag)
    plan = {'format': 'lfm3-local-request/v1', 'created_utc': datetime.now(timezone.utc).isoformat(),
            'model': value['model'], 'revision': value['revision'], 'manifest_sha256': digest(HERE / 'model.json'),
            'clip': audio_identity, 'source': input_receipt['recording'], 'backend': options.backend,
            'gpu_device': device, 'gpu_layers': 0 if options.backend == 'cpu' else 12,
            'audio_encoder': 'CPU', 'threads': 4, 'context_tokens': 4096, 'maximum_generated_tokens': 256,
            'temperature': 0, 'seed': 0, 'runtime': value['runtime'], 'runtime_binary_sha256': digest(binary),
            'template_mode': 'embedded Jinja' if options.jinja else 'runtime compatibility default',
            'native_log_verbosity': 5 if options.verbose else 3,
            'no_source_text_in_prompt': True, 'command': args, 'app_adoption': False}
    print(json.dumps({'run': str(target), 'backend': options.backend, 'gpu_device': device,
                      'duration_seconds': audio_identity['duration_seconds'], 'execute': options.execute}, indent=2), flush=True)
    if not options.execute:
        return
    os.umask(0o077)
    private_directory(target.parent)
    target.mkdir(mode=0o700)
    for name in ('Request', 'Response', 'Analysis', 'Reviews'):
        private_directory(target / name)
    originals = {'API_Inputs': pin(audio, audio_identity, 'API_Inputs')}
    for category, key in (('Audio', 'recording'), ('Published_Timings', 'published_ayah_timing')):
        entry = input_receipt[key]
        originals[category] = pin(asset(entry['path']), entry, category)
    entry = input_receipt['reference']['source']
    originals['Arabic'] = pin(asset(entry['path']), entry, 'Arabic')
    write(target / 'Request/request.json', plan)
    write(target / 'Request/input.json', input_receipt)
    write(target / 'Request/originals.json', originals)
    for name, streams in runtime_probe.items():
        for stream, raw in streams.items():
            (target / f'Request/runtime_{name}.{stream}').write_bytes(raw)
    result = execute(args, env, target, options.backend != 'cpu')
    # Reverify originals after inference; recognition never writes to source Arabic or installed audio.
    _, after_identity = clip(audio)
    prepared(options.input_receipt.resolve(), after_identity)
    if after_identity != audio_identity:
        raise ValueError('Analysis clip changed during inference; raw evidence retained but comparison is invalid')
    write(target / 'Analysis/input_integrity.json', {'verified_unchanged': True, 'clip': after_identity,
                                                   'source': input_receipt['recording'], 'arabic': entry})
    print(json.dumps({'retained_run': str(target), 'elapsed_seconds': result['elapsed_seconds'],
                      'peak_child_rss_bytes': result['peak_child_rss_bytes'], 'raw_outputs_verified': True}, indent=2))


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError, subprocess.SubprocessError) as error:
        sys.exit('LFM3 local comparison stopped: ' + str(error))
