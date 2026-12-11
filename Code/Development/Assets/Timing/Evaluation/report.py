#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Combine lexical, numeric and acoustic review; optionally retain text-free proof with clear ownership."""
import argparse
import json
from pathlib import Path
import re
import shutil
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from reference import REPO, prepared, verified, words as source_words


def read(path):
    return json.loads(path.read_text())


def safe_proof(value):
    if isinstance(value, dict):
        for key, child in value.items():
            if key.lower() in ('text', 'transcript', 'vtt', 'audio', 'authorization', 'api_key', 'password'):
                raise ValueError('Refusing possible text/credential field in durable proof: ' + key)
            if key == 'word' and isinstance(child, str):
                raise ValueError('Recognized word strings cannot enter durable proof')
            safe_proof(child)
    elif isinstance(value, list):
        for child in value: safe_proof(child)
    elif isinstance(value, str):
        if re.search('[\u0600-\u06ff\u0750-\u077f\u08a0-\u08ff]', value) or 'cfut_' in value or 'Bearer ' in value:
            raise ValueError('Refusing source/model text or credential material in durable proof')


def save(path, value):
    with path.open('x') as file:
        file.write(json.dumps(value, indent=2, allow_nan=False) + '\n')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--input', type=Path, required=True)
    parser.add_argument('--run', type=Path, required=True)
    parser.add_argument('--acoustic', type=Path, required=True)
    parser.add_argument('--out', type=Path, required=True)
    parser.add_argument('--archive', type=Path, help='new folder below the audio-timing investigation Reference')
    args = parser.parse_args()
    out = args.out.resolve()
    audit_root = (REPO / 'Scratch/Audit').resolve()
    if out == audit_root or not out.is_relative_to(audit_root) or out.exists() or args.out.is_symlink():
        parser.error('Use a new review directory strictly below Scratch/Audit')
    candidate, comparison = read(args.run / 'candidate.json'), read(args.run / 'comparison.json')
    acoustic = read(args.acoustic / 'acoustic.json')
    values, receipt = prepared(args.input / 'provenance.json', candidate['source'])
    if acoustic['source'] != candidate['source'] or acoustic['recording'] != receipt['recording']:
        raise ValueError('Acoustic, API and prepared recording identities disagree')
    if comparison['reference_source'] != receipt['reference']['source'] or len(values) != len(comparison['words']):
        raise ValueError('Source comparison does not match the verified reference')
    complete = receipt['reference'].get('complete_ayahs')
    if not isinstance(complete, list):
        raise ValueError('This window report needs explicit complete/edge ayah scope')
    timing_raw, _ = verified(receipt['published_ayah_timing']['path'])
    provider = {row['ayah']: row for row in json.loads(timing_raw)}
    opening, _ = source_words(receipt['reference']['source']['path'], 1, (1, 1))
    opening_count = len(opening) if values[:len(opening)] == opening else 0
    acoustic_rows = {row['observation_index']: row for row in acoustic['observations']}
    offset, queue, by_ayah = receipt['original_offset_seconds'], [], []
    for ayah in sorted({word['ayah'] for word in comparison['words']}):
        rows = [word for word in comparison['words'] if word['ayah'] == ayah]
        by_ayah.append({'ayah': ayah, 'complete_in_window_by_provider': ayah in complete, 'source_words': len(rows),
                        'exact_anchors': sum(word['unambiguous_exact_anchor'] for word in rows),
                        'ambiguous': sum(bool(word['possible_observation_indices']) and not word['unambiguous_exact_anchor'] for word in rows),
                        'unmatched': sum(not word['possible_observation_indices'] for word in rows)})
        for word in rows:
            item = {key: word[key] for key in ('reference_index', 'surah', 'ayah', 'word', 'byte_start', 'byte_end')}
            flags = []
            if ayah not in complete: flags.append('edge_ayah_partial_not_scored_as_omission')
            if not word['unambiguous_exact_anchor']:
                flags.append('ambiguous_source_anchor' if word['possible_observation_indices'] else 'no_exact_source_anchor')
            else:
                index = word['possible_observation_indices'][0]
                observation = acoustic_rows[index]
                flags.extend(observation['review_flags'])
                start, end = word['timing']['start_seconds'] + offset, word['timing']['end_seconds'] + offset
                item.update(observation_index=index, candidate_original_start_seconds=start, candidate_original_end_seconds=end)
                # Gross cross-ayah disagreement is a review flag, not a silent shift to provider times.
                is_opening = ayah == 1 and word['word'] <= opening_count
                if not is_opening and (start < provider[ayah]['start_time'] / 1000 - 3 or
                                       end > provider[ayah]['end_time'] / 1000 + 3):
                    flags.append('more_than_3s_outside_coarse_published_ayah')
            item.update(review_state='unreviewed', review_flags=flags, numeric_corrections=[])
            queue.append(item)
    scored = [row for row in by_ayah if row['complete_in_window_by_provider']]
    summary = {'format': 'speech-window-review/v1', 'review_required': True, 'app_adoption': False,
               'recording': receipt['recording'], 'source': candidate['source'], 'reference_source': receipt['reference']['source'],
               'original_offset_seconds': offset, 'by_ayah': by_ayah,
               'complete_ayah_source_words': sum(row['source_words'] for row in scored),
               'complete_ayah_exact_anchors': sum(row['exact_anchors'] for row in scored),
               'complete_ayah_ambiguous': sum(row['ambiguous'] for row in scored),
               'complete_ayah_unmatched': sum(row['unmatched'] for row in scored),
               'all_model_word_units': comparison['observed_word_units'],
               'all_model_bounds_valid': acoustic['model_bounds_valid'],
               'acoustically_flagged_model_units': acoustic['flagged_observations'],
               'complete_source_words_with_review_flags': sum(bool(row['review_flags']) for row in queue if row['ayah'] in complete),
               'above_minus45dbfs_seconds_outside_model_span': acoustic['above_minus45dbfs_seconds_outside_model_span'],
               'estimated_model_cost_usd': candidate['estimated_model_cost_usd'],
               'request_elapsed_seconds': candidate['request_elapsed_seconds'],
               'preferred_pause_candidates': [row for row in acoustic['pause_candidates_60_to_180_seconds']
                                               if row['distance_to_published_ayah_end_seconds'] <= 2],
               'manual_listening_approvals': 0, 'numeric_corrections_applied': 0,
               'limitation': 'Exact written anchors and energy flags do not establish phonetic word-boundary accuracy.'}
    bundle = {'format': 'speech-word-review-queue/v1', 'recording': receipt['recording'],
              'reference_source': receipt['reference']['source'], 'words': queue}
    out.mkdir(parents=True)
    save(out / 'summary.json', summary)
    save(out / 'queue.json', bundle)
    if args.archive:
        target = args.archive.resolve()
        owner = (REPO / 'Project_Manag/Docs/Investigation/Audio_Timing/Reference').resolve()
        if target == owner or not target.is_relative_to(owner) or target.exists() or args.archive.is_symlink():
            raise ValueError('Durable proof needs a new folder below the audio-timing Reference owner')
        documents = {'Input/provenance.json': receipt, 'Review/summary.json': summary,
                     'Review/queue.json': bundle, 'Review/acoustic.json': acoustic}
        for name in ('request', 'candidate', 'comparison', 'timing_audit', 'response_info'):
            documents['Model/' + name + '.json'] = read(args.run / (name + '.json'))
        for value in documents.values(): safe_proof(value)
        target.mkdir(parents=True)
        for relative, value in documents.items():
            path = target / relative
            path.parent.mkdir(parents=True, exist_ok=True)
            save(path, value)
        shutil.copyfile(args.acoustic / 'overview.png', target / 'Review/overview.png')
    print(json.dumps(summary, indent=2))


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError) as error:
        detail = str(error) if isinstance(error, ValueError) else type(error).__name__
        sys.exit('Window report stopped: ' + detail)
