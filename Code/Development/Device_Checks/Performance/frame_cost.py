"""Separate UI work, rendering and presentation gaps in the foreground window's recent frames."""
import csv
import re
from statistics import median

from phone_frames import adb


def cpu_sample(serial, pid):
    # Reading just the process and uptime keeps the sampler off the phone between measurements.
    raw = adb(serial, "shell", f"cat /proc/{int(pid)}/stat /proc/uptime; getconf CLK_TCK")
    stat, uptime, ticks = raw.strip().splitlines()
    fields = stat.rsplit(")", 1)[1].split()
    return float(uptime.split()[0]), (int(fields[11]) + int(fields[12])) / int(ticks)


def recent_frames(dump):
    frames = []
    for block in dump.split("---PROFILEDATA---")[1::2]:
        for row in csv.DictReader(block.strip().splitlines()):
            if row["Flags"] != "0":
                continue
            start = int(row["IntendedVsync"])
            end = int(row["FrameCompleted"])
            if not start < end < start + 60_000_000_000:
                continue
            def span(a, b):
                return (int(row[b]) - int(row[a])) / 1e6
            frames.append({
                "late": span("IntendedVsync", "HandleInputStart"),
                "input": span("HandleInputStart", "AnimationStart"),
                "animation": span("AnimationStart", "PerformTraversalsStart"),
                "layout": span("PerformTraversalsStart", "DrawStart"),
                "draw": span("DrawStart", "SyncQueued"),
                "render": span("SyncQueued", "FrameCompleted"),
                "total": (end - start) / 1e6,
            })
    if not frames and not re.search(r"^Total frames rendered:\s+0$", dump, re.MULTILINE):
        raise ValueError("No complete application frames in gfxinfo framestats")
    return frames


def report(serial, package, before, after):
    elapsed = after[0] - before[0]
    print(f"CPU (% of one core over {elapsed:.2f}s): {100 * (after[1] - before[1]) / elapsed:.2f}")
    frames = recent_frames(adb(serial, "shell", "dumpsys", "gfxinfo", package, "framestats"))
    if not frames:
        print("No frames rendered during this sample. There are no frame times to compare.")
        return
    print(f"Recent frames ({len(frames)}, ms):", *frames[0])
    print("median", *(round(median(r[key] for r in frames), 2) for key in frames[0]))
    for i, row in sorted(enumerate(frames), key=lambda x: -x[1]["total"])[:4]:
        print(f"frame-{i}", *(round(x, 2) for x in row.values()))
