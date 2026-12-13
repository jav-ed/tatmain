#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Measure real Android catalogue phases in a reserved, owned native slot, without changing downloads or app choices.

Use an explicit installed diagnostic APK. Each sample force-stops/reopens the app and waits for all three production
phase records. It is a cold process, not a cold OS or physical-phone benchmark. --keep-open leaves the last profile
available for a separate screenshot and visual inspection; this observer never captures unseen UI automatically.
"""
import argparse
import json
from pathlib import Path
import statistics
import sys
import time

# The generic phone tools stay in the app-skills skill; this check is the app's own.
SKILL_CODE = Path(__file__).resolve().parents[4] / ".agents/skills/app-skills/Code"
sys.path.extend([str(SKILL_CODE), str(SKILL_CODE / "Device")])
from adb_tools import adb, pick_serial, verify_installed_apk
from machine import REPO
from inputs import ACTIVITY, PACKAGE, catalogue_identity, inventory, shell

TAG = 'TatmainCatalogue'
PHASES = ['Packs', 'Streams', 'Inventory']


def phase_rows(serial, since):
    raw = adb(serial, 'logcat', '-d', '-v', 'raw', '-s', TAG)
    result = []
    for line in raw.splitlines():
        if not line.startswith('{'):
            continue
        row = json.loads(line)
        if row['uptime_ms'] < since:
            continue
        if row['phase'] not in PHASES or any(isinstance(row[key], bool) or not isinstance(row[key], int) or row[key] < 0
                                             for key in ('micros', 'packs', 'files', 'uptime_ms')):
            raise ValueError(f'Invalid native catalogue diagnostic: {row!r}')
        result.append(row)
    names = [row['phase'] for row in result]
    if names != PHASES[:len(names)]:
        raise ValueError(f'Missing, repeated or out-of-order native phases: {names}')
    return result, raw


def sample(serial, index, output, timeout):
    shell(serial, f'am force-stop {PACKAGE}')
    before = inventory(serial)
    since = int(float(adb(serial, 'shell', 'cat', '/proc/uptime').split()[0]) * 1000)
    began = time.monotonic()
    shell(serial, f'am start -W -n {PACKAGE}/{ACTIVITY} --es start_route reciter:mp3quran.112')
    shown = set()
    deadline = began + timeout
    while True:
        rows, raw = phase_rows(serial, since)
        for row in rows:
            if row['phase'] not in shown:
                print(json.dumps({'sample': index, **row}), flush=True)
                shown.add(row['phase'])
        (output / f'{index}-phases.log').write_text(raw)
        if len(rows) == len(PHASES):
            break
        if time.monotonic() >= deadline:
            raise TimeoutError(f'Native catalogue preparation exceeded {timeout}s: phases={rows}')
        time.sleep(0.5)
    prepared_seconds = time.monotonic() - began
    after = inventory(serial)
    if before != after:
        (output / f'{index}-inventory-mismatch.json').write_text(json.dumps({'before': before, 'after': after}, indent=2) + '\n')
        raise ValueError('Opening the reciter profile changed receipt/staging inventory; do not accept the measurement')
    result = {'sample': index, 'phases': rows, 'process_to_prepared_seconds': prepared_seconds, 'inventory': before}
    (output / f'{index}-sample.json').write_text(json.dumps(result, indent=2) + '\n')
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--apk', type=Path, required=True)
    parser.add_argument('--into', type=Path, required=True)
    parser.add_argument('--device', required=True)
    parser.add_argument('--avd', default='Tatmain_A8')
    parser.add_argument('--samples', type=int, default=2)
    parser.add_argument('--timeout', type=int, default=240)
    parser.add_argument('--keep-open', action='store_true', help='leave the last successful profile open for separate visual inspection')
    args = parser.parse_args()
    if not 1 <= args.samples <= 3 or not 30 <= args.timeout <= 300:
        parser.error('Use 1..3 cold-process samples and a 30..300-second per-sample timeout')
    output = args.into.resolve()
    audit = (REPO / 'Scratch/Audit').resolve()
    if not output.is_relative_to(audit) or output == audit or output.exists() or args.into.is_symlink():
        parser.error('Native observation needs a new directory strictly below Scratch/Audit')
    serial = pick_serial(args.device)
    avd = adb(serial, 'emu', 'avd', 'name').strip().splitlines()
    if not serial.startswith('emulator-') or avd != [args.avd, 'OK']:
        raise ValueError(f'This observation is limited to the explicitly owned emulator: device={serial}, reply={avd}')
    apk_hash = verify_installed_apk(serial, args.apk, PACKAGE)
    output.mkdir(parents=True)
    inputs = {'apk': str(args.apk.resolve()), 'sha256': apk_hash, 'device': serial, 'avd': args.avd,
              'catalogues': catalogue_identity(args.apk), 'samples': args.samples,
              'scope': 'Android cold process with existing receipt/staging inventory, no OS cache reset or network transfer'}
    (output / 'inputs.json').write_text(json.dumps(inputs, indent=2) + '\n')
    original = adb(serial, 'shell', 'getprop', f'log.tag.{TAG}').strip()
    succeeded = False
    try:
        shell(serial, f'setprop log.tag.{TAG} DEBUG')
        samples = [sample(serial, index, output, args.timeout) for index in range(args.samples)]
        summary = {'samples': len(samples), 'sha256': apk_hash,
                   'median_micros': {phase: statistics.median(next(row['micros'] for row in s['phases'] if row['phase'] == phase)
                                                             for s in samples) for phase in PHASES},
                   'counts': [{k: row[k] for k in ('phase', 'packs', 'files')} for row in samples[0]['phases']]}
        (output / 'summary.json').write_text(json.dumps(summary, indent=2) + '\n')
        print(json.dumps(summary, indent=2), flush=True)
        succeeded = True
    finally:
        if not succeeded or not args.keep_open:
            shell(serial, f'am force-stop {PACKAGE}')
        shell(serial, f'setprop log.tag.{TAG} ' + (original or "''"))
        (output / 'anr.log').write_text(adb(serial, 'logcat', '-d', '-b', 'events', '-s', 'am_anr'))


if __name__ == '__main__':
    main()
