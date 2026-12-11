"""Compare ASR words with unchanged imported words; numeric reports supplement separately retained raw output."""
import unicodedata


def edit_distance(left, right):
    previous = list(range(len(right) + 1))
    for i, value in enumerate(left, 1):
        current = [i]
        for j, other in enumerate(right, 1):
            current.append(min(current[-1] + 1, previous[j] + 1, previous[j - 1] + (value != other)))
        previous = current
    return previous[-1]


def lcs(left, right):
    table = [[0] * (len(right) + 1) for _ in range(len(left) + 1)]
    for i, value in enumerate(left):
        for j, other in enumerate(right):
            table[i + 1][j + 1] = table[i][j] + 1 if value == other else max(table[i][j + 1], table[i + 1][j])
    return table


def exact_matches(values, observed):
    """Share lexical evidence across timestamped and text-only models without inventing word times."""
    if not 0 < len(values) <= 8192 or not 0 < len(observed) <= 1024:
        raise ValueError('Exact comparison requires 1..8192 reference words and 1..1024 observed words')
    forward, reverse = lcs(values, observed), lcs(values[::-1], observed[::-1])
    n, m, best = len(values), len(observed), forward[-1][-1]
    candidates = []
    for i, value in enumerate(values):
        choices = [j for j, other in enumerate(observed) if value == other
                   and forward[i][j] + 1 + reverse[n - i - 1][m - j - 1] == best]
        without_word = max(forward[i][j] + reverse[n - i - 1][m - j] for j in range(m + 1))
        # Repeated words need agreement across all optimal alignments, not one greedy path.
        candidates.append({'possible_observation_indices': choices,
                           'unambiguous_exact_anchor': len(choices) == 1 and without_word < best})
    return best, candidates


def compare(values, receipt, units, observations, include_distances=True):
    if len(units) != len(observations) or not 0 < len(units) <= 1024:
        raise ValueError('Pilot text units and numeric observations must agree and number 1..1024')
    if any(not isinstance(unit.get('word'), str) or not unit['word'] for unit in units):
        raise ValueError('A returned word unit lacks its documented nonempty word field')
    raw = [unit['word'] for unit in units]
    # A provider word unit may carry delimiter whitespace. Extract that ASR token only; the imported
    # source strings/bytes are never stripped or changed. All remaining Unicode characters must agree.
    observed = [value.strip() for value in raw]
    if any(not value or len(value) > 128 for value in observed):
        raise ValueError('ASR token extraction produced an empty unit or more than 128 codepoints')
    if include_distances and sum(map(len, values)) * sum(map(len, observed)) > 2_000_000:
        raise ValueError('Raw-codepoint comparison exceeds the bounded short-pilot work budget')
    n, m = len(values), len(observed)
    best, evidence = exact_matches(values, observed)
    candidates = []
    for i, match in enumerate(evidence):
        candidate = {**receipt['reference']['words'][i], **match, 'acoustically_reviewed': False}
        if match['unambiguous_exact_anchor']:
            candidate['timing'] = observations[match['possible_observation_indices'][0]]
        candidates.append(candidate)
    report = {'format': 'speech-reference-comparison/v1', 'review_required': True,
            'reference_source': receipt['reference']['source'], 'recording': receipt['recording'],
            'canonical_word_count': n, 'observed_word_units': m, 'exact_sequence_matches': best,
            'unambiguous_exact_anchors': sum(item['unambiguous_exact_anchor'] for item in candidates),
            'comparison': 'exact Unicode words; no punctuation/diacritic/letter repair or interpolated boundaries',
            'model_unit_whitespace_extracted': sum(a != b for a, b in zip(raw, observed)),
            'verbatim_unit_exact_sequence_matches': lcs(values, raw)[-1][-1],
            'source_combining_marks': sum(unicodedata.category(char).startswith('M') for value in values for char in value),
            'model_combining_marks': sum(unicodedata.category(char).startswith('M') for value in observed for char in value),
            'model_punctuation_characters': sum(unicodedata.category(char).startswith('P') for value in observed for char in value),
            # Numeric distances supplement the private raw response; they cannot recover discarded
            # recognized words. Distance is evidence, never a repair or a substitute for retention.
            'source_word_codepoints': list(map(len, values)), 'model_token_codepoints': list(map(len, observed)),
            'limitation': 'text agreement and provider ayah intervals do not certify acoustic word boundaries',
            'words': candidates}
    report['distance_diagnostics'] = 'full matrix' if include_distances else 'disabled explicitly for longer windows'
    if include_distances:
        report['codepoint_edit_distances'] = [[edit_distance(value, other) for other in observed] for value in values]
    return report
