#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = ["numpy>=2,<3", "matplotlib>=3.9,<4"]
# ///
"""Inspect RMS/spectral features and numeric ASR intervals; quiet-region flags never certify silence or repair timings."""
import argparse
import io
import json
import math
from pathlib import Path
import sys
import wave

import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from audio import clip
from reference import REPO, prepared, verified

HOP = .02


def intervals(mask, hop=HOP, minimum_seconds=.4):
    edges = np.diff(np.concatenate(([False], mask, [False])).astype(np.int8))
    return [{'start_seconds': round(int(a) * hop, 6), 'end_seconds': round(int(b) * hop, 6),
             'duration_seconds': round((int(b) - int(a)) * hop, 6)}
            for a, b in zip(np.flatnonzero(edges == 1), np.flatnonzero(edges == -1)) if (b - a) * hop >= minimum_seconds]


def overlap(start, end, gap):
    return max(0, min(end, gap['end_seconds']) - max(start, gap['start_seconds']))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--audio', type=Path, required=True)
    parser.add_argument('--input-receipt', type=Path, required=True)
    parser.add_argument('--timing-audit', type=Path, required=True)
    parser.add_argument('--comparison', type=Path, required=True)
    parser.add_argument('--out', type=Path, required=True)
    args = parser.parse_args()
    out, audit_root = args.out.resolve(), (REPO / 'Scratch/Audit').resolve()
    if out == audit_root or not out.is_relative_to(audit_root) or out.exists() or args.out.is_symlink():
        parser.error('Use a new output directory strictly below Scratch/Audit')
    raw, identity = clip(args.audio, 300)
    _, receipt = prepared(args.input_receipt, identity)
    audit = json.loads(args.timing_audit.read_text())
    comparison = json.loads(args.comparison.read_text())
    if audit.get('format') != 'speech-timing-audit/v1' or comparison.get('recording') != receipt['recording']:
        raise ValueError('Acoustic review needs matching numeric audit/reference identities')
    with wave.open(io.BytesIO(raw), 'rb') as audio:
        pcm = audio.readframes(audio.getnframes())
    samples = np.frombuffer(pcm, dtype='<i2').astype(np.float32) / 32768
    size = 320
    frames = samples[:len(samples) // size * size].reshape(-1, size)
    rms = np.sqrt(np.mean(frames ** 2, axis=1))
    db = 20 * np.log10(np.maximum(rms, 1e-12))
    power = np.abs(np.fft.rfft(frames * np.hanning(size), axis=1)) ** 2
    frequencies = np.fft.rfftfreq(size, 1 / 16000)
    total = power.sum(axis=1)
    band = power[:, (frequencies >= 100) & (frequencies <= 4000)].sum(axis=1)
    fraction = np.divide(band, total, out=np.zeros_like(total), where=total > 0)
    centroid = np.divide((power * frequencies).sum(axis=1), total, out=np.zeros_like(total), where=total > 0)
    quiet = {str(level): intervals(db <= level) for level in (-50, -60)}
    rows, valid_rows = [], []
    for observation in audit['observations']:
        start, end = observation['start_seconds'], observation['end_seconds']
        row = {'observation_index': observation['observation_index'], 'review_flags': []}
        valid = all(type(value) in (int, float) and math.isfinite(value) for value in (start, end))
        if not valid or not 0 <= start < end <= identity['duration_seconds']:
            row['review_flags'].append('invalid_bounds_excluded_from_acoustic_metrics')
            rows.append(row)
            continue
        row.update(start_seconds=start, end_seconds=end, duration_seconds=end - start)
        a, b = max(0, int(start / HOP)), min(len(db), math.ceil(end / HOP))
        row['quiet_frame_fraction_50dbfs'] = float(np.mean(db[a:b] <= -50))
        row['median_rms_dbfs'] = float(np.median(db[a:b]))
        row['median_100_4000hz_energy_fraction'] = float(np.median(fraction[a:b]))
        row['largest_quiet_overlap_seconds'] = max([overlap(start, end, gap) for gap in quiet['-50']], default=0)
        if row['largest_quiet_overlap_seconds'] >= .5:
            row['review_flags'].append('covers_at_least_500ms_of_low_energy')
        if row['quiet_frame_fraction_50dbfs'] >= .8:
            row['review_flags'].append('at_least_80_percent_low_energy_frames')
        rows.append(row)
        valid_rows.append(row)
    if not valid_rows:
        raise ValueError('No valid model intervals are available for acoustic diagnostics')
    refs = {index: [] for index in range(len(rows))}
    for word in comparison['words']:
        if word['unambiguous_exact_anchor']:
            refs[word['possible_observation_indices'][0]].append({key: word[key] for key in ('surah', 'ayah', 'word')})
    for row in rows:
        row['exact_source_references'] = refs[row['observation_index']]
    # Per-ayah recordings have no independent publisher boundary labels. Energy diagnostics still
    # apply, while publisher comparisons are explicitly unavailable rather than borrowed or guessed.
    provider = None
    if receipt['format'] != 'speech-timing-ayah/v1':
        timing_raw, _ = verified(receipt['published_ayah_timing']['path'])
        provider = json.loads(timing_raw)
    offset = receipt['original_offset_seconds']
    proposed = []
    for gap in quiet['-50']:
        center = (gap['start_seconds'] + gap['end_seconds']) / 2
        if provider is None or not 60 <= center <= 180:
            continue
        nearest = min(provider, key=lambda row: abs(row['end_time'] / 1000 - (offset + center)))
        proposed.append({**gap, 'center_seconds': center, 'original_center_seconds': offset + center,
                         'nearest_published_ayah_end': nearest['ayah'],
                         'distance_to_published_ayah_end_seconds': abs(nearest['end_time'] / 1000 - offset - center),
                         'review_required': True})
    first, last = min(row['start_seconds'] for row in valid_rows), max(row['end_seconds'] for row in valid_rows)
    centers = (np.arange(len(db)) + .5) * HOP
    outside = (centers < first) | (centers > last)
    report = {'format': 'speech-acoustic-review/v1', 'review_required': True, 'app_adoption': False,
              'source': identity, 'recording': receipt['recording'], 'original_offset_seconds': offset,
              'method': {'frame_seconds': HOP, 'rms_quiet_thresholds_dbfs': [-50, -60], 'minimum_quiet_run_seconds': .4,
                         'spectral_band_hz': [100, 4000], 'feature': 'Hann-window RFFT; descriptive energy fraction/centroid',
                         'limitation': 'Low energy is not a phonetic word label; quiet recitation/noise/breathing need listening.'},
              'versions': {'numpy': np.__version__, 'matplotlib': matplotlib.__version__},
              'rms_dbfs_percentiles': {str(q): float(np.percentile(db, q)) for q in (5, 50, 95)},
              'quiet_intervals': quiet, 'pause_candidates_60_to_180_seconds': proposed,
              'published_boundary_comparison_available': provider is not None,
              'model_bounds_valid': audit['valid'], 'observation_count': len(rows),
              'flagged_observations': sum(bool(row['review_flags']) for row in rows),
              'above_minus45dbfs_seconds_outside_model_span': float(np.sum(outside & (db > -45)) * HOP),
              'discarded_tail_samples_for_features': len(samples) % size, 'observations': rows}
    out.mkdir(parents=True)
    with (out / 'acoustic.json').open('x') as file:
        file.write(json.dumps(report, indent=2, allow_nan=False) + '\n')
    track = {'frame_seconds': HOP, 'rms_dbfs': db.round(3).tolist(),
             'band_fraction': fraction.round(4).tolist(), 'spectral_centroid_hz': centroid.round(1).tolist()}
    with (out / 'features.json').open('x') as file:
        file.write(json.dumps(track, separators=(',', ':'), allow_nan=False) + '\n')
    figure, axes = plt.subplots(3, 1, figsize=(15, 9), constrained_layout=True)
    axes[0].plot(centers, db, color='#234d62', linewidth=.6)
    for threshold in (-50, -60): axes[0].axhline(threshold, linestyle='--', linewidth=.7, label=f'{threshold} dBFS')
    for row in valid_rows:
        if row['review_flags']: axes[0].axvspan(row['start_seconds'], row['end_seconds'], color='#c85b32', alpha=.25)
    axes[0].set(ylabel='RMS dBFS', ylim=(-95, 0),
                title=f"Surah {receipt['reference']['surah']}: waveform energy and flagged ASR word intervals")
    axes[0].legend(loc='lower right')
    axes[1].plot(centers, fraction, linewidth=.6, color='#29785c')
    axes[1].set(ylabel='100–4000 Hz energy fraction', ylim=(0, 1))
    axes[2].plot(centers, centroid, linewidth=.6, color='#644384')
    axes[2].set(ylabel='Spectral centroid (Hz)', xlabel='Seconds from the analysis-window start')
    for axis in axes: axis.set_xlim(0, identity['duration_seconds']); axis.grid(alpha=.2)
    figure.savefig(out / 'overview.png', dpi=130)
    plt.close(figure)
    selected = sorted([row for row in valid_rows if row['review_flags']],
                      key=lambda row: row['largest_quiet_overlap_seconds'], reverse=True)[:3]
    examples = []
    for row in selected:
        start, end = max(0, row['start_seconds'] - .4), min(identity['duration_seconds'], row['end_seconds'] + .4)
        name = f"observation_{row['observation_index']:04d}.wav"
        with wave.open(str(out / name), 'wb') as file:
            file.setnchannels(1); file.setsampwidth(2); file.setframerate(16000)
            file.writeframes(pcm[round(start * 16000) * 2:round(end * 16000) * 2])
        examples.append({'observation_index': row['observation_index'], 'snippet': name,
                         'original_start_seconds': offset + start, 'original_end_seconds': offset + end})
    with (out / 'review_examples.json').open('x') as file:
        file.write(json.dumps(examples, indent=2) + '\n')
    print(json.dumps({key: report[key] for key in ('model_bounds_valid', 'observation_count', 'flagged_observations',
                                                 'above_minus45dbfs_seconds_outside_model_span')}, indent=2))
    print('Candidate quiet cuts:', len(proposed), '; unreviewed audio examples:', len(examples))


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError) as error:
        detail = str(error) if isinstance(error, ValueError) else type(error).__name__
        sys.exit('Acoustic review stopped: ' + detail)
