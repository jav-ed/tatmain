# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Fetch Aladhan with each latitudeAdjustmentMethod and compare Fajr and Isha with adhan-kotlin's rule of the same name."""
import json, time, urllib.parse, urllib.request
from collections import defaultdict
from pathlib import Path
here = Path(__file__).parent
cities = {"London": (51.5074, -0.1278, "Europe/London"), "Berlin": (52.52, 13.405, "Europe/Berlin"),
          "Oslo": (59.9139, 10.7522, "Europe/Oslo"), "Tromso": (69.6492, 18.9553, "Europe/Oslo")}
out = [l.split("|") for l in (here / "out" / "highlat_out.txt").read_text().splitlines()]
cache = {}
for rule, city, day, *t in out:
    k = (rule, city, day[:7])
    if k in cache: continue
    lat, lon, tz = cities[city]
    q = urllib.parse.urlencode({"latitude": lat, "longitude": lon, "method": 3, "timezonestring": tz, "latitudeAdjustmentMethod": rule})
    y, m = day[:7].split("-")
    with urllib.request.urlopen(urllib.request.Request(f"https://api.aladhan.com/v1/calendar/{int(y)}/{int(m)}?{q}", headers={"User-Agent": "tatmain-investigation"}), timeout=30) as r:
        cache[k] = [{n: d["timings"][n][:5] for n in ("Fajr", "Isha")} for d in json.load(r)["data"]]
    time.sleep(0.3)
def mm(t): h, m = t.split(":"); return int(h) * 60 + int(m)
def dd(a, b):
    d = mm(a) - mm(b)
    return d - 1440 if d > 720 else d + 1440 if d < -720 else d
res = defaultdict(list); err = defaultdict(int)
for rule, city, day, *t in out:
    if t[0] == "ERROR": err[(rule, city, day[5:7])] += 1; continue
    al = cache[(rule, city, day[:7])][int(day[8:]) - 1]
    res[(rule, city, day[5:7])].append((dd(t[0], al["Fajr"]), dd(t[1], al["Isha"])))
print("rule city month : days, Fajr diff mean (min..max), Isha diff mean (min..max), threw")
for k in sorted(set(res) | set(err)):
    v = res.get(k, [])
    if v:
        f = [a for a, _ in v]; i = [b for _, b in v]
        print(k, len(v), f"Fajr {sum(f)/len(f):+.1f} ({min(f):+d}..{max(f):+d}) Isha {sum(i)/len(i):+.1f} ({min(i):+d}..{max(i):+d})", f"threw {err[k]}" if err[k] else "")
    else:
        print(k, 0, "no times", f"threw {err[k]}")
