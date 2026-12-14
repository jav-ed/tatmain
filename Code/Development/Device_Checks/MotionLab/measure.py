"""One player at a time in the same debug APK. HWUI sees the window, not all native work."""
import argparse
import json
import re
import time
import zipfile
from phone import APK, PACKAGE, ROOT, adb, foreground, open_lab, pick_serial, verify_installed_apk

OUT = ROOT / 'Scratch/Investigation/Motion'
serial = pick_serial(None)


def shell(command):
    return adb(serial, 'shell', command)


def counters(pid):
    fields = shell(f"cat /proc/{pid}/stat").split()
    if fields[0] != pid:
        raise ValueError(f"Expected running process {pid}, got {fields[0]}")
    return time.monotonic(), int(fields[13]) + int(fields[14])


def field(pattern, text):
    match = re.search(pattern, text, re.MULTILINE)
    if not match:
        raise ValueError(f"Expected metric {pattern} missing on {serial}")
    return int(match.group(1))


def sample(player, hz):
    open_lab(serial, None if player == "Stillwater" else player)
    time.sleep(2)
    pid = shell(f'pidof {PACKAGE}').strip()
    shell(f'dumpsys gfxinfo {PACKAGE} reset')
    start, cpu = counters(pid)
    time.sleep(12)
    end, after = counters(pid)
    gfx = shell(f'dumpsys gfxinfo {PACKAGE}')
    mem = shell(f'dumpsys meminfo {PACKAGE}')
    foreground(serial)
    (OUT/f'{player}.txt').write_text(gfx+'\n'+mem)
    frames=field(r'^Total frames rendered: (\d+)',gfx)
    if not frames:
        raise RuntimeError(f"No rendered frames recorded for {player}")
    return dict(player=player, elapsed=round(end-start,2), frames=frames,
                janky=field(r'^Janky frames: (\d+)',gfx),
                p50=field(r'^50th percentile: (\d+)',gfx),
                p95=field(r'^95th percentile: (\d+)',gfx),
                process_cpu_pct_one_core=round((after-cpu)*100/hz/(end-start),1),
                pss_mib=round(field(r'TOTAL PSS:\s+(\d+)',mem)/1024,1))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    modes = parser.add_mutually_exclusive_group()
    modes.add_argument("--landscape", action="store_true", help="Measure the default Stillwater sunset")
    modes.add_argument("--rive-only", action="store_true", help="Compare legacy seeking with autonomous Compose playback")
    args = parser.parse_args()
    if args.landscape:
        players, name = ('Stillwater',), 'landscape_metrics'
    elif args.rive_only:
        players, name = ('Rive', 'RiveModern'), 'rive_metrics'
    else:
        players, name = ('Compose', 'Compottie', 'Rive', 'Filament'), 'metrics'
    foreground(serial)
    OUT.mkdir(exist_ok=True,parents=True)
    hz=int(shell('getconf CLK_TCK'))
    report=dict(sha=verify_installed_apk(serial,APK,PACKAGE),apk_bytes=APK.stat().st_size,samples=[])
    with zipfile.ZipFile(APK) as apk:
        report["payload"]={i.filename:[i.file_size,i.compress_size] for i in apk.infolist()
            if i.filename.startswith(('lib/','assets/dawn','assets/canvas','assets/journal'))}
    for player in players:
        foreground(serial)
        sample_result=sample(player,hz)
        report['samples'].append(sample_result)
        print(sample_result,flush=True)
        (OUT/f'{name}.json').write_text(json.dumps(report,indent=2))
    if not args.landscape:
        open_lab(serial, "Compare")


if __name__ == '__main__':
    main()
