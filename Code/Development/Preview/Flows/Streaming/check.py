#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Run selected silent streaming-state walkthroughs sequentially, retaining each real command's exit result."""
import argparse
import json
from pathlib import Path
import subprocess
import tempfile

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[4]
PREVIEW = REPO / ".agents/skills/app-skills/Code/Preview"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--case', choices=['preparing', 'retry', 'buffering'], action='append', required=True)
    parser.add_argument('--variant', choices=['compact', 'large', 'wide'], default='compact')
    parser.add_argument('--output-dir', type=Path, required=True)
    parser.add_argument('--log-dir', type=Path, required=True)
    parser.add_argument('--wait-ready', type=float, default=0, help='bounded wait for the shared lock and room in the memory budget; 0–600')
    args = parser.parse_args()
    args.log_dir.mkdir(parents=True, exist_ok=True)
    prefix = ['size: 900x667' if args.variant == 'wide' else 'size: 375x667']
    if args.variant == 'large':
        prefix += ['fontScale: 2', 'direction: rtl', 'theme: Dark']
    results = []
    for case in args.case:
        lines = (HERE / f'{case}.txt').read_text().splitlines()
        lines = prefix + [line for line in lines if line.partition(':')[0].strip() != 'size']
        output = (args.output_dir / args.variant / case).resolve()
        log = args.log_dir / f'{args.variant}-{case}.log'
        with tempfile.NamedTemporaryFile('w', suffix='.txt') as script, log.open('w') as report:
            script.write('\n'.join(lines) + '\n')
            script.flush()
            result = subprocess.run(['uv', 'run', str(PREVIEW / 'offscreen.py'), '--script', script.name,
                                     '--output-dir', str(output), '--wait-ready', str(args.wait_ready)], cwd=REPO, stdout=report, stderr=subprocess.STDOUT)
        row = {'case': case, 'variant': args.variant, 'exit': result.returncode, 'log': str(log.resolve()), 'output': str(output)}
        results.append(row)
        print(json.dumps(row), flush=True)
        if result.returncode:
            raise SystemExit(result.returncode)
    (args.log_dir / f'{args.variant}-results.json').write_text(json.dumps(results, indent=2) + '\n')


if __name__ == '__main__':
    main()
