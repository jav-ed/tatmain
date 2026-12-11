#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Score merged candidate ayah boundaries against the provider's published times, offline. The published times are a
locating reference with their own errors (surah 23 of this set is known wrong), so a gap is a review pointer, never proof."""
import argparse
import json
from pathlib import Path
import statistics

from prepare import ROOT
from run import parent_request
from Archive.cache import location
from reference import verified


def spread(deltas):
    if not deltas:
        return None
    absolute = sorted(abs(value) for value in deltas)
    return {'ayahs': len(deltas), 'median_abs_s': round(statistics.median(absolute), 2),
            'p90_abs_s': round(absolute[int(0.9 * (len(absolute) - 1))], 2), 'max_abs_s': round(absolute[-1], 2),
            'within_0.5s': sum(value <= 0.5 for value in absolute), 'within_1s': sum(value <= 1 for value in absolute),
            'over_2s': sum(value > 2 for value in absolute), 'median_signed_s': round(statistics.median(deltas), 2)}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--plan', type=Path, required=True)
    args = parser.parse_args()
    plan = json.loads(args.plan.read_text())
    cache = location(parent_request(plan))
    review = json.loads((cache / 'Analysis/ayah_review.json').read_text())
    published = {row['ayah']: row for row in json.loads(verified(plan['published_timing']['path'])[0])}
    deltas = {'start': {}, 'end': {}}
    for row in review['ayahs']:
        reference = published[row['ayah']]
        for name, key, truth in (('start', 'candidate_start_seconds', reference['start_time']),
                                 ('end', 'candidate_end_seconds', reference['end_time'])):
            if key in row:
                deltas[name][row['ayah']] = row[key] - truth / 1000
    unresolved = {name: [row['ayah'] for row in review['ayahs'] if key not in row]
                  for name, key in (('start', 'candidate_start_seconds'), ('end', 'candidate_end_seconds'))}
    print(json.dumps({'cache': cache.name, 'ayahs': review['ayah_count'],
                      'starts': spread(list(deltas['start'].values())), 'ends': spread(list(deltas['end'].values())),
                      'unresolved_starts': unresolved['start'], 'unresolved_ends': unresolved['end'],
                      'start_gaps_over_2s': [a for a, v in deltas['start'].items() if abs(v) > 2],
                      'end_gaps_over_2s': [a for a, v in deltas['end'].items() if abs(v) > 2]}, indent=2))


if __name__ == '__main__':
    main()
