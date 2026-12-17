"""Captures and measures each Tatmain_Web adhan scene in each way of drawing it (Web_Scenes prototype).

    uv run Code/Development/Device_Checks/MotionLab/scenes.py                      # all scenes, all ways
    uv run Code/Development/Device_Checks/MotionLab/scenes.py --only Makkah:Gl --seconds 300
    uv run Code/Development/Device_Checks/MotionLab/scenes.py --compare 20 --only Makkah:Gl Makkah:Agsl

--compare holds every scene's clock at the same second, captures it and measures each way against the WebView,
which runs the website's own code: 0 means the same picture. The pictures differ in the status bar only by the
clock and icons, so that strip is cut off first.

For each pair it starts the scene afresh without controls, reads the first-frame time the app logs, takes a
picture into Scratch/Screenshots/Web_Scenes/ and samples CPU, memory and frames. A WebView draws in its own
renderer process, so that process is counted with the app. Results go to Scratch/Investigation/Web_Scenes/.
"""
import argparse
from pathlib import Path
import json
import re
import subprocess
import time
from phone import APK, PACKAGE, ROOT, adb, foreground, pick_serial, verify_installed_apk

SHOTS = ROOT / "Scratch/Screenshots/Web_Scenes"
OUT = ROOT / "Scratch/Investigation/Web_Scenes"
SCENES = ["Aqsa", "AqsaBlue", "Makkah", "Madinah", "Java", "Sahel", "Andalusia", "Dusk", "Fjord"]
PAIRS = ["Makkah:Agsl", *(f"{s}:{w}" for s in SCENES for w in ("Gl", "WebView"))]
serial = pick_serial(None)


def shell(command):
    return adb(serial, "shell", command)


def webview_pids():
    # WebView renderers run as isolated processes named after the WebView package.
    return {line.split()[0] for line in shell("ps -A -o PID,NAME").splitlines() if "webview" in line and "sandboxed" in line}


def cpu_ticks(pids):
    total = 0
    for pid in pids:
        fields = shell(f"cat /proc/{pid}/stat").split()
        if not fields or fields[0] != pid:
            raise RuntimeError(f"Process {pid} ended during the sample")
        total += int(fields[13]) + int(fields[14])
    return total


def pss_mib(target):
    text = shell(f"dumpsys meminfo {target}")
    match = re.search(r"TOTAL PSS:\s+(\d+)", text)
    if not match:
        raise RuntimeError(f"No TOTAL PSS for {target}")
    return int(match.group(1)) / 1024


def skin_celsius():
    # The live reading; the earlier "Cached temperatures" block can be minutes old.
    text = shell("dumpsys thermalservice").split("Current temperatures from HAL:")[-1]
    match = re.search(r"Temperature\{mValue=([\d.]+), mType=3, mName=SKIN", text)
    if not match:
        raise RuntimeError("No skin temperature in dumpsys thermalservice")
    return float(match.group(1))


def log_lines():
    return shell("logcat -d -v epoch -s WebScenes:I").splitlines()


def frame_rate(lines):
    # Two "frames N" marks with their epoch times give the mean frame rate between them.
    marks = [(float(l.split()[0]), int(re.search(r"frames (\d+)", l)[1])) for l in lines if " frames " in l]
    if len(marks) < 2:
        raise RuntimeError("Fewer than two frame marks; the scene drew fewer than 300 frames")
    (t0, f0), (t1, f1) = marks[0], marks[-1]
    draws = [float(re.search(r"draw ([\d.]+) ms", l)[1]) for l in lines if " frames " in l]
    return round((f1 - f0) / (t1 - t0), 1), round(sum(draws) / len(draws), 2)


def capture(scene, way, name, extra=""):
    shell(f"am start -S -W -n {PACKAGE}/.scenes.ScenesActivity --es scene {scene} --es way {way} --ez bare true {extra}")
    time.sleep(4)
    foreground(serial)
    SHOTS.mkdir(parents=True, exist_ok=True)
    path = SHOTS / name
    path.write_bytes(subprocess.run(["adb", "-s", serial, "exec-out", "screencap", "-p"], check=True, capture_output=True).stdout)
    return path


def difference(a, b):
    # Root mean square difference of the two pictures below the status bar, 0 to 1 of full brightness.
    crops = []
    for path in (a, b):
        crop = path.with_suffix(".crop.png")
        subprocess.run(["magick", str(path), "-crop", "+0+120", "+repage", str(crop)], check=True)
        crops.append(str(crop))
    result = subprocess.run(["compare", "-metric", "RMSE", *crops, "null:"], capture_output=True, text=True)
    match = re.search(r"\(([\d.e-]+)\)", result.stderr)
    if not match:
        raise RuntimeError(f"compare gave no RMSE: {result.stderr}")
    return float(match[1])


def compare(pairs, at):
    report = {}
    for scene in dict.fromkeys(p.split(":")[0] for p in pairs):
        reference = capture(scene, "WebView", f"{scene.lower()}_webview_at{at}.png", f"--ef at {at}")
        for pair in pairs:
            name, way = pair.split(":")
            if name != scene or way == "WebView":
                continue
            shot = capture(scene, way, f"{scene.lower()}_{way.lower()}_at{at}.png", f"--ef at {at}")
            report[pair] = round(difference(shot, reference), 4)
            print(pair, "against WebView:", report[pair], flush=True)
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / f"compare_at{at}.json").write_text(json.dumps(report, indent=2))


def measure(scene, way, seconds, hz):
    before = webview_pids()
    shell("logcat -c")
    start = shell(f"am start -S -W -n {PACKAGE}/.scenes.ScenesActivity --es scene {scene} --es way {way} --ez bare true")
    total = int(re.search(r"TotalTime: (\d+)", start)[1])
    time.sleep(4)
    foreground(serial)
    pid = shell(f"pidof {PACKAGE}").strip()
    crash = shell(f"logcat -d --pid={pid} -s AndroidRuntime:E chromium:E")
    first = [l for l in log_lines() if "first frame" in l]
    if not first:
        raise RuntimeError(f"{scene} {way} drew no frame. App log:\n{crash}")
    SHOTS.mkdir(parents=True, exist_ok=True)
    (SHOTS / f"{scene.lower()}_{way.lower()}.png").write_bytes(subprocess.run(
        ["adb", "-s", serial, "exec-out", "screencap", "-p"], check=True, capture_output=True).stdout)
    renderers = sorted(webview_pids() - before)
    pids = [pid, *renderers]
    heat = skin_celsius()
    t0, c0 = time.monotonic(), cpu_ticks(pids)
    time.sleep(seconds)
    t1, c1 = time.monotonic(), cpu_ticks(pids)
    fps, draw = frame_rate(log_lines())
    return dict(scene=scene, way=way, activity_ms=total,
                first_frame_after_activity_ms=int(re.search(r"after (\d+) ms", first[0])[1]),
                fps=fps, mean_draw_call_ms=draw, cpu_pct_one_core=round((c1 - c0) * 100 / hz / (t1 - t0), 1),
                pss_mib=round(pss_mib(PACKAGE) + sum(pss_mib(r) for r in renderers), 1), renderer_processes=len(renderers),
                skin_c_start=heat, skin_c_end=skin_celsius(), seconds=round(t1 - t0), errors=crash.strip().splitlines()[1:])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--only", nargs="*", default=PAIRS, help="Scene:Way pairs, such as Makkah:Gl")
    parser.add_argument("--seconds", type=int, default=15, help="Sampling window after the picture")
    parser.add_argument("--compare", type=float, help="Hold the clock at this second and compare against the WebView")
    # A release build (assembleRelease, signed with the debug key) runs Kotlin as the app would; the probe still
    # proves the phone holds exactly the file it names.
    parser.add_argument("--apk", type=Path, default=APK, help="The APK installed on the phone, if not the debug build")
    args = parser.parse_args()
    if args.compare is not None:
        compare(args.only, args.compare)
        return
    hz = int(shell("getconf CLK_TCK"))
    report = dict(apk=str(args.apk), sha=verify_installed_apk(serial, args.apk, PACKAGE), samples=[])
    OUT.mkdir(parents=True, exist_ok=True)
    for pair in args.only:
        scene, way = pair.split(":")
        result = measure(scene, way, args.seconds, hz)
        report["samples"].append(result)
        print(result, flush=True)
        (OUT / "metrics.json").write_text(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
