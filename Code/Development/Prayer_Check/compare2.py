# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Second look: low latitudes only, per method and prayer: mean difference and share within one minute (adhan-kotlin minus Aladhan)."""
import json
from collections import defaultdict
from pathlib import Path
here = Path(__file__).parent
cache = json.loads((here / "out" / "aladhan.json").read_text())
names = ["Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"]
def minutes(t): h, m = t.split(":"); return int(h) * 60 + int(m)
def diff(a, b):
    d = minutes(a) - minutes(b)
    return d - 1440 if d > 720 else d + 1440 if d < -720 else d
LOW = {"Makkah", "Cairo", "Jakarta", "Sydney", "NewYork", "Istanbul"}
acc = defaultdict(lambda: defaultdict(list))
hi = defaultdict(lambda: defaultdict(list))   # (place, month) -> prayer -> diffs, MWL only
for line in (here / "out" / "adhan_out.txt").read_text().splitlines():
    mid, mname, place, day, *t = line.split("|")
    school = 1 if mname.endswith("-hanafi") else 0
    al = cache[f"{mid}|{school}|{place}|{day[:7]}"][int(day[8:]) - 1]
    for i, n in enumerate(names):
        d = diff(t[i], al[n])
        if place in LOW: acc[mname][n].append(d)
        if mname == "MWL" and place in ("London", "Berlin"): hi[(place, day[5:7])][n].append(d)
print("LOW LATITUDES (6 places x 3 months): mean diff in minutes (within 1 min share)")
print(f"{'method':14}" + "".join(f"{n:>16}" for n in names))
for m in sorted(acc):
    print(f"{m:14}" + "".join(f"{sum(acc[m][n])/len(acc[m][n]):+7.2f} ({sum(1 for d in acc[m][n] if abs(d)<=1)/len(acc[m][n]):4.0%})" for n in names))
print("\nHIGH LATITUDES, MWL only: mean diff (min..max) for Fajr and Isha")
for k in sorted(hi):
    f, i = hi[k]["Fajr"], hi[k]["Isha"]
    print(k, f"Fajr {sum(f)/len(f):+6.1f} ({min(f):+d}..{max(f):+d})  Isha {sum(i)/len(i):+6.1f} ({min(i):+d}..{max(i):+d})  Dhuhr {sum(hi[k]['Dhuhr'])/len(hi[k]['Dhuhr']):+.2f}")
