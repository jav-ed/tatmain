#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Write text-free, checksum-bound evidence of the completed chunk job and agent inspection; never approve listening."""
import argparse
from datetime import datetime, timezone
import json
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from source import DEFAULT_CACHE, load
from Archive.cache import digest


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--cache', type=Path, default=DEFAULT_CACHE, help='retained Whisper request cache of the surah under review')
    parser.add_argument('--out', type=Path, required=True)
    args = parser.parse_args(); sources = load(args.cache)
    cache = sources.cache
    index = json.loads((cache/'Response/index.json').read_text())
    inspection = json.loads((cache/'Reviews/Agent_Text/review.json').read_text())
    candidates = json.loads((cache/'Analysis/ayah_review.json').read_text())
    unresolved = [row['ayah'] for row in inspection['ayahs'] if row['start_ms'] is None or row['end_ms'] is None]
    report = {
        'format': 'chunk-inspection-proof/v1', 'date': datetime.now(timezone.utc).date().isoformat(),
        'cache_id': cache.name, 'reciter': sources.metadata['reciter'], 'surah': sources.metadata['surah'],
        'recording_sha256': sources.metadata['recording_sha256'],
        'reference_sha256': sources.metadata['reference_sha256'],
        'raw_response_index_sha256': digest(cache/'Response/index.json'),
        'agent_text_review_sha256': digest(cache/'Reviews/Agent_Text/review.json'),
        'raw_responses': len(index['children']), 'raw_bytes': sum(row['bytes'] for row in index['children']),
        'merged_word_observations': len(sources.recognition['word_units']),
        'phrase_evidence_ayahs': candidates['ayahs_with_phrase_evidence'],
        'strict_phrase_both_bounds': candidates['ayahs_with_both_candidate_bounds'],
        'agent_inspected_ayahs': inspection['inspected_ayahs'],
        'strict_exact_source_matches': inspection['strict_exact_source_matches'],
        'diagnostic_exact_source_matches': inspection['diagnostic_exact_source_matches'],
        'source_words': inspection['source_words'],
        'agent_drafts_with_both_bounds': inspection['drafts_with_both_bounds'],
        'unresolved_start_ayahs': unresolved,
        'manual_listening_approvals': inspection['manual_listening_approvals'],
        'join_review_seconds': index['joins_seconds'], 'app_adoption': False,
    }
    target = args.out.resolve()
    if target.exists() and json.loads(target.read_text()) != report:
        raise ValueError('Existing proof differs; preserve it and choose a separate revision')
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(report, indent=2)+'\n')
    print(json.dumps(report, indent=2))


if __name__ == '__main__': main()
