# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Turn the official timetables that ship with Adhan's tests (Repos/adhan-kotlin/Shared/Times, no licence given, so read here and never copied
into our repo) into out/published_cases.tsv (what Eval.kt reads) and out/published_truth.json (the published times in 24 h)."""
import json, glob
from datetime import datetime
from pathlib import Path
here = Path(__file__).parent
src = here.parent.parent.parent / "Repos" / "adhan-kotlin" / "Shared" / "Times"
rows, truth = [], {}
def h24(s): return datetime.strptime(s.strip(), "%I:%M %p").strftime("%H:%M")
for f in sorted(glob.glob(str(src / "*.json"))):
    d = json.load(open(f)); p = d["params"]; name = Path(f).stem.replace(" ", "")
    truth[name] = {"params": p, "variance": d.get("variance", 0), "source": d["source"][0],
                   "times": {t["date"]: [h24(t[k]) for k in ("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")] for t in d["times"]}}
    for t in d["times"]:
        rows.append("|".join([name, p["method"], p["madhab"], str(p["latitude"]), str(p["longitude"]), p["timezone"], t["date"]]))
(here / "out").mkdir(exist_ok=True)
(here / "out" / "published_cases.tsv").write_text("\n".join(rows) + "\n")
(here / "out" / "published_truth.json").write_text(json.dumps(truth))
print(len(rows), "published days in", len(truth), "timetables")
