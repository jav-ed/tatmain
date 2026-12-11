#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Generate and retain three ordinary speech samples in the existing pinned CPU runtime, loading the model once."""
import argparse
from dataclasses import fields
from datetime import datetime, timezone
import importlib.metadata
import json
import os
from pathlib import Path
import sys
import time

REPO = Path(__file__).resolve().parents[4]
ROOT = REPO / 'Local_Data/Speech/Lfm3'


def save_bytes(path, raw):
    with path.open('xb') as file:
        file.write(raw)
        file.flush(); os.fsync(file.fileno())


def save_json(path, value):
    save_bytes(path, (json.dumps(value, ensure_ascii=False, indent=2, allow_nan=False) + '\n').encode('utf-8'))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--run', type=Path, required=True)
    options = parser.parse_args()
    target = options.run.resolve()
    if not target.is_relative_to(ROOT) or not (target / 'Request/request.json').is_file():
        raise ValueError('Speech worker requires an existing private request directory')
    os.umask(0o077)
    began = time.monotonic()
    plan = json.loads((target / 'Request/request.json').read_text())
    samples = json.loads((target / 'Request/samples.json').read_text())

    def event(stage, language=None):
        value = {'stage': stage, 'language': language, 'elapsed_seconds': time.monotonic() - began,
                 'utc': datetime.now(timezone.utc).isoformat()}
        with (target / 'Response/stages.jsonl').open('ab', buffering=0) as file:
            file.write((json.dumps(value) + '\n').encode('utf-8')); os.fsync(file.fileno())
        print('Speech stage: ' + stage + (' [' + language + ']' if language else ''), file=sys.stderr, flush=True)

    event('importing pinned CPU runtime')
    import numpy as np
    import soundfile as sf
    import torch
    from safetensors.torch import save_file
    from transformers import AutoModelForMultimodalLM, AutoProcessor

    runtime = json.loads((target / 'Request/Runtime/runtime.json').read_text())
    if torch.version.cuda is not None or any(importlib.metadata.version(name) != version
                                             for name, version in runtime['packages'].items()):
        raise ValueError('Speech worker must use the exact checked CPU-only reference runtime')
    torch.set_num_threads(4)
    torch.set_num_interop_threads(1)

    def save_tensors(path, tensors):
        if path.exists():
            raise ValueError('Retained speech tensor output already exists: ' + str(path))
        save_file({key: value.detach().cpu().contiguous() for key, value in tensors.items()}, str(path))
        with path.open('rb') as file: os.fsync(file.fileno())

    def retain_returned(folder, stem, output):
        tensors, description, unsupported = {}, {}, []
        for field in fields(output):
            value = getattr(output, field.name)
            if isinstance(value, torch.Tensor):
                tensors[field.name] = value
                description[field.name] = {'dtype': str(value.dtype), 'shape': list(value.shape)}
            elif value is None or type(value) in (bool, int, float, str):
                description[field.name] = {'value': value}
            else:
                description[field.name] = {'unsupported_type': type(value).__name__}
                unsupported.append(field.name)
        save_tensors(folder / (stem + '.safetensors'), tensors)
        save_json(folder / (stem + '.json'), {'fields': description, 'classification': 'untrusted generated speech'})
        if unsupported:
            raise ValueError('Returned speech fields need explicit retention support: ' + ', '.join(unsupported))

    event('loading original weights as CPU float32')
    model_path = plan['model_directory']
    model = AutoModelForMultimodalLM.from_pretrained(
        model_path, dtype=torch.float32, device_map='cpu', attn_implementation='eager',
        local_files_only=True, trust_remote_code=True,
    ).eval()
    dtypes = {str(value.dtype) for value in model.parameters() if value.is_floating_point()}
    devices = {str(value.device) for value in model.parameters()}
    if dtypes != {'torch.float32'} or devices != {'cpu'}:
        raise ValueError('Speech model did not load entirely as CPU float32')
    save_json(target / 'Request/Model/loaded.json', {
        'parameter_count': sum(value.numel() for value in model.parameters()),
        'parameter_dtypes': sorted(dtypes), 'parameter_devices': sorted(devices),
        'attention_implementation': 'eager', 'packages': runtime['packages'],
    })
    save_bytes(target / 'Request/Model/generation_config.json', model.generation_config.to_json_string().encode('utf-8'))
    event('loading native processor and speech codec')
    processor = AutoProcessor.from_pretrained(model_path, local_files_only=True, trust_remote_code=True)
    if processor.audio_tokenizer is None:
        raise ValueError('The pinned speech processor did not load its codec')
    codec = processor.audio_tokenizer.to(device='cpu').eval()
    results = []
    for item in samples['samples']:
        request, output = target / 'Request' / item['id'], target / 'Response' / item['id']
        request.mkdir(mode=0o700); output.mkdir(mode=0o700)
        torch.manual_seed(plan['seed_per_sample'])
        conversation = [
            {'role': 'system', 'content': 'Perform TTS in ' + item['language'] + ' using a ' + plan['voice'] + ' voice.'},
            {'role': 'user', 'content': item['text']},
            {'role': 'assistant', 'content': '<|audio_start|>'},
        ]
        save_json(request / 'conversation.json', conversation)
        save_bytes(request / 'input.txt', item['text'].encode('utf-8'))
        event('preparing full native TTS template', item['id'])
        inputs = processor.apply_chat_template(conversation, continue_final_message=True, tokenize=True,
                                               return_dict=True, return_tensors='pt').to('cpu')
        if any(not isinstance(value, torch.Tensor) for value in inputs.values()):
            raise ValueError('Speech input contains an unsupported non-tensor field')
        save_tensors(request / 'inputs.safetensors', dict(inputs))
        save_json(request / 'inputs.json', {key: {'dtype': str(value.dtype), 'shape': list(value.shape)}
                                            for key, value in inputs.items()})
        prompt = processor.tokenizer.decode(inputs['input_ids'][0], skip_special_tokens=False,
                                            clean_up_tokenization_spaces=False)
        save_bytes(request / 'rendered_prompt.txt', prompt.encode('utf-8'))
        event('generating speech codes', item['id'])
        start = time.monotonic()
        with torch.inference_mode():
            generated = model.generate(
                **inputs, max_new_tokens=plan['maximum_generated_slots_per_sample'],
                do_sample=plan['do_sample'], repetition_penalty=plan['text_repetition_penalty'],
                audio_temperature=plan['audio_temperature'], audio_top_k=plan['audio_top_k'],
                audio_repetition_penalty=plan['audio_repetition_penalty'],
                audio_repetition_window=plan['audio_repetition_window'], return_dict_in_generate=True,
            )
        generation_seconds = time.monotonic() - start
        # The speech codes are primary evidence. A codec/export failure must not require another generation.
        retain_returned(output, 'generation', generated)
        full = processor.decode(generated.sequences[0], skip_special_tokens=False, clean_up_tokenization_spaces=False)
        save_bytes(output / 'decoded_sequence.txt', full.encode('utf-8'))
        frames = int(generated.audio_lengths[0])
        if frames <= 0 or frames > plan['maximum_generated_slots_per_sample']:
            raise ValueError('Speech generation returned an empty or unbounded audio sequence; raw fields retained')
        event('decoding retained speech codes', item['id'])
        start = time.monotonic()
        with torch.inference_mode():
            decoded = codec.decode(generated.audio_codes[:1, :, :frames], return_dict=True)
        codec_seconds = time.monotonic() - start
        retain_returned(output, 'codec', decoded)
        waveform = decoded.audio_values[0].float().cpu().numpy()
        if waveform.ndim != 1 or waveform.size == 0 or not np.isfinite(waveform).all():
            raise ValueError('Decoded speech is empty, non-mono or nonfinite; raw output retained')
        # Float WAV preserves every returned sample. PCM16 is only a browser-friendly listening copy;
        # neither receives a gain change, trimming, noise removal or a silent clipping operation.
        sf.write(str(output / 'waveform.wav'), waveform, plan['sample_rate'], subtype='FLOAT')
        peak = float(np.abs(waveform).max())
        if not 0 < peak < 1:
            raise ValueError('Speech waveform is silent or exceeds the PCM16 range; raw float WAV retained without clipping')
        sf.write(str(output / 'sample.wav'), waveform, plan['sample_rate'], subtype='PCM_16')
        for name in ('waveform.wav', 'sample.wav'):
            with (output / name).open('rb') as file: os.fsync(file.fileno())
        restored, sample_rate = sf.read(str(output / 'waveform.wav'), dtype='float32')
        if sample_rate != plan['sample_rate'] or not np.array_equal(restored, waveform):
            raise ValueError('Float WAV export differs from the exact returned waveform')
        last = int(generated.sequences[0, int(generated.sequence_lengths[0]) - 1])
        eos = model.generation_config.eos_token_id
        eos_ids = eos if isinstance(eos, list) else [eos]
        result = {'id': item['id'], 'language': item['language'], 'voice': plan['voice'],
                  'audio_frames': frames, 'samples': int(waveform.size), 'sample_rate': sample_rate,
                  'duration_seconds': waveform.size / sample_rate, 'generation_seconds': generation_seconds,
                  'codec_seconds': codec_seconds, 'peak_amplitude': peak,
                  'rms_amplitude': float(np.sqrt(np.mean(waveform.astype(np.float64)**2))),
                  'last_returned_token_id': last, 'complete': last in eos_ids,
                  'listening_review': 'pending', 'audio_path': (output / 'sample.wav').relative_to(target).as_posix()}
        save_json(output / 'summary.json', result)
        results.append(result)
        print(json.dumps(result), flush=True)
        if not result['complete']:
            raise ValueError('Speech generation did not stop on a configured end token; partial sample retained without retry')
        event('sample retained and WAV verified', item['id'])
        del inputs, generated, decoded, waveform, restored
    save_json(target / 'Response/summary.json', {'format': 'lfm3-local-speech-batch/v1', 'samples': results,
                                                'listening_review': 'pending', 'app_adoption': False})
    event('all three speech samples retained')


if __name__ == '__main__':
    main()
