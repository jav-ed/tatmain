"""Bounded-memory ayah evidence from unique exact phrases; neither Arabic nor missing boundaries are repaired."""
from bisect import bisect_left
from collections import defaultdict
import math


def unique_phrases(values, ayahs=None):
    locations = defaultdict(list)
    for index in range(len(values) - 2):
        if ayahs is not None and len(set(ayahs[index:index + 3])) != 1:
            continue
        locations[tuple(values[index:index + 3])].append(index)
    return {phrase: positions[0] for phrase, positions in locations.items() if len(positions) == 1}


def ordered_chain(candidates):
    tails, tail_indices, previous = [], [], []
    for index, row in enumerate(candidates):
        position = bisect_left(tails, row['observation_index'])
        previous.append(tail_indices[position - 1] if position else -1)
        if position == len(tails):
            tails.append(row['observation_index']); tail_indices.append(index)
        else:
            tails[position], tail_indices[position] = row['observation_index'], index
    selected, index = [], tail_indices[-1] if tail_indices else -1
    while index != -1:
        selected.append(candidates[index]); index = previous[index]
    return selected[::-1]


def boundary(unit, key, seconds):
    value = unit.get(key)
    if type(value) not in (int, float) or not math.isfinite(value) or not 0 <= value <= seconds:
        return None
    return value


def align(values, reference, units, seconds, opening_count):
    if not 0 < len(units) <= 16384 or any(not isinstance(row, dict) or not isinstance(row.get('word'), str) for row in units):
        raise ValueError('Full pilot needs 1..16384 documented model word units')
    # Whitespace belongs to the ASR unit delimiter only. Imported source values remain byte-identical.
    observed = [row['word'].strip() for row in units]
    if any(not value or len(value) > 128 for value in observed):
        raise ValueError('Full-pilot model token is empty or exceeds 128 codepoints')
    spans = reference['words']
    source_phrases = unique_phrases(values, [row['ayah'] for row in spans])
    model_phrases = unique_phrases(observed)
    candidates = sorted([{'source_index': index, 'observation_index': model_phrases[phrase],
                           'ayah': spans[index]['ayah'], 'first_word': spans[index]['word'],
                           'last_word': spans[index + 2]['word'], 'byte_start': spans[index]['byte_start'],
                           'byte_end': spans[index + 2]['byte_end']}
                          for phrase, index in source_phrases.items() if phrase in model_phrases],
                         key=lambda row: row['source_index'])
    # Order is selected explicitly, never hidden as an automatic publication decision. Repeated or
    # conflicting phrases remain outside the chain and every resulting ayah still requires review.
    chain = ordered_chain(candidates)
    review = []
    for ayah in sorted({row['ayah'] for row in spans}):
        words = [row for row in spans if row['ayah'] == ayah]
        anchors = [row for row in chain if row['ayah'] == ayah]
        first_word = opening_count + 1 if ayah == 1 and opening_count else 1
        last_word = words[-1]['word']
        start_anchors = [row for row in anchors if row['first_word'] <= first_word <= row['last_word']]
        end_anchors = [row for row in anchors if row['first_word'] <= last_word <= row['last_word']]
        item = {'surah': reference['surah'], 'ayah': ayah, 'byte_start': words[0]['byte_start'],
                'byte_end': words[-1]['byte_end'], 'exact_phrase_anchors': len(anchors),
                'identity_evidence': 'ordered unique exact phrase' if anchors else 'unresolved',
                'review_state': 'unreviewed', 'reviewer': None, 'reviewed_utc': None,
                'approved': False, 'corrections': []}
        if start_anchors:
            anchor = start_anchors[0]
            index = anchor['observation_index'] + first_word - anchor['first_word']
            value = boundary(units[index], 'start', seconds)
            if value is not None:
                item.update(candidate_start_seconds=value, start_observation_index=index)
        if end_anchors:
            anchor = end_anchors[-1]
            index = anchor['observation_index'] + last_word - anchor['first_word']
            value = boundary(units[index], 'end', seconds)
            if value is not None:
                item.update(candidate_end_seconds=value, end_observation_index=index)
        if 'candidate_start_seconds' not in item: item['start_state'] = 'unresolved; no borrowed/interpolated start'
        if 'candidate_end_seconds' not in item: item['end_state'] = 'unresolved; no borrowed/interpolated end'
        if 'candidate_start_seconds' in item and 'candidate_end_seconds' in item:
            if item['candidate_start_seconds'] >= item['candidate_end_seconds']:
                item['boundary_state'] = 'rejected: non-positive ayah interval'
            else:
                item['boundary_state'] = 'candidate; manual review required'
        review.append(item)
    return {'format': 'speech-full-ayah-review/v1', 'review_required': True, 'app_adoption': False,
            'method': 'unique exact three-word phrases within each ayah, then monotonic source/model chaining',
            'source_word_count': len(values), 'model_word_units': len(units), 'exact_phrase_candidates': len(candidates),
            'ordered_phrase_anchors': len(chain), 'out_of_order_phrase_candidates': len(candidates) - len(chain),
            'ayah_count': len(review), 'ayahs_with_phrase_evidence': sum(bool(row['exact_phrase_anchors']) for row in review),
            'ayahs_with_both_candidate_bounds': sum(row.get('boundary_state') == 'candidate; manual review required' for row in review),
            'manual_review_approvals': 0, 'ayahs': review, 'phrase_anchors': chain}
