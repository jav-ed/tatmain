#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Summarize explicit native media observations without turning missing sessions into a passing check.

Reports observed states, native position bounds and absence. Compare the adjacent source/cache/error traces
separately; a PLAYING state alone does not establish sound quality, integrity or a particular provider route.
"""
import argparse
import json
from pathlib import Path
import sys

# The generic phone tools stay in the app-skills skill; this check is the app's own.
SKILL_CODE = Path(__file__).resolve().parents[4] / ".agents/skills/app-skills/Code"
sys.path.extend([str(SKILL_CODE), str(SKILL_CODE / "Device")])
from audio_session import summarize
from machine import app


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('recording', type=Path, nargs='+')
    parser.add_argument('--out', type=Path)
    args = parser.parse_args()
    result = []
    for path in args.recording:
        full = summarize(path, app('android', 'package'))
        sessions = [s for row in full['snapshots'] for s in row['sessions']]
        positions = [s['position_ms'] for s in sessions if s['state'] == 'PLAYING' and s['position_ms'] is not None]
        result.append({'recording': str(path), 'snapshot_count': full['snapshot_count'],
                       'absent_snapshots': full['absent_snapshots'], 'observed_states': full['observed_states'],
                       'playing_position_bounds_ms': [min(positions), max(positions)] if positions else None,
                       'metadata': sorted({s['metadata'] for s in sessions})})
    encoded = json.dumps(result, indent=2) + '\n'
    if args.out:
        args.out.parent.mkdir(parents=True, exist_ok=True)
        with args.out.open('x') as output:
            output.write(encoded)
    print(encoded, end='')


if __name__ == '__main__':
    main()
