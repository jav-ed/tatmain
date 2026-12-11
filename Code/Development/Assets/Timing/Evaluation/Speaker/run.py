#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# dependencies = ["numpy>=2,<3", "matplotlib>=3.9,<4", "sherpa-onnx==2.0.1"]
# ///
"""Compare the voice across the retained Al-Ma'idah recording with same-reciter and other-reciter controls.
It is evidence for the owner's listening, never an identification of a speaker and never a timing approval."""
import argparse
from datetime import datetime, timezone
from pathlib import Path
import sys
import time

import numpy as np

SPEAKER = Path(__file__).resolve().parent
sys.path.insert(0, str(SPEAKER.parents[1] / 'Review'))  # source.py adds the Timing folder itself
from source import load
from Archive.cache import REPO, write

import analysis
import controls
from decode import RATE, WINDOW, decode, voiced_starts
from embed import embed, extractor
from models import MODELS, model_path
from plot import draw

# The two excerpts the owner reported as different reciters.
AYAH_A, AYAH_B = 1, 65
MIN_RUN = 3  # at least three consecutive windows, about eight seconds, before a stretch is reported


def inside(sources, ayah, starts):
    row = sources.ayahs[ayah - 1]
    begin, end = row['publisher_start_ms'] * RATE // 1000, row['publisher_end_ms'] * RATE // 1000
    picks = np.flatnonzero((starts >= begin) & (starts + WINDOW <= end))
    if picks.size < 3:
        raise ValueError(f'Ayah {ayah} holds fewer than three voiced windows inside its published interval')
    return picks


def ayah_of(sources, seconds):
    ms = seconds * 1000
    for row in sources.ayahs:
        if row['publisher_start_ms'] <= ms < row['publisher_end_ms']:
            return row['ayah']
    return 0  # the opening or a pause: the published times leave gaps between ayahs


def describe(sources, found):
    return [{'start_s': round(a, 1), 'end_s': round(b, 1), 'windows': n,
             'ayahs': sorted({ayah_of(sources, t) for t in np.arange(a, b, 2.0)})} for a, b, n in found]


def versus(sources, starts, main, center, same, other):
    """How surah 5 and the controls score against one ayah's voice centre."""
    same_scores = {label: vectors @ center for label, vectors in same.items()}
    other_scores = {label: vectors @ center for label, vectors in other.items()}
    pooled_same, pooled_other = np.concatenate(list(same_scores.values())), np.concatenate(list(other_scores.values()))
    scores, low = main @ center, float(np.percentile(pooled_same, 5))
    medians = lambda group: {label: round(float(np.median(v)), 4) for label, v in group.items()}
    report = {'surah5_windows': analysis.spread(scores),
              'same_reciter_other_surahs': analysis.spread(pooled_same), 'per_surah_median': medians(same_scores),
              'other_reciters': analysis.spread(pooled_other), 'per_reciter_median': medians(other_scores),
              'auc_same_vs_other': analysis.auc(pooled_same, pooled_other),
              'surah5_fraction_below_same_reciter_p05': round(float((scores < low).mean()), 4),
              'unlike_runs': describe(sources, analysis.runs(scores < low, starts, MIN_RUN))}
    return report, scores, (low, float(np.percentile(pooled_same, 95)))


def measure(name, sources, samples, starts, same_audio, other_audio, codec):
    model = extractor(name)
    began = time.monotonic()
    main = embed(model, samples, starts, 'surah 5')
    same = {label: embed(model, s, st, label) for label, s, st in same_audio}
    other = {label: embed(model, s, st, label) for label, s, st in other_audio}
    original, copy, codec_starts = codec
    codec_cosine = np.einsum('ij,ij->i', embed(model, original, codec_starts, 'codec original'),
                             embed(model, copy, codec_starts, 'codec copy'))
    picks = {AYAH_A: inside(sources, AYAH_A, starts), AYAH_B: inside(sources, AYAH_B, starts)}
    centers = {ayah: analysis.centroid(main[index]) for ayah, index in picks.items()}
    report = {'model_file': MODELS[name]['file'], 'model_sha256': MODELS[name]['sha256'], 'vector_size': int(main.shape[1]),
              'ayah_windows': {str(a): int(i.size) for a, i in picks.items()},
              'ayah_1_vs_ayah_65_centre_cosine': round(float(centers[AYAH_A] @ centers[AYAH_B]), 4),
              'codec_only_copy_cosine': analysis.spread(codec_cosine)}
    scores, band = {}, {}
    for ayah, center in centers.items():
        report[f'versus_ayah_{ayah}'], scores[ayah], band[ayah] = versus(sources, starts, main, center, same, other)
    labels, cosine = analysis.two_means(main)
    minority = int(np.argmin([(labels == k).sum() for k in (0, 1)]))
    report['two_means'] = {
        'surah5_cluster_windows': [int((labels == k).sum()) for k in (0, 1)], 'surah5_centre_cosine': round(cosine, 4),
        'single_voice_baseline_centre_cosine': {l: round(analysis.two_means(v)[1], 4) for l, v in same.items()},
        'ayah_1_windows_per_cluster': [int((labels[picks[AYAH_A]] == k).sum()) for k in (0, 1)],
        'ayah_65_windows_per_cluster': [int((labels[picks[AYAH_B]] == k).sum()) for k in (0, 1)],
        'smaller_cluster_runs': describe(sources, analysis.runs(labels == minority, starts, MIN_RUN))}
    report['seconds_taken'] = round(time.monotonic() - began, 1)
    return report, {'scores': scores, 'band': band, 'labels': labels, 'vectors': main}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--out', type=Path, required=True)
    args = parser.parse_args()
    out, audit = args.out.resolve(), (REPO / 'Scratch/Audit').resolve()
    if out == audit or not out.is_relative_to(audit) or out.exists() or args.out.is_symlink():
        parser.error('Use a new output folder strictly below Scratch/Audit')
    for name in MODELS:
        model_path(name)  # fails early, before any decoding, when a pinned model is missing
    sources = load()
    print('Decoding the pinned Al-Ma\'idah original and the controls...', flush=True)
    samples = decode(sources.audio)
    starts = voiced_starts(samples)
    same_audio, other_audio, codec = list(controls.same_voice()), list(controls.other_reciters()), controls.codec_pair()
    out.mkdir(parents=True)
    models, report, drawn = {}, {}, {}
    for name in MODELS:
        print(f'{name}: {len(starts)} surah 5 windows', flush=True)
        report[name], drawn[name] = measure(name, sources, samples, starts, same_audio, other_audio, codec)
        np.savez_compressed(out / f'{name}_surah5.npz', starts=starts, vectors=drawn[name]['vectors'].astype(np.float32))
    intervals = [(r['publisher_start_ms'] * RATE // 1000, r['publisher_end_ms'] * RATE // 1000) for r in sources.ayahs]
    spans = {a: (intervals[a - 1][0] / RATE, intervals[a - 1][1] / RATE) for a in (AYAH_A, AYAH_B)}
    first = next(iter(MODELS))
    draw(out / 'overview.png', starts, drawn, spans, analysis.ayah_matrix(starts, drawn[first]['vectors'], intervals))
    write(out / 'report.json', {
        'format': 'speaker-embedding-comparison/v1', 'created_utc': datetime.now(timezone.utc).isoformat(),
        'recording_sha256': sources.metadata['recording_sha256'], 'surah': 5,
        'window_seconds': WINDOW // RATE, 'surah5_voiced_windows': int(starts.size),
        'published_times_used_only_as': 'labels for the two reported ayahs and for naming the ayah of a stretch',
        'controls': {'same_reciter_surahs': list(controls.KURDI_SURAHS), 'other_reciter_editions': list(controls.CLOUD_EDITIONS),
                     'codec_surah': controls.CODEC_SURAH},
        'models': report, 'speaker_identity_claimed': False, 'listening_approved': False})
    print('Report and picture written to', out)


if __name__ == '__main__':
    main()
