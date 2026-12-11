#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Review numeric pilot outputs against provider ayah intervals; never certify a word boundary from text alone."""
import argparse
import json
from pathlib import Path
import sys

from reference import REPO, prepared, verified


def review(receipt_path, candidate_path, comparison_path):
    candidate = json.loads(candidate_path.read_text())
    comparison = json.loads(comparison_path.read_text())
    if candidate.get('format') != 'speech-timing-observations/v1' or comparison.get('format') != 'speech-reference-comparison/v1':
        raise ValueError('Review needs the pilot observation and reference-comparison formats')
    _, receipt = prepared(receipt_path, candidate['source'])
    if comparison['reference_source'] != receipt['reference']['source'] or comparison['recording'] != receipt['recording']:
        raise ValueError('Comparison identities do not match the verified input receipt')
    observations, words = candidate['observations'], comparison['words']
    if len(observations) != comparison['observed_word_units'] or len(words) != len(receipt['reference']['words']):
        raise ValueError('Reference, comparison and observation counts disagree')
    for row, original in zip(words, receipt['reference']['words']):
        if any(row.get(key) != value for key, value in original.items()):
            raise ValueError('Comparison references differ from the unchanged imported byte spans')
        if row['unambiguous_exact_anchor']:
            choices = row['possible_observation_indices']
            if len(choices) != 1 or row['timing'] != observations[choices[0]]:
                raise ValueError('An exact anchor points to another numeric observation')
    raw, _ = verified(receipt['published_ayah_timing']['path'])
    boundaries = []
    for index, bounds in enumerate(json.loads(raw)):
        ayah_words = [row for row in words if row['ayah'] == bounds['ayah']]
        first, last = ayah_words[0], ayah_words[-1]
        row = {'ayah': bounds['ayah'], 'published_start_seconds': bounds['start_time'] / 1000,
               'published_end_seconds': bounds['end_time'] / 1000}
        # The imported first row can include an opening before the provider's first-ayah interval.
        # Comparing those different anchors would manufacture an error, so leave that start unscored.
        if index == 0:
            row['start_comparison'] = 'unscored: first imported word is not assumed to be the provider first-ayah start'
        elif not first['unambiguous_exact_anchor']:
            row['start_comparison'] = 'unresolved: first canonical word lacks an unambiguous exact anchor'
        else:
            row['candidate_start_seconds'] = first['timing']['start_seconds']
            row['start_delta_seconds'] = round(row['candidate_start_seconds'] - row['published_start_seconds'], 6)
        if not last['unambiguous_exact_anchor']:
            row['end_comparison'] = 'unresolved: last canonical word lacks an unambiguous exact anchor'
        else:
            row['candidate_end_seconds'] = last['timing']['end_seconds']
            row['end_delta_seconds'] = round(row['candidate_end_seconds'] - row['published_end_seconds'], 6)
        boundaries.append(row)
    return {'format': 'speech-timing-review/v1', 'review_required': True, 'app_adoption': False,
            'recording': receipt['recording'], 'reference_source': receipt['reference']['source'],
            'canonical_words': len(words), 'model_word_units': len(observations),
            'exact_anchors': comparison['unambiguous_exact_anchors'],
            'unresolved_reference_words': [{key: row[key] for key in ('surah', 'ayah', 'word')}
                                           for row in words if not row['unambiguous_exact_anchor']],
            'overlapping_model_units': sum(row['overlaps_previous'] for row in observations),
            'last_model_end_seconds': observations[-1]['end_seconds'],
            'clip_duration_seconds': candidate['source']['duration_seconds'],
            'comparison_to_published_ayah_intervals': boundaries,
            'limitation': 'Provider intervals are coarse and not independent word-level acoustic ground truth. '
                          'Pauses, repeated passages and spelling mismatches need a separate acoustic alignment/review.'}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--input-receipt', required=True, type=Path)
    parser.add_argument('--candidate', required=True, type=Path)
    parser.add_argument('--comparison', required=True, type=Path)
    parser.add_argument('--out', required=True, type=Path, help='new JSON file below Scratch/Audit')
    args = parser.parse_args()
    audit = (REPO / 'Scratch/Audit').resolve()
    if not args.out.resolve().is_relative_to(audit) or args.out.exists() or args.out.is_symlink():
        parser.error('Review output must be a new file below Scratch/Audit')
    report = review(args.input_receipt, args.candidate, args.comparison)
    with args.out.open('x') as file:
        file.write(json.dumps(report, indent=2) + '\n')
    print(json.dumps(report, indent=2))


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError) as error:
        detail = str(error) if isinstance(error, ValueError) else type(error).__name__
        sys.exit('Timing review stopped: ' + detail)
