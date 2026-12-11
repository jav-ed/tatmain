#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Diagnose combining marks in untrusted ASR observations; never normalize source text, rewrite raw output or approve timings."""
import argparse
import json
from pathlib import Path
import unicodedata

from prepare import ROOT, REPO
from run import inspect_cache
from reference import prepared
from compare import exact_matches
from result import word_units
from Archive.cache import digest, load, write


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--plan', required=True, type=Path)
    options = parser.parse_args()
    target = options.plan.resolve().parent
    if not target.is_relative_to(ROOT):
        raise ValueError('Choose a retained cohort plan')
    plan = json.loads(options.plan.read_text())
    rows = []
    for item in plan['entries']:
        saved = json.loads((target / 'Results' / (item['id'] + '.json')).read_text())
        cache = REPO / saved['raw_cache']
        request = json.loads((cache / 'Request/request.json').read_text())
        evidence = inspect_cache(request)
        values, _ = prepared(target / item['provenance'], item['clip'])
        # The imported source is compared as-is. This diagnostic is explicitly limited to a source
        # without combining marks; it must not silently change its method for another source edition.
        if any(unicodedata.category(char).startswith('M') for value in values for char in value):
            raise ValueError('This separate diagnostic requires the unchanged simple-clean source without combining marks')
        units = word_units(load(request))
        observed = [unit['word'].strip() for unit in units]
        marks = sum(unicodedata.category(char).startswith('M') for word in observed for char in word)
        # Only a temporary view of machine evidence omits its combining marks. Preserve every other
        # character, all raw bytes, source identities and the primary strict score. No result is promoted.
        diagnostic = [''.join(char for char in word if not unicodedata.category(char).startswith('M')) for word in observed]
        exact, matches = exact_matches(values, diagnostic)
        if digest(cache / 'Response/response.raw') != evidence['raw_sha256']:
            raise ValueError('Raw service output changed during the offline diagnostic')
        rows.append({'id': item['id'], 'reciter': item['reciter'], 'surah': item['surah'], 'ayah': item['ayah'],
                     'source_words': len(values), 'model_combining_marks': marks,
                     'strict_exact_anchors': saved['unambiguous_exact_anchors'],
                     'diagnostic_exact_sequence_matches': exact,
                     'diagnostic_unambiguous_anchors': sum(row['unambiguous_exact_anchor'] for row in matches),
                     'source_and_raw_response_unchanged': True, 'timing_approvals': 0})
    result = {'format': 'asr-combining-mark-diagnostic/v1', 'app_adoption': False,
              'source_transformed': False, 'raw_response_transformed': False,
              'method': 'temporary ASR observation view omits only Unicode combining marks; source remains exact',
              'strict_exact_anchors': sum(row['strict_exact_anchors'] for row in rows),
              'diagnostic_unambiguous_anchors': sum(row['diagnostic_unambiguous_anchors'] for row in rows),
              'source_words': sum(row['source_words'] for row in rows), 'samples': rows,
              'analysis_script_sha256': digest(Path(__file__)),
              'limitation': 'A separate diagnostic, not revised primary scores, acoustic approval or new timestamp candidates.'}
    write(target / 'Analysis/combining_mark_diagnostic.json', result)
    print(json.dumps({key: result[key] for key in ('strict_exact_anchors', 'diagnostic_unambiguous_anchors', 'source_words')}, indent=2))
    print(json.dumps([row for row in rows if row['model_combining_marks']], indent=2))


if __name__ == '__main__':
    main()
