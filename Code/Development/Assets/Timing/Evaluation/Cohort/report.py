#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Verify the retained cohort, reuse offline acoustic diagnostics and export numerical findings; never request inference."""
import argparse
import json
import os
from pathlib import Path
import shutil
import subprocess

from prepare import HERE, TIMING, REPO, ROOT, RECITERS
from run import inspect_cache
from Archive.cache import digest, write


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--plan', type=Path, required=True)
    parser.add_argument('--proof', type=Path, help='new numerical report below the audio-timing investigation Reference folder')
    options = parser.parse_args()
    target = options.plan.resolve().parent
    if not target.is_relative_to(ROOT):
        raise ValueError('Choose the retained private cohort plan')
    plan = json.loads(options.plan.read_text())
    os.umask(0o077)
    rows = []
    for item in plan['entries']:
        result_path = target / 'Results' / (item['id'] + '.json')
        if not result_path.is_file():
            raise ValueError('Cohort is incomplete; no inferred result for ' + item['id'])
        result = json.loads(result_path.read_text())
        cache = REPO / result['raw_cache']
        request = json.loads((cache / 'Request/request.json').read_text())
        inspect_cache(request)
        for name in ('timing_audit.json', 'comparison.json', 'response_info.json'):
            if not (cache / 'Analysis' / name).is_file():
                raise ValueError('Sample lacks derived numeric evidence; replay its retained raw response offline')
        acoustic = cache / 'Analysis/Acoustic'
        if not acoustic.exists():
            out = REPO / 'Scratch/Audit' / ('Cohort_Acoustic_' + target.name) / item['id']
            args = ['uv', 'run', str(TIMING / 'Evaluation/acoustic.py'), '--audio', str(target / item['input']),
                    '--input-receipt', str(target / item['provenance']),
                    '--timing-audit', str(cache / 'Analysis/timing_audit.json'),
                    '--comparison', str(cache / 'Analysis/comparison.json'), '--out', str(out)]
            process = subprocess.run(args, capture_output=True, timeout=120)
            (cache / 'Analysis/acoustic.stdout').write_bytes(process.stdout)
            (cache / 'Analysis/acoustic.stderr').write_bytes(process.stderr)
            if process.returncode:
                raise ValueError('Offline acoustic analysis stopped; logs retained, no new inference: ' + item['id'])
            shutil.copytree(out, acoustic)
        a = json.loads((acoustic / 'acoustic.json').read_text())
        c = json.loads((cache / 'Analysis/comparison.json').read_text())
        words = c['words']
        supported = c['unambiguous_exact_anchors'] >= 3 and c['unambiguous_exact_anchors'] >= len(words) / 2
        bounds = {'start_state': 'unresolved', 'end_state': 'unresolved'}
        for edge, word in (('start', words[0]), ('end', words[-1])):
            if result['timing_validation_passed'] and word['unambiguous_exact_anchor']:
                bounds[edge + '_state'] = 'direct unreviewed anchor'
                bounds['candidate_' + edge + '_seconds'] = word['timing'][edge + '_seconds']
        rows.append({**result, **bounds, 'identity_supported_for_review': supported,
                     'unresolved_source_words': len(words) - c['unambiguous_exact_anchors'],
                     'flagged_acoustic_observations': a['flagged_observations'],
                     'above_minus45dbfs_seconds_outside_model_span': a['above_minus45dbfs_seconds_outside_model_span'],
                     'independent_acoustic_ground_truth': False, 'manual_approvals': 0,
                     'listening_review_required': True})
        print('Analysed retained sample ' + item['id'], flush=True)
    totals = {'samples': len(rows), 'audio_seconds': plan['total_audio_seconds'],
              'estimated_model_cost_usd_before_free_allowance': plan['total_audio_seconds'] / 60 * .000513,
              'timing_validation_passed': sum(row['timing_validation_passed'] for row in rows),
              'source_words': sum(row['canonical_word_count'] for row in rows),
              'recognized_word_units_retained': sum(row['recognized_word_strings_retained'] for row in rows),
              'exact_sequence_matches': sum(row['exact_sequence_matches'] for row in rows),
              'unambiguous_exact_anchors': sum(row['unambiguous_exact_anchors'] for row in rows),
              'ayah_identities_supported_for_review': sum(row['identity_supported_for_review'] for row in rows),
              'both_direct_boundaries_available': sum('candidate_start_seconds' in row and 'candidate_end_seconds' in row for row in rows),
              'raw_response_bytes_verified': sum(row['raw_bytes'] for row in rows), 'manual_approvals': 0}
    reciters = []
    for reciter in RECITERS:
        selected = [row for row in rows if row['reciter'] == reciter]
        reciters.append({'reciter': reciter, 'samples': len(selected),
                         'source_words': sum(row['canonical_word_count'] for row in selected),
                         'unambiguous_exact_anchors': sum(row['unambiguous_exact_anchors'] for row in selected),
                         'identities_supported_for_review': sum(row['identity_supported_for_review'] for row in selected),
                         'direct_boundary_pairs': sum('candidate_start_seconds' in row and 'candidate_end_seconds' in row for row in selected)})
    report = {'format': 'whisper-cohort-evaluation/v1', 'app_adoption': False, 'manual_review_required': True,
              'plan_sha256': digest(options.plan), 'analysis_script_sha256': digest(Path(__file__)),
              'acoustic_script_sha256': digest(TIMING / 'Evaluation/acoustic.py'),
              'totals': totals, 'reciters': reciters, 'samples': rows,
              'limitation': 'Strict lexical anchors and low-energy diagnostics are not WER or phonetic approval; no endpoints interpolated.'}
    analysis = target / 'Analysis'
    analysis.mkdir(mode=0o700, exist_ok=True)
    write(analysis / 'cohort_report.json', report)
    priority = sorted(rows, key=lambda row: (('candidate_start_seconds' not in row) + ('candidate_end_seconds' not in row),
                                             row['unresolved_source_words'], row['flagged_acoustic_observations']), reverse=True)
    write(analysis / 'manual_review_queue.json', {'review_required': True, 'app_adoption': False, 'samples': priority})
    if options.proof:
        proof = options.proof.resolve()
        owner = REPO / 'Project_Manag/Docs/Investigation/Audio_Timing/Reference'
        if not proof.is_relative_to(owner) or proof == owner or proof.exists():
            raise ValueError('Use a new numeric proof below the owning investigation Reference folder')
        # Use the existing public-proof contract: no source/model text or credentials may be exported.
        import importlib.util
        spec = importlib.util.spec_from_file_location('timing_numeric_proof', TIMING / 'Evaluation/report.py')
        module = importlib.util.module_from_spec(spec); spec.loader.exec_module(module)
        module.safe_proof(report)
        proof.parent.mkdir(parents=True, exist_ok=True)
        write(proof, report)
    print(json.dumps({'totals': totals, 'reciters': reciters}, indent=2))


if __name__ == '__main__':
    main()
