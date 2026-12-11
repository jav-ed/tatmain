#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Inspect a retained reference run's tokenizer offline in its pinned runtime; never load model weights or generate text."""
import argparse
import importlib.metadata
import json
import os
from pathlib import Path
import subprocess
import sys

from fetch import FOLDER, definition, verify
from Archive.cache import ROOT, digest, write


def inspect(run, output):
    from safetensors import safe_open
    from tokenizers import Tokenizer
    from transformers import AutoTokenizer
    import transformers.tokenization_utils_tokenizers as implementation

    runtime = json.loads((run / 'Request/runtime.json').read_text())
    if any(importlib.metadata.version(name) != version for name, version in runtime['packages'].items()):
        raise ValueError('Tokenizer inspection must use the exact retained reference runtime')
    source = FOLDER / 'tokenizer.json'
    raw = Tokenizer.from_file(str(source))
    loaded = AutoTokenizer.from_pretrained(str(FOLDER), local_files_only=True, trust_remote_code=True)
    patched = AutoTokenizer.from_pretrained(str(FOLDER), local_files_only=True, trust_remote_code=True,
                                           fix_mistral_regex=True)
    backend = loaded.backend_tokenizer
    for name, item in (('loaded_backend.json', backend), ('patched_backend.json', patched.backend_tokenizer)):
        (output / name).write_text(item.to_str(), encoding='utf-8')
    library_source = Path(implementation.__file__)
    (output / library_source.name).write_bytes(library_source.read_bytes())
    prompt = (run / 'Request/rendered_prompt.txt').read_text(encoding='utf-8')
    with safe_open(run / 'Request/model_inputs.safetensors', framework='numpy') as tensors:
        retained = tensors.get_tensor('input_ids')[0].tolist()
    plain_ids = raw.encode(prompt, add_special_tokens=False).ids
    loaded_ids = loaded.encode(prompt, add_special_tokens=False)
    patched_ids = patched.encode(prompt, add_special_tokens=False)
    with safe_open(run / 'Response/generation_output.safetensors', framework='numpy') as tensors:
        sequences = tensors.get_tensor('sequences')[0].tolist()
    transcript = (run / 'Response/transcript.txt').read_bytes()
    decoded = loaded.decode(sequences[len(retained):], skip_special_tokens=True,
                            clean_up_tokenization_spaces=False).encode('utf-8')
    # Compare only the actual English/audio-marker prompt and returned token IDs. Never feed canonical Arabic
    # back into a tokenizer or change the trained tokenizer merely because a generic loader suggests a patch.
    result = {
        'format': 'lfm3-retained-tokenizer-inspection/v1', 'inference_performed': False,
        'tokenizer_source_sha256': digest(source), 'library_source_sha256': digest(library_source),
        'root_model_type': json.loads((FOLDER / 'config.json').read_text())['model_type'],
        'root_transformers_version': json.loads((FOLDER / 'config.json').read_text()).get('transformers_version'),
        'loaded_backend_matches_original': json.loads(backend.to_str()) == json.loads(source.read_text()),
        'loaded_pretokenizer_matches_original': backend.pre_tokenizer.__getstate__() == raw.pre_tokenizer.__getstate__(),
        'patched_pretokenizer_changes_original': patched.backend_tokenizer.pre_tokenizer.__getstate__() != raw.pre_tokenizer.__getstate__(),
        'retained_prompt_tokens': len(retained), 'original_tokenizer_reproduces_input_ids': plain_ids == retained,
        'loaded_tokenizer_reproduces_input_ids': loaded_ids == retained,
        'suggested_patch_changes_this_prompt_ids': patched_ids != retained,
        'returned_sequence_keeps_exact_prompt': sequences[:len(retained)] == retained,
        'returned_generated_tokens': len(sequences) - len(retained),
        'retained_transcript_redecodes_identically': decoded == transcript,
        'model_and_source_unchanged': True,
    }
    write(output / 'comparison.json', result)
    if not all(result[key] for key in ('loaded_pretokenizer_matches_original',
                                       'original_tokenizer_reproduces_input_ids',
                                       'loaded_tokenizer_reproduces_input_ids',
                                       'returned_sequence_keeps_exact_prompt',
                                       'retained_transcript_redecodes_identically')):
        raise ValueError('Tokenizer/input/output identity check failed; inspect retained evidence without a new inference')
    print(json.dumps(result, indent=2))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--run', type=Path, required=True)
    parser.add_argument('--in-runtime', action='store_true', help=argparse.SUPPRESS)
    options = parser.parse_args()
    run = options.run.resolve()
    if not run.is_relative_to(ROOT / 'Liquid/Lfm3_Audio'):
        raise ValueError('Tokenizer inspection requires a retained private LFM3 run')
    output = run / 'Analysis/Tokenizer'
    if options.in_runtime:
        inspect(run, output)
        return
    verify(definition())
    receipt = json.loads((run / 'Response/receipt.json').read_text())
    if receipt['complete'] is not True:
        raise ValueError('Inspect a successful retained reference run; incomplete output needs separate review')
    for name, identity in receipt['outputs'].items():
        path = run / 'Response' / name
        if path.stat().st_size != identity['bytes'] or digest(path) != identity['sha256']:
            raise ValueError('Retained response identity mismatch: ' + name)
    runtime = json.loads((run / 'Request/runtime.json').read_text())
    os.umask(0o077)
    output.mkdir(mode=0o700)
    env = dict(os.environ, HF_HUB_OFFLINE='1', TRANSFORMERS_OFFLINE='1', CUDA_VISIBLE_DEVICES='',
               TOKENIZERS_PARALLELISM='false')
    result = subprocess.run([runtime['python'], str(Path(__file__).resolve()), '--run', str(run), '--in-runtime'],
                            env=env, capture_output=True, timeout=120)
    (output / 'stdout.raw').write_bytes(result.stdout)
    (output / 'stderr.raw').write_bytes(result.stderr)
    verify(definition())
    write(output / 'receipt.json', {
        'format': 'lfm3-tokenizer-inspection-receipt/v1', 'exit_code': result.returncode,
        'complete': result.returncode == 0, 'inspection_script_sha256': digest(Path(__file__).resolve()),
        'outputs': {path.name: {'bytes': path.stat().st_size, 'sha256': digest(path)}
                    for path in sorted(output.iterdir()) if path.is_file()},
    })
    if result.returncode:
        raise ValueError('Offline tokenizer inspection failed; inspect retained stderr, no inference was performed')
    print(result.stdout.decode('utf-8', errors='strict'))


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError, subprocess.SubprocessError) as error:
        sys.exit('LFM3 tokenizer inspection stopped: ' + str(error))
