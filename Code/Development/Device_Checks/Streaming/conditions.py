#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# ///
"""Save, change and restore only the owned emulator's streaming diagnostics and network conditions.

begin RECEIPT saves original values before enabling bounded app diagnostics. online/offline change that
same emulator only; restore returns every saved value. Keep the receipt with the native observations.
"""
import argparse
import json
from pathlib import Path
import sys

# The generic phone tools stay in the app-skills skill; this check is the app's own.
SKILL_CODE = Path(__file__).resolve().parents[4] / ".agents/skills/app-skills/Code"
sys.path.extend([str(SKILL_CODE), str(SKILL_CODE / "Device")])
from adb_tools import adb, pick_serial

PROPS = ('log.tag.TatmainAudio', 'log.tag.TatmainStream')


def checked_device(serial, expected):
    if not serial.startswith('emulator-'):
        raise ValueError('Network condition changes are limited to the explicitly owned emulator')
    actual = adb(serial, 'emu', 'avd', 'name').strip().splitlines()
    if actual != [expected, 'OK']:
        raise ValueError(f'Emulator ownership mismatch: expected={expected}, actual={actual!r}')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('action', choices=('begin', 'online', 'offline', 'cellular', 'restore'))
    parser.add_argument('receipt', type=Path)
    parser.add_argument('--device')
    parser.add_argument('--avd', default='Tatmain_A8')
    args = parser.parse_args()
    serial = pick_serial(args.device)
    checked_device(serial, args.avd)
    if args.action == 'begin':
        state = {'device': serial, 'avd': args.avd,
                 'properties': {p: adb(serial, 'shell', 'getprop', p).strip() for p in PROPS},
                 'network': {k: adb(serial, 'shell', 'settings', 'get', 'global', k).strip()
                             for k in ('wifi_on', 'mobile_data')}}
        if any(v not in ('0', '1') for v in state['network'].values()):
            raise ValueError(f'Cannot restore non-boolean network settings: {state["network"]}')
        args.receipt.parent.mkdir(parents=True, exist_ok=True)
        with args.receipt.open('x') as output:
            json.dump(state, output, indent=2)
            output.write('\n')
        for prop in PROPS:
            adb(serial, 'shell', 'setprop', prop, 'DEBUG')
    else:
        state = json.loads(args.receipt.read_text())
        if state['device'] != serial or state['avd'] != args.avd:
            raise ValueError('This receipt belongs to a different emulator')
        if args.action == 'restore':
            for prop in PROPS:
                value = state['properties'][prop]
                # adb's shell requires an explicit quoted argument for the empty property value.
                adb(serial, 'shell', 'setprop', prop, value or "''")
            wanted = state['network']
        else:
            value = '1' if args.action == 'online' else '0'
            wanted = dict(wifi_on=value, mobile_data=value)
            if args.action == 'cellular':
                wanted['mobile_data'] = '1'
        for key, service in (('wifi_on', 'wifi'), ('mobile_data', 'data')):
            adb(serial, 'shell', 'svc', service, 'enable' if wanted[key] == '1' else 'disable')
    print(json.dumps({'action': args.action, 'device': serial,
                      'network': {k: adb(serial, 'shell', 'settings', 'get', 'global', k).strip()
                                  for k in ('wifi_on', 'mobile_data')},
                      'properties': {p: adb(serial, 'shell', 'getprop', p).strip() for p in PROPS}}, indent=2))


if __name__ == '__main__':
    main()
