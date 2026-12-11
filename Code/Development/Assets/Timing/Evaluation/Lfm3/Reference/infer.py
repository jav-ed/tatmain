#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12,<3.13"
# dependencies = [
#   "torch==2.15.0+cpu",
#   "transformers==5.20.2",
#   "accelerate==1.15.0",
#   "librosa==1.0.0",
#   "soundfile==0.14.0",
#   "safetensors==0.8.0",
# ]
# [tool.uv.sources]
# torch = { index = "pytorch-cpu" }
# [[tool.uv.index]]
# name = "pytorch-cpu"
# url = "https://download.pytorch.org/whl/cpu"
# explicit = true
# ///
"""One offline original-weight LFM3 CPU float32 inference; retain all returned fields before decoding or comparison."""
import argparse
from dataclasses import fields
from datetime import datetime, timezone
import importlib.metadata
import json
import os
from pathlib import Path
import sys
import time

PACKAGES = ('torch', 'transformers', 'accelerate', 'librosa', 'soundfile', 'safetensors')


def write_bytes(path, raw):
    with path.open('xb') as file:
        file.write(raw)
        file.flush(); os.fsync(file.fileno())


def write_json(path, value):
    write_bytes(path, (json.dumps(value, indent=2, allow_nan=False) + '\n').encode('utf-8'))


def run(options):
    began = time.monotonic()
    os.umask(0o077)
    target = options.run.resolve()
    root = Path(__file__).resolve().parents[7] / 'Local_Data/Audio_Timing/Liquid/Lfm3_Audio'
    if not target.is_relative_to(root) or not (target / 'Request/request.json').is_file():
        raise ValueError('Reference worker requires an existing private request/evidence directory')
    events = target / 'Response/stages.jsonl'

    def event(stage):
        value = {'stage': stage, 'elapsed_seconds': time.monotonic() - began,
                 'utc': datetime.now(timezone.utc).isoformat()}
        with events.open('ab', buffering=0) as file:
            file.write((json.dumps(value) + '\n').encode('utf-8'))
            os.fsync(file.fileno())
        print('Reference stage: ' + stage, file=sys.stderr, flush=True)

    event('importing pinned CPU runtime')
    import torch
    from safetensors.torch import save_file
    from transformers import AutoModelForMultimodalLM, AutoProcessor

    if torch.version.cuda is not None:
        raise ValueError('This reference worker requires the explicitly pinned CPU-only Torch wheel')
    torch.set_num_threads(4)
    torch.set_num_interop_threads(1)
    torch.manual_seed(0)

    def save_tensors(path, tensors):
        if path.exists():
            raise ValueError('Reference tensor evidence already exists: ' + str(path))
        save_file({key: value.detach().cpu().contiguous() for key, value in tensors.items()}, str(path))
        with path.open('rb') as file:
            os.fsync(file.fileno())
        os.chmod(path, 0o600)

    model_path = options.model_dir.resolve()
    event('loading original weights as CPU float32')
    # Explicit CPU float32 and eager attention are the unquantized reference control, not a smaller substitute.
    model = AutoModelForMultimodalLM.from_pretrained(
        str(model_path), dtype=torch.float32, device_map='cpu', attn_implementation='eager',
        local_files_only=True, trust_remote_code=True,
    ).eval()
    kinds = {str(value.dtype) for value in model.parameters() if value.is_floating_point()}
    devices = {str(value.device) for value in model.parameters()}
    if kinds != {'torch.float32'} or devices != {'cpu'}:
        raise ValueError('The reference model did not load entirely as CPU float32')
    write_json(target / 'Request/loaded_model.json', {
        'parameter_count': sum(value.numel() for value in model.parameters()), 'parameter_dtypes': sorted(kinds),
        'parameter_devices': sorted(devices), 'attention_implementation': 'eager',
        'packages': {name: importlib.metadata.version(name) for name in PACKAGES},
    })
    event('loading native processor and codec')
    processor = AutoProcessor.from_pretrained(str(model_path), local_files_only=True, trust_remote_code=True)
    if processor.audio_tokenizer is None:
        raise ValueError('The reference processor did not load its pinned local codec')
    processor.audio_tokenizer.to(device='cpu').eval()
    conversation = [
        {'role': 'system', 'content': 'Perform ASR in Arabic.'},
        {'role': 'user', 'content': [{'type': 'audio', 'audio': str(options.audio.resolve())}]},
    ]
    event('preparing unchanged clip with upstream processor/template')
    inputs = processor.apply_chat_template(
        conversation, add_generation_prompt=True, tokenize=True, return_dict=True, return_tensors='pt',
        load_audio_backend='librosa',
    ).to('cpu')
    if any(not isinstance(value, torch.Tensor) for value in inputs.values()):
        raise ValueError('Unexpected non-tensor model input; explicit retention support is required')
    save_tensors(target / 'Request/model_inputs.safetensors', dict(inputs))
    write_json(target / 'Request/input_tensors.json', {
        key: {'dtype': str(value.dtype), 'shape': list(value.shape)} for key, value in inputs.items()
    })
    prompt = processor.tokenizer.decode(inputs['input_ids'][0], skip_special_tokens=False,
                                        clean_up_tokenization_spaces=False)
    write_bytes(target / 'Request/rendered_prompt.txt', prompt.encode('utf-8'))
    write_bytes(target / 'Request/loaded_generation_config.json', model.generation_config.to_json_string().encode('utf-8'))
    event('generating text with reference speech/mixed suppression')
    generation_started = time.monotonic()
    with torch.inference_mode():
        outputs = model.generate(
            **inputs, max_new_tokens=256, do_sample=False, repetition_penalty=1.0,
            suppress_mixed=True, suppress_audio_out=True, return_dict_in_generate=True,
        )
    generation_seconds = time.monotonic() - generation_started
    event('retaining every returned generation field')
    tensors, descriptions, unsupported = {}, {}, []
    for field in fields(outputs):
        value = getattr(outputs, field.name)
        if isinstance(value, torch.Tensor):
            tensors[field.name] = value
            descriptions[field.name] = {'dtype': str(value.dtype), 'shape': list(value.shape)}
        elif value is None or type(value) in (bool, int, float, str):
            descriptions[field.name] = {'value': value}
        else:
            descriptions[field.name] = {'unsupported_type': type(value).__name__}
            unsupported.append(field.name)
    save_tensors(target / 'Response/generation_output.safetensors', tensors)
    write_json(target / 'Response/generation_output.json', {
        'format': 'lfm3-native-returned-output/v1', 'fields': descriptions,
        'classification': 'untrusted model output; never Quran source text',
        'generation_seconds': generation_seconds, 'suppress_mixed': True, 'suppress_audio_out': True,
    })
    if 'sequences' not in tensors:
        raise ValueError('The reference implementation returned no sequence IDs; retained fields cannot substitute')
    width = inputs['input_ids'].shape[1]
    generated = outputs.sequences[0, width:]
    # Retain both the full token view and the readable special-token-free view, without whitespace cleanup.
    full = processor.decode(outputs.sequences[0], skip_special_tokens=False, clean_up_tokenization_spaces=False)
    text = processor.decode(generated, skip_special_tokens=True, clean_up_tokenization_spaces=False)
    write_bytes(target / 'Response/full_sequence_decoded.txt', full.encode('utf-8'))
    write_bytes(target / 'Response/transcript.txt', text.encode('utf-8'))
    write_json(target / 'Response/generation_summary.json', {
        'prompt_tokens': width, 'returned_generated_tokens': generated.numel(), 'generation_seconds': generation_seconds,
        'maximum_generated_tokens': 256, 'last_returned_token_id': int(generated[-1]) if generated.numel() else None,
    })
    sys.stdout.buffer.write(text.encode('utf-8'))
    sys.stdout.buffer.flush()
    if unsupported:
        raise ValueError('Reference output includes unsupported fields requiring explicit retention: ' + ', '.join(unsupported))
    if not text or generated.numel() >= 256:
        raise ValueError('Reference output is empty or may have reached the generation cap; evidence retained, no automatic retry')
    event('reference output retained')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--runtime-info', action='store_true', help='prepare/report the pinned runtime without loading any model')
    parser.add_argument('--model-dir', type=Path)
    parser.add_argument('--audio', type=Path)
    parser.add_argument('--run', type=Path)
    options = parser.parse_args()
    if options.runtime_info:
        print(json.dumps({'python': sys.executable, 'python_version': sys.version,
                          'packages': {name: importlib.metadata.version(name) for name in PACKAGES}}, indent=2))
        return
    if any(value is None for value in (options.model_dir, options.audio, options.run)):
        parser.error('Model directory, audio and retained run directory are all required')
    run(options)


if __name__ == '__main__':
    main()
