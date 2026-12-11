# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Compare Adhan (out/published_out.txt) and Aladhan with the official timetables (out/published_truth.json): worst and mean difference per prayer."""
import json, time, urllib.parse, urllib.request
from collections import defaultdict
from pathlib import Path
here = Path(__file__).parent
truth = json.loads((here / "out" / "published_truth.json").read_text())
ALADHAN = {"Turkey": 13, "Qatar": 10, "Dubai": 16, "Kuwait": 9, "MoonsightingCommittee": 15, "UmmAlQura": 4, "Singapore": 11}
names = ["Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"]
def mm(t): h, m = t.split(":"); return int(h) * 60 + int(m)
def dd(a, b):
    d = mm(a) - mm(b)
    return d - 1440 if d > 720 else d + 1440 if d < -720 else d
adhan = {}
for line in (here / "out" / "published_out.txt").read_text().splitlines():
    f, date, *t = line.split("|"); adhan[(f, date)] = t
cache_path = here / "out" / "published_aladhan.json"
cache = json.loads(cache_path.read_text()) if cache_path.exists() else {}
def aladhan_month(f, ym):
    k = f"{f}|{ym}"
    if k not in cache:
        p = truth[f]["params"]
        q = urllib.parse.urlencode({"latitude": p["latitude"], "longitude": p["longitude"], "method": ALADHAN[p["method"]], "school": 1 if p["madhab"] == "Hanafi" else 0, "timezonestring": p["timezone"]})
        y, m = ym.split("-")
        with urllib.request.urlopen(urllib.request.Request(f"https://api.aladhan.com/v1/calendar/{int(y)}/{int(m)}?{q}", headers={"User-Agent": "tatmain-investigation"}), timeout=30) as r:
            cache[k] = [[d["timings"][n][:5] for n in names] for d in json.load(r)["data"]]
        time.sleep(0.3)
    return cache[k]
res = defaultdict(lambda: {"adhan": [[] for _ in names], "aladhan": [[] for _ in names]})
for f, info in truth.items():
    for date, pub in info["times"].items():
        al = aladhan_month(f, date[:7])[int(date[8:]) - 1]
        for i in range(6):
            res[f]["adhan"][i].append(dd(adhan[(f, date)][i], pub[i]))
            res[f]["aladhan"][i].append(dd(al[i], pub[i]))
cache_path.write_text(json.dumps(cache))
print("difference to the official timetable in minutes, worst absolute (mean): Fajr Sunrise Dhuhr Asr Maghrib Isha")
for f, r in res.items():
    n = len(r["adhan"][0]); tol = truth[f]["variance"]
    for who in ("adhan", "aladhan"):
        print(f"{f:28} {who:8} days={n:3} " + " ".join(f"{max(abs(x) for x in v):2d}({sum(v)/len(v):+.1f})" for v in r[who]))
    print(f"{'':28} source: {truth[f]['source']}  published rounding allowance: {tol or 'none stated'}")
