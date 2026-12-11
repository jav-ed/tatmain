# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Compare adhan_out.txt (adhan-kotlin, or the file given as the first argument, for example our own port's ours_out.txt) with aladhan.json (Aladhan API): minutes of difference per prayer, per method, per place."""
import json, sys
from collections import defaultdict
from pathlib import Path

here = Path(__file__).parent
cache = json.loads((here / "out" / "aladhan.json").read_text())
names = ["Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"]

def minutes(t): h, m = t.split(":"); return int(h) * 60 + int(m)
def diff(a, b):
    d = minutes(a) - minutes(b)
    return d - 1440 if d > 720 else d + 1440 if d < -720 else d

rows = defaultdict(list)   # (method, place) -> list of (prayer, diff)
errors = defaultdict(int)
total = 0
for line in (here / (sys.argv[1] if len(sys.argv) > 1 else "out/adhan_out.txt")).read_text().splitlines():
    mid, mname, place, day, *t = line.split("|")
    school = 1 if mname.endswith("-hanafi") else 0
    k = f"{mid}|{school}|{place}|{day[:7]}"
    if k not in cache:
        continue
    total += 1
    if t[0] == "ERROR":
        errors[(mname, place)] += 1
        continue
    al = cache[k][int(day[8:]) - 1]
    for i, n in enumerate(names):
        rows[(mname, place)].append((n, diff(t[i], al[n])))

print(f"days compared: {total}")
print("\nPer method: share of times within 0 / 1 / 2 minutes, worst difference (minutes), prayer with the worst")
by_method = defaultdict(list)
for (mname, place), v in rows.items():
    by_method[mname].extend(v)
for mname, v in sorted(by_method.items()):
    n = len(v)
    w = max(v, key=lambda p: abs(p[1]))
    print(f"{mname:16} n={n:5} exact={sum(1 for _,d in v if d==0)/n:5.1%} within1={sum(1 for _,d in v if abs(d)<=1)/n:5.1%} within2={sum(1 for _,d in v if abs(d)<=2)/n:5.1%} worst={w[1]:+4d} ({w[0]})")

print("\nPer prayer over all methods (mean difference, min..max)")
per_prayer = defaultdict(list)
for v in by_method.values():
    for n, d in v: per_prayer[n].append(d)
for n in names:
    v = per_prayer[n]; print(f"{n:8} mean={sum(v)/len(v):+.2f} min={min(v):+d} max={max(v):+d} within1={sum(1 for d in v if abs(d)<=1)/len(v):.1%}")

print("\nPer place, worst per prayer over all methods except Moonsighting and Turkey")
for place in sorted({p for _, p in rows}):
    v = [x for (m, p), vv in rows.items() if p == place and m not in ("Moonsighting", "Turkey") for x in vv]
    bad = [x for x in v if abs(x[1]) > 1]
    print(f"{place:9} n={len(v)} outside+-1={len(bad)} ({len(bad)/len(v):.1%})", sorted({(n) for n, _ in bad}))
print("\nADHAN threw (hard error) for:", dict(errors))
