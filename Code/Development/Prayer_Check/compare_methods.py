# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Per method and per prayer, the difference in minutes between our port (out/ours_out.txt) and Aladhan (out/aladhan.json) at the low latitude places
(Makkah, Cairo, Jakarta, Sydney, Istanbul, NewYork), where the high latitude rules do not matter. Prints the share within one minute and the most common
difference per prayer, to see whether a method has a constant offset (a missing adjustment) or scatter (a different angle)."""
import json, sys
from collections import Counter, defaultdict
from pathlib import Path

here = Path(__file__).parent
cache = json.loads((here / "out" / "aladhan.json").read_text())
names = ["Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"]
low = {"Makkah", "Cairo", "Jakarta", "Sydney", "Istanbul", "NewYork"}
only = {int(x) for x in sys.argv[1:]}

def minutes(t): h, m = t.split(":"); return int(h) * 60 + int(m)
def diff(a, b):
    d = minutes(a) - minutes(b)
    return d - 1440 if d > 720 else d + 1440 if d < -720 else d

by = defaultdict(lambda: defaultdict(list))
for line in (here / "out" / "ours_out.txt").read_text().splitlines():
    mid, mname, place, day, *t = line.split("|")
    if place not in low or (only and int(mid) not in only) or mname.endswith("-hanafi") or t[0] == "ERROR":
        continue
    al = cache[f"{mid}|0|{place}|{day[:7]}"][int(day[8:]) - 1]
    for i, n in enumerate(names):
        by[(int(mid), mname)][n].append(diff(t[i], al[n]))
for (mid, mname), per in sorted(by.items()):
    parts = []
    for n in names:
        v = per[n]; c = Counter(v).most_common(2)
        parts.append(f"{n[:3]} w1={sum(1 for d in v if abs(d) <= 1)/len(v):4.0%} mode={c[0][0]:+d}")
    print(f"{mid:2} {mname:22}", " | ".join(parts))
