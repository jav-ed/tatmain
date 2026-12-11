# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Fetch Aladhan monthly calendars for every (method, place, month) that adhan_out.txt (or the file given as the first argument) holds, cache to aladhan.json."""
import json, sys, time, urllib.request, urllib.parse
from pathlib import Path

here = Path(__file__).parent
places = {
    "Makkah": (21.4225, 39.8262, "Asia/Riyadh"), "Cairo": (30.0444, 31.2357, "Africa/Cairo"),
    "London": (51.5074, -0.1278, "Europe/London"), "Jakarta": (-6.2088, 106.8456, "Asia/Jakarta"),
    "Sydney": (-33.8688, 151.2093, "Australia/Sydney"), "NewYork": (40.7128, -74.0060, "America/New_York"),
    "Istanbul": (41.0082, 28.9784, "Europe/Istanbul"), "Berlin": (52.52, 13.405, "Europe/Berlin"),
}
keys = set()
for line in (here / (sys.argv[1] if len(sys.argv) > 1 else "out/adhan_out.txt")).read_text().splitlines():
    mid, mname, place, day, *_ = line.split("|")
    school = 1 if mname.endswith("-hanafi") else 0
    keys.add((int(mid), school, place, day[:7]))
cache_path = here / "out" / "aladhan.json"
cache = json.loads(cache_path.read_text()) if cache_path.exists() else {}
for n, (mid, school, place, ym) in enumerate(sorted(keys)):
    k = f"{mid}|{school}|{place}|{ym}"
    if k in cache:
        continue
    lat, lon, tz = places[place]
    y, m = ym.split("-")
    q = urllib.parse.urlencode({"latitude": lat, "longitude": lon, "method": mid, "school": school, "timezonestring": tz})
    url = f"https://api.aladhan.com/v1/calendar/{int(y)}/{int(m)}?{q}"
    for attempt in range(6):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "tatmain-investigation"}), timeout=30) as r:
                data = json.load(r)
            cache[k] = [{kk: d["timings"][kk][:5] for kk in ("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")} for d in data["data"]]
            break
        except Exception as e:
            print("retry", k, e, file=sys.stderr); time.sleep(2 + attempt * 3)
    else:
        raise SystemExit(f"giving up on {url}")
    if n % 20 == 0:
        cache_path.write_text(json.dumps(cache)); print(n, len(keys), flush=True)
    time.sleep(0.25)
cache_path.write_text(json.dumps(cache)); print("done", len(cache))
