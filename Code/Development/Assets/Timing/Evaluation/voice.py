#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = ["numpy>=2,<3", "matplotlib>=3.9,<4", "onnxruntime>=1.16,<2"]
# ///
"""CPU-only Silero VAD diagnostic. It suggests review locations, never deletes audio or certifies ayah/word timing."""
import argparse
import hashlib
import io
import json
from pathlib import Path
import shutil
import sys
import time
import wave

import numpy as np
import onnxruntime as ort
from acoustic import intervals

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from audio import clip
from reference import REPO, prepared, verified

MODEL_SHA = '1a153a22f4509e292a94e67d6f9b85e8deb25b4988682b7e174c65279d8788e3'
UPSTREAM = '066409f3d9db45a30d21dfcbf9147826ffdd7052'


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--audio', type=Path, required=True)
    parser.add_argument('--input-receipt', type=Path, required=True)
    parser.add_argument('--out', type=Path, required=True)
    parser.add_argument('--archive', type=Path)
    args = parser.parse_args()
    out, audit = args.out.resolve(), (REPO / 'Scratch/Audit').resolve()
    if out == audit or not out.is_relative_to(audit) or out.exists() or args.out.is_symlink():
        parser.error('Use a new output folder strictly below Scratch/Audit')
    raw, identity = clip(args.audio, 300)
    _, receipt = prepared(args.input_receipt, identity)
    model = REPO / 'Repos/silero-vad/src/silero_vad/data/silero_vad.onnx'
    if not model.is_file() or hashlib.sha256(model.read_bytes()).hexdigest() != MODEL_SHA:
        raise ValueError('Missing or changed pinned Silero model; use the documented reference clone')
    with wave.open(io.BytesIO(raw), 'rb') as audio:
        samples = np.frombuffer(audio.readframes(audio.getnframes()), dtype='<i2').astype(np.float32) / 32768
    options = ort.SessionOptions()
    options.inter_op_num_threads = 1
    options.intra_op_num_threads = 1
    session = ort.InferenceSession(str(model), providers=['CPUExecutionProvider'], sess_options=options)
    if {item.name for item in session.get_inputs()} != {'input', 'state', 'sr'}:
        raise ValueError('Pinned VAD model input contract changed')
    # Silero's MIT state/context contract, adapted to NumPy only: 512 new samples, 64 context,
    # recurrent [2,1,128] float32 state at 16 kHz. Copyright/permission: silero_Notice.txt.
    state, context = np.zeros((2, 1, 128), np.float32), np.zeros((1, 64), np.float32)
    probabilities, started = [], time.monotonic()
    for start in range(0, len(samples), 512):
        block = samples[start:start + 512]
        if len(block) < 512: block = np.pad(block, (0, 512 - len(block)))
        value = np.concatenate((context, block.reshape(1, 512)), axis=1)
        prediction, state = session.run(None, {'input': value, 'state': state, 'sr': np.array(16000, np.int64)})
        probability = float(prediction[0, 0])
        if not np.isfinite(probability) or not 0 <= probability <= 1:
            raise ValueError('VAD returned invalid probability; no speech label substituted')
        probabilities.append(probability)
        context = value[:, -64:]
    elapsed = time.monotonic() - started
    values = np.array(probabilities)
    hop = 512 / 16000
    quiet = {str(threshold): intervals(values < threshold, hop) for threshold in (.2, .35, .5)}
    timing_raw, _ = verified(receipt['published_ayah_timing']['path'])
    provider = json.loads(timing_raw)
    proposed = []
    for gap in quiet['0.2']:
        center = (gap['start_seconds'] + gap['end_seconds']) / 2
        if not 60 <= center <= 180: continue
        absolute = center + receipt['original_offset_seconds']
        nearest = min(provider, key=lambda row: abs(row['end_time'] / 1000 - absolute))
        proposed.append({**gap, 'original_center_seconds': absolute, 'nearest_published_ayah_end': nearest['ayah'],
                         'distance_to_published_ayah_end_seconds': abs(nearest['end_time'] / 1000 - absolute),
                         'review_required': True})
    report = {'format': 'speech-vad-review/v1', 'review_required': True, 'app_adoption': False,
              'source': identity, 'recording': receipt['recording'], 'model_sha256': MODEL_SHA,
              'upstream_commit': UPSTREAM, 'model_bytes': model.stat().st_size, 'licence': 'MIT',
              'onnxruntime': ort.__version__, 'numpy': np.__version__, 'provider': 'CPUExecutionProvider',
              'threads': 1, 'frame_seconds': hop, 'padded_tail_samples': (-len(samples)) % 512,
              'inference_elapsed_seconds': elapsed, 'low_probability_intervals': quiet,
              'cut_candidates_60_to_180_seconds': proposed,
              'limitation': 'VAD is not phonetic truth. Sustained vowels, breaths and Quran recitation need reviewed checks.'}
    out.mkdir(parents=True)
    for name, data in [('voice.json', report), ('probabilities.json', {'frame_seconds': hop, 'values': probabilities})]:
        with (out / name).open('x') as file: file.write(json.dumps(data, indent=2, allow_nan=False) + '\n')
    if args.archive:
        target = args.archive.resolve()
        owner = (REPO / 'Project_Manag/Docs/Investigation/Audio_Timing/Reference').resolve()
        if target == owner or not target.is_relative_to(owner) or target.exists():
            raise ValueError('Use a new durable voice-proof folder under the investigation Reference')
        target.mkdir(parents=True)
        for name in ('voice.json', 'probabilities.json'): shutil.copyfile(out / name, target / name)
    print(json.dumps({'cpu_seconds': elapsed, 'model_bytes': model.stat().st_size,
                      'quiet_intervals_at_p02': len(quiet['0.2']), 'candidate_cuts': proposed}, indent=2))


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError) as error:
        detail = str(error) if isinstance(error, ValueError) else type(error).__name__
        sys.exit('Voice diagnostic stopped: ' + detail)
