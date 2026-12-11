#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Retain an already-started numeric-only full pilot plus byte-identical review originals, without another API call."""
import argparse
import json
import os
from pathlib import Path
import shutil
import sys
import time

from cache import create, digest, location, write
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from reference import asset


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--run', type=Path, required=True)
    parser.add_argument('--follow-pid', type=int)
    args = parser.parse_args()
    plan = json.loads((args.run / 'request.json').read_text())
    if plan.get('format') != 'speech-full-request/v1' or plan.get('network_requested') is not True:
        raise ValueError('Retention importer needs an already-started full-request receipt')
    originals = [('Audio', asset(plan['recording']['path']), plan['recording']),
                 ('Arabic', asset(plan['reference']['source']['path']), plan['reference']['source']),
                 ('Published_Timings', asset(plan['published_timing']['path']), plan['published_timing'])]
    target = location(plan)
    if target.exists():
        if json.loads((target / 'Request/request.json').read_text()) != plan:
            raise ValueError('Existing cache entry belongs to another request receipt')
    else:
        target = create(plan, originals)
    status = target / 'Response/retention_status.json'
    if not status.exists():
        write(status, {'raw_response_available': False, 'receiver': 'numeric-only call already running before retention request',
                       'numeric_outputs_preserved': True, 'original_inputs_pinned': True, 'automatic_resubmission': False})
    if args.follow_pid:
        command = Path(f'/proc/{args.follow_pid}/cmdline')
        if command.exists() and b'Code/Development/Assets/Timing/Evaluation/Full/run.py' not in command.read_bytes().split(b'\0'):
            raise ValueError('Refusing to follow a process other than the owned full-pilot receiver')
    copied = []
    started = time.monotonic()
    names = ('response_info.json', 'timing_audit.json', 'ayah_review.json', 'failure.json')
    while True:
        for name in names:
            source, destination = args.run / name, target / 'Analysis' / name
            if not source.is_file(): continue
            try:
                json.loads(source.read_bytes())
            except json.JSONDecodeError:
                continue  # The live receiver is still writing; never retain a half-written JSON document.
            if destination.exists():
                if digest(destination) != digest(source): raise ValueError('A retained analysis artifact changed: ' + name)
                continue
            with source.open('rb') as input_file, destination.open('xb') as output:
                os.chmod(destination, 0o600); shutil.copyfileobj(input_file, output)
                output.flush(); os.fsync(output.fileno())
            copied.append(name)
            print('Retained completed numeric artifact:', name, flush=True)
        alive = False
        if args.follow_pid:
            try: os.kill(args.follow_pid, 0); alive = True
            except ProcessLookupError: pass
        if not alive: break
        if time.monotonic() - started > 1000:
            raise ValueError('Retention follower reached its bound; saved inputs/artifacts remain intact')
        time.sleep(1)
    finished = target / 'Analysis/retention_finished.json'
    if not finished.exists():
        write(finished, {'files': [name for name in names if (target / 'Analysis' / name).exists()],
                         'raw_response_available': False, 'original_inputs_pinned': True, 'api_calls_made_by_importer': 0})
    print('Persistent review cache:', target, flush=True)


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError) as error:
        detail = str(error) if isinstance(error, ValueError) else type(error).__name__
        sys.exit('Retention stopped: ' + detail)
