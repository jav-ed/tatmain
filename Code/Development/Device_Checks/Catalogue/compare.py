#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Compare retained native/JVM catalogue observations only when catalogue identity and native installed inventory agree."""
import argparse
import json
from pathlib import Path
import statistics


def read(folder, name):
    return json.loads((folder / name).read_text())


def native(folder):
    inputs, summary = read(folder, 'inputs.json'), read(folder, 'summary.json')
    if summary['samples'] < 2 or inputs['samples'] != summary['samples'] or inputs['sha256'] != summary['sha256']:
        raise ValueError(f'Need at least two complete samples of one installed artifact: {folder}')
    samples = [read(folder, f'{index}-sample.json') for index in range(summary['samples'])]
    inventory = samples[0]['inventory']
    if any(sample['inventory'] != inventory for sample in samples):
        raise ValueError(f'Native inventory changed between process samples: {folder}')
    if any([{key: row[key] for key in ('phase', 'packs', 'files')} for row in sample['phases']] != summary['counts'] for sample in samples):
        raise ValueError(f'Native catalogue counts differ across phase samples: {folder}')
    for phase, micros in summary['median_micros'].items():
        measured = statistics.median(next(row['micros'] for row in sample['phases'] if row['phase'] == phase) for sample in samples)
        if measured != micros:
            raise ValueError(f'Native summary differs from raw phase records: {folder}, {phase}')
    return inputs, summary, inventory


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('before', 'after', 'jvm-before', 'jvm-after', 'out'):
        parser.add_argument(f'--{name}', type=Path, required=True)
    args = parser.parse_args()
    before_inputs, before, inventory = native(args.before)
    after_inputs, after, next_inventory = native(args.after)
    for key in ('catalogues', 'avd', 'device'):
        if before_inputs[key] != after_inputs[key]:
            raise ValueError(f'Native {key} changed; no comparable optimization result')
    if before['samples'] != after['samples'] or before['counts'] != after['counts'] or inventory != next_inventory:
        raise ValueError('Native pack/file counts or receipt/staging inventory differ')
    jvm_before, jvm_after = read(args.jvm_before, 'summary.json'), read(args.jvm_after, 'summary.json')
    for key in ('identity', 'packs', 'files', 'samples'):
        if jvm_before[key] != jvm_after[key]:
            raise ValueError(f'JVM catalogue {key} differs')
    phases = {phase: {'before_ms': micros / 1000, 'after_ms': after['median_micros'][phase] / 1000,
                      'reduction_percent': (1 - after['median_micros'][phase] / micros) * 100}
              for phase, micros in before['median_micros'].items()}
    result = {'scope': 'Debug cold-process emulator phase medians; no physical-phone, cold-OS or interaction-time claim',
              'native': {'before_apk_sha256': before['sha256'], 'after_apk_sha256': after['sha256'],
                         'catalogues': before_inputs['catalogues'], 'avd': before_inputs['avd'], 'samples_per_artifact': before['samples'],
                         'counts': before['counts'], 'phases': phases, 'unchanged_inventory': inventory},
              'jvm': {'before': jvm_before, 'after': jvm_after}}
    # Keep raw device receipts in Scratch; the owner document can retain the small comparison for later review.
    with args.out.open('x') as output:
        output.write(json.dumps(result, indent=2) + '\n')
    print(json.dumps(phases, indent=2))


if __name__ == '__main__':
    main()
