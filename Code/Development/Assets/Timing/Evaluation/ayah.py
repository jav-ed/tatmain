#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Evaluate ayah identity and transition anchors independently of optional exact word highlighting."""
import argparse
import json
from pathlib import Path
import statistics
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from reference import REPO, prepared, verified, words
from report import safe_proof, save


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--input-receipt', required=True, type=Path)
    parser.add_argument('--run', required=True, type=Path)
    parser.add_argument('--out', required=True, type=Path)
    parser.add_argument('--archive', type=Path)
    args = parser.parse_args()
    out, audit = args.out.resolve(), (REPO / 'Scratch/Audit').resolve()
    if out == audit or not out.is_relative_to(audit) or out.exists() or args.out.is_symlink():
        parser.error('Use a new output directory strictly below Scratch/Audit')
    candidate = json.loads((args.run / 'candidate.json').read_text())
    comparison = json.loads((args.run / 'comparison.json').read_text())
    values, receipt = prepared(args.input_receipt, candidate['source'])
    if comparison['reference_source'] != receipt['reference']['source'] or comparison['recording'] != receipt['recording']:
        raise ValueError('Ayah evaluation sources do not match the prepared recording/reference')
    if len(comparison['words']) != len(receipt['reference']['words']):
        raise ValueError('Comparison word references differ from the original source span count')
    for row, expected in zip(comparison['words'], receipt['reference']['words']):
        if any(row.get(key) != value for key, value in expected.items()):
            raise ValueError('Comparison contains a changed original byte-span identity')
    timing_raw, _ = verified(receipt['published_ayah_timing']['path'])
    provider = {row['ayah']: row for row in json.loads(timing_raw)}
    opening, _ = words(receipt['reference']['source']['path'], 1, (1, 1))
    prefix = len(opening) if values[:len(opening)] == opening else 0
    complete = receipt['reference']['complete_ayahs']
    offset, results = receipt['original_offset_seconds'], []
    for ayah in sorted({row['ayah'] for row in comparison['words']}):
        rows = [row for row in comparison['words'] if row['ayah'] == ayah]
        anchors = [row for row in rows if row['unambiguous_exact_anchor']]
        # This is evidence for review, not an automatic publication threshold. It does not require
        # every word to match, and it never supplies a missing beginning from a later matched word.
        supported = len(anchors) >= 3 and len(anchors) >= len(rows) / 2
        first = next(row for row in rows if row['word'] == (prefix + 1 if ayah == 1 else 1))
        last = rows[-1]
        item = {'surah': receipt['reference']['surah'], 'ayah': ayah, 'complete_in_window': ayah in complete,
                'source_words': len(rows), 'exact_anchor_count': len(anchors), 'identity_supported_for_review': supported,
                'published_start_seconds': provider[ayah]['start_time'] / 1000,
                'published_end_seconds': provider[ayah]['end_time'] / 1000,
                'review_required': True, 'app_adoption': False}
        if anchors:
            item['first_available_anchor_word'] = anchors[0]['word']
            item['first_available_anchor_seconds'] = anchors[0]['timing']['start_seconds'] + offset
        if first['unambiguous_exact_anchor']:
            item['candidate_start_seconds'] = first['timing']['start_seconds'] + offset
            item['start_delta_seconds'] = round(item['candidate_start_seconds'] - item['published_start_seconds'], 6)
        else:
            item['start_state'] = 'unresolved: the start word is not anchored; a later word cannot replace it'
        if last['unambiguous_exact_anchor'] and ayah in complete:
            item['candidate_end_seconds'] = last['timing']['end_seconds'] + offset
            item['end_delta_seconds'] = round(item['candidate_end_seconds'] - item['published_end_seconds'], 6)
        else:
            item['end_state'] = 'unresolved or partial edge ayah; no interpolated endpoint'
        results.append(item)
    deltas = [abs(row['start_delta_seconds']) for row in results if 'start_delta_seconds' in row]
    report = {'format': 'speech-ayah-review/v1', 'target': 'ayah-level follow-along; word highlighting is optional',
              'recording': receipt['recording'], 'source': candidate['source'],
              'reference_source': receipt['reference']['source'], 'review_required': True, 'app_adoption': False,
              'complete_ayahs': len(complete),
              'complete_ayah_identities_supported': sum(row['identity_supported_for_review'] for row in results if row['complete_in_window']),
              'start_anchors_available': len(deltas), 'maximum_absolute_start_delta_seconds': max(deltas) if deltas else None,
              'median_absolute_start_delta_seconds': statistics.median(deltas) if deltas else None,
              'unresolved_starts': [row['ayah'] for row in results if 'candidate_start_seconds' not in row],
              'ayahs': results, 'manual_listening_approvals': 0,
              'limitation': 'Published ayah intervals have their own boundary convention; agreement is not independent listening proof.'}
    out.mkdir(parents=True)
    safe_proof(report)
    save(out / 'ayah_review.json', report)
    if args.archive:
        target = args.archive.resolve()
        owner = (REPO / 'Project_Manag/Docs/Investigation/Audio_Timing/Reference').resolve()
        if target == owner or not target.is_relative_to(owner) or target.exists():
            raise ValueError('Use a new ayah-proof folder below the investigation Reference')
        target.mkdir(parents=True)
        save(target / 'ayah_review.json', report)
    print(json.dumps(report, indent=2))


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError) as error:
        detail = str(error) if isinstance(error, ValueError) else type(error).__name__
        sys.exit('Ayah review stopped: ' + detail)
