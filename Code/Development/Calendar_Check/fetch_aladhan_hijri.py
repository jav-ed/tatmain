# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Fetch Aladhan's Gregorian to Hijri conversions as an independent reference for our `core/calendar`, one request per Gregorian month
(gToHCalendar), and write numbers only: `yyyy-mm-dd hijriYear hijriMonth hijriDay`, one line per day, to out/aladhan_<method>.txt.

    uv run fetch_aladhan_hijri.py UAQ            # every month from April 1999 to June 2029, the range our Umm al-Qura table is confirmed for
    uv run fetch_aladhan_hijri.py MATHEMATICAL   # every third year from 1950 to 2090, the tabular count

Aladhan names its counts `UAQ` (Umm al-Qura), `MATHEMATICAL` (a tabular rule), `HJCoSA` and `DIYANET`. The page of the API is read on the day the file is written (the first
line says when). It is a test reference on the developer's machine, never part of the app, and the lines are facts about dates, not text."""
import json, sys, time, urllib.request
from datetime import date
from pathlib import Path

method = sys.argv[1]
months = []
if method == "UAQ":
    y, m = 1999, 4
    while (y, m) <= (2029, 6):
        months.append((y, m)); m += 1
        if m == 13: y, m = y + 1, 1
elif method == "MATHEMATICAL":
    months = [(y, m) for y in range(1950, 2091, 3) for m in range(1, 13)]
else:
    raise SystemExit(f"unknown method {method}")
out = Path(__file__).parent / "out" / f"aladhan_{method}.txt"
lines = [f"# Aladhan gToHCalendar, calendarMethod={method}, read {date.today()}"]
for y, m in months:
    url = f"https://api.aladhan.com/v1/gToHCalendar/{m}/{y}?calendarMethod={method}"
    for attempt in range(6):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "tatmain-investigation"}), timeout=30) as r:
                data = json.load(r)["data"]
            break
        except Exception as e:
            print("retry", url, e, file=sys.stderr); time.sleep(2 + attempt * 3)
    else:
        raise SystemExit(f"giving up on {url}")
    for d in data:
        g = d["gregorian"]["date"]            # dd-mm-yyyy
        h = d["hijri"]
        lines.append(f"{g[6:]}-{g[3:5]}-{g[:2]} {h['year']} {h['month']['number']} {h['day']}")
    time.sleep(0.25)
out.write_text("\n".join(lines) + "\n")
print("wrote", out, len(lines) - 1, "days")
