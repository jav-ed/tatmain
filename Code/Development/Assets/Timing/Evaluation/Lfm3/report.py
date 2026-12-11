#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Reanalyse retained local LFM3 text offline against unchanged Arabic and the saved Whisper baseline."""
import argparse
import json
from pathlib import Path
import re
import sys
import unicodedata

from acquire import HERE
from Archive.cache import ROOT, digest, write
from compare import exact_matches
from Evaluation.report import safe_proof
from reference import words


def verified_outputs(run, receipt):
    if receipt.get('complete') is not True or receipt.get('exit_code') != 0:
        raise ValueError('Local inference was incomplete or unsuccessful; inspect raw output without claiming a comparison')
    for name, item in receipt['outputs'].items():
        path = run / 'Response' / name
        if path.is_symlink() or not path.is_file() or path.stat().st_size != item['bytes'] or digest(path) != item['sha256']:
            raise ValueError('Retained model output is absent or corrupt: ' + name)


def reference_runtime(run, plan, receipt):
    if plan['backend'] != 'cpu-reference':
        return None
    required = {'generation_output.safetensors', 'generation_output.json', 'full_sequence_decoded.txt',
                'transcript.txt', 'generation_summary.json'}
    if not required <= receipt['outputs'].keys():
        raise ValueError('Native reference receipt does not cover every required returned-output artifact')
    loaded = json.loads((run / 'Request/loaded_model.json').read_text())
    generation = json.loads((run / 'Response/generation_summary.json').read_text())
    config = json.loads((run / 'Request/loaded_generation_config.json').read_text())
    output = json.loads((run / 'Response/generation_output.json').read_text())
    eos = config['eos_token_id']
    eos_ids = eos if isinstance(eos, list) else [eos]
    if loaded['parameter_dtypes'] != ['torch.float32'] or loaded['parameter_devices'] != ['cpu']:
        raise ValueError('Retained native reference was not entirely CPU float32')
    if not 0 < generation['returned_generated_tokens'] < plan['maximum_generated_tokens']:
        raise ValueError('Native reference generation is empty or reached its cap; retain evidence without retrying')
    if generation['last_returned_token_id'] not in eos_ids:
        raise ValueError('Native reference did not stop on a configured end token; completeness needs explicit review')
    return {'precision': plan['precision'], 'loaded_model': loaded,
            'prompt_tokens': generation['prompt_tokens'],
            'returned_generated_tokens': generation['returned_generated_tokens'],
            'stopped_on_configured_eos': True, 'generation_seconds': generation['generation_seconds'],
            'retained_returned_fields': output['fields']}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--run', type=Path, required=True)
    parser.add_argument('--name', default='comparison', help='new analysis filename stem; existing reports are never replaced')
    parser.add_argument('--proof', type=Path, help='optional numeric-only proof file below the investigation Reference folder')
    options = parser.parse_args()
    if not re.fullmatch('[a-zA-Z0-9_-]{1,80}', options.name):
        parser.error('Analysis name must be a plain 1..80-character filename stem')
    run = options.run.resolve()
    if not run.is_relative_to((ROOT / 'Liquid/Lfm3_Audio').resolve()):
        parser.error('Choose a retained private LFM3 run')
    receipt = json.loads((run / 'Response/receipt.json').read_text())
    verified_outputs(run, receipt)
    plan = json.loads((run / 'Request/request.json').read_text())
    native_reference = reference_runtime(run, plan, receipt)
    source_receipt = json.loads((run / 'Request/input.json').read_text())
    source = source_receipt['reference']['source']
    values, reference = words(source['path'], source_receipt['reference']['surah'])
    if reference != source_receipt['reference']:
        raise ValueError('Reference no longer agrees with the retained immutable input receipt')
    raw = (run / 'Response/stdout.raw').read_bytes()
    observed_text = raw.decode('utf-8', errors='strict')
    tokens = [match[0] for match in re.finditer(r'\S+', observed_text)]
    if not tokens or any(len(token) > 256 for token in tokens):
        raise ValueError('Native stdout lacks a bounded nonempty transcript; preserve it for explicit inspection')
    # Native verbose diagnostics can contain partial tokenizer byte pieces. Keep them verbatim and
    # match ASCII metadata as bytes; only the generated transcript must decode as complete UTF-8.
    stderr = (run / 'Response/stderr.raw').read_bytes()
    counts = re.findall(rb'(?<!prompt )eval time\s*=.*?/\s*(\d+)\s+(?:runs|tokens)', stderr)
    if counts and max(map(int, counts)) >= plan['maximum_generated_tokens']:
        raise ValueError('The output may have reached the generation limit; keep it, do not claim a complete transcript')
    # Only ASR whitespace is split. Source strings, punctuation, diacritics and bytes are unchanged.
    best, evidence = exact_matches(values, tokens)
    rows = [{**identity, **match, 'acoustically_reviewed': False}
            for identity, match in zip(reference['words'], evidence)]
    baseline_root = HERE.parents[5] / 'Project_Manag/Docs/Investigation/Audio_Timing/Reference/Cloudflare_Turbo_20261027'
    baseline_input = json.loads((baseline_root / 'input.json').read_text())
    baseline = json.loads((baseline_root / 'comparison.json').read_text())
    if baseline_input['clip']['sha256'] != plan['clip']['sha256'] or baseline['reference_source'] != source:
        raise ValueError('Saved Whisper baseline does not have the same clip and Arabic identity')
    gpu_evidence = None
    if plan['backend'] == 'nvidia-vulkan':
        samples = [line.split(',') for line in (run / 'Response/gpu.csv').read_text().splitlines()]
        if len(samples) < 2 or any(len(row) != 6 for row in samples):
            raise ValueError('GPU comparison lacks its native NVIDIA monitoring evidence')
        used, free, utilization = ([int(row[column].strip()) for row in samples] for column in (3, 4, 5))
        if plan['gpu_device'].encode('ascii') not in stderr or max(used) - used[0] < 100 or max(utilization) == 0:
            raise ValueError('Requested GPU execution lacks both graph/device and allocation/activity evidence')
        layer_counts = re.findall(rb'offloaded (\d+)/\d+ layers to GPU', stderr)
        if layer_counts and int(layer_counts[-1]) != plan['gpu_layers']:
            raise ValueError('Native offload count disagrees with the explicit requested layer count')
        # This build's normal verbosity omits the layer-count summary. Do not invent a verified count;
        # retain the explicit request, graph/device diagnostic and whole-card sampling as separate evidence.
        gpu_evidence = {'requested_layers': plan['gpu_layers'],
                        'native_layer_count': int(layer_counts[-1]) if layer_counts else None,
                        'peak_card_used_mib': max(used), 'minimum_card_free_mib': min(free),
                        'peak_card_utilization_percent': max(utilization), 'sample_count': len(samples),
                        'limitation': 'one-second whole-card samples, not exclusive per-process accounting or a precise peak'}
    per_ayah = []
    for ayah in sorted({row['ayah'] for row in rows}):
        selected = [row for row in rows if row['ayah'] == ayah]
        per_ayah.append({'ayah': ayah, 'reference_words': len(selected),
                         'unambiguous_exact_anchors': sum(row['unambiguous_exact_anchor'] for row in selected)})
    observed_spans = []
    for i, match in enumerate(re.finditer(r'\S+', observed_text)):
        start = len(observed_text[:match.start()].encode('utf-8'))
        observed_spans.append({'observation_index': i, 'byte_start': start,
                               'byte_end': start + len(match[0].encode('utf-8'))})
    report = {'format': 'lfm3-local-comparison-report/v1', 'app_adoption': False, 'manual_review_required': True,
              'analysis_code_sha256': {'report': digest(Path(__file__).resolve()),
                                       'shared_comparison': digest(HERE.parents[1] / 'compare.py')},
              'raw_output_identity': receipt['outputs'],
              'model': plan['model'], 'revision': plan['revision'], 'backend': plan['backend'],
              'template_mode': plan.get('template_mode'),
              'reference_runtime': native_reference,
              'gpu_evidence': gpu_evidence,
              'source': source, 'clip': plan['clip'], 'elapsed_seconds': receipt['elapsed_seconds'],
              'peak_child_rss_bytes': receipt['peak_child_rss_bytes'],
              'canonical_word_count': len(values), 'observed_word_units': len(tokens),
              'exact_sequence_matches': best, 'unambiguous_exact_anchors': sum(row['unambiguous_exact_anchor'] for row in rows),
              'source_combining_marks': sum(unicodedata.category(char).startswith('M') for word in values for char in word),
              'model_combining_marks': sum(unicodedata.category(char).startswith('M') for word in tokens for char in word),
              'model_punctuation': sum(unicodedata.category(char).startswith('P') for word in tokens for char in word),
              'per_ayah': per_ayah, 'matches': rows, 'observed_stdout_byte_spans': observed_spans,
              'baseline_whisper': {'observed_word_units': baseline['observed_word_units'],
                                   'exact_sequence_matches': baseline['exact_sequence_matches'],
                                   'unambiguous_exact_anchors': baseline['unambiguous_exact_anchors'],
                                   'raw_transcript_available': False},
              'timing_capability': 'text-only ASR output; no model word or ayah timestamps exposed by this run',
              'limitation': 'strict lexical agreement is not WER or acoustic approval; punctuation/diacritics remain significant'}
    # The full native response remains primary evidence. This readable private copy is byte-identical.
    transcript = run / 'Response/transcript.txt'
    if not transcript.exists():
        with transcript.open('xb') as file:
            file.write(raw)
            file.flush()
            import os
            os.fsync(file.fileno())
    if transcript.read_bytes() != raw:
        raise ValueError('Private transcript copy is not byte-identical to retained stdout')
    write(run / f'Analysis/{options.name}.json', report)
    if options.proof:
        proof = options.proof.resolve()
        root = HERE.parents[5] / 'Project_Manag/Docs/Investigation/Audio_Timing/Reference'
        if proof == root or not proof.is_relative_to(root) or proof.exists() or options.proof.is_symlink():
            raise ValueError('Proof must be a new file strictly below the audio-timing investigation Reference folder')
        safe_proof(report)
        proof.parent.mkdir(parents=True, exist_ok=True)
        write(proof, report)
    print(json.dumps({key: report[key] for key in ('backend', 'canonical_word_count', 'observed_word_units',
                                                  'exact_sequence_matches', 'unambiguous_exact_anchors',
                                                  'elapsed_seconds', 'peak_child_rss_bytes', 'timing_capability')}, indent=2))


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError) as error:
        sys.exit('LFM3 offline report stopped: ' + str(error))
