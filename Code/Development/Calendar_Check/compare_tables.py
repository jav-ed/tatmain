# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Compare three Umm al-Qura tables month by month:
  1. the JDK table (out/uaq_table.txt, made by `java Gen.java`),
  2. the table inside HijrahDateTime (Repos/HijrahDateTime, MIT),
  3. hijridate's month starts, built from archived Umm al-Qura publications and KACST data (dralshehri/hijridate, MIT, fetched from GitHub).
Prints how many months differ per range. See Project_Manag/Docs/Investigation/Libraries/Calendar/data_Provenance.md."""
import re, subprocess
from collections import Counter
from pathlib import Path
here = Path(__file__).parent
repo = here.parent.parent.parent

jdk_starts, jdk_masks = {}, {}
for line in (here / "out" / "uaq_table.txt").read_text().splitlines():
    p = line.split()
    if len(p) == 3 and p[0].isdigit():
        y, start, mask = int(p[0]), int(p[1]), p[2]
        jdk_masks[y] = mask
        d = start
        for m in range(12):
            jdk_starts[(y, m + 1)] = d
            d += 30 if mask[m] == "1" else 29
print("JDK table:", min(jdk_masks), "to", max(jdk_masks), "AH,", len(jdk_masks), "years")

# 2. HijrahDateTime: one 12-bit mask per year, leftmost bit = Muharram, 1 = 30 days
src = (repo / "Repos/HijrahDateTime/core/src/commonMain/kotlin/com/abdulrahman_b/hijrahdatetime/internal/UmmAlQuraData.kt").read_text()
masks = [int(m.replace("_", ""), 2) for m in re.findall(r"0b([01_]+),\s*//\s*Year", src)]
theirs = {1300 + i: "".join("1" if (m >> (11 - k)) & 1 else "0" for k in range(12)) for i, m in enumerate(masks)}
bad = [y for y in jdk_masks if theirs.get(y) != jdk_masks[y]]
print(f"HijrahDateTime: {len(theirs)} years, differing years against the JDK: {bad or 'none'}")

# 3. hijridate: MONTH_STARTS are day numbers JDN - 2,400,000, from 1 Muharram 1343; epoch day = value - 40588
raw = subprocess.run(["gh", "api", "repos/dralshehri/hijridate/contents/src/hijridate/ummalqura.py", "--jq", ".content"], capture_output=True, text=True, check=True).stdout
import base64
code = base64.b64decode(raw).decode()
starts = [int(x) for x in re.findall(r"\b(\d{5})\b", code.split("MONTH_STARTS")[1].split(")")[0])]
for lo, hi in [(1343, 1419), (1420, 1450), (1451, 1500)]:
    tot = diff = 0
    kinds = Counter()
    for y in range(lo, hi + 1):
        for m in range(1, 13):
            d = (starts[(y - 1343) * 12 + m - 1] - 40588) - jdk_starts[(y, m)]
            tot += 1; diff += d != 0; kinds[d] += 1
    print(f"hijridate against the JDK, {lo} to {hi} AH: {diff} of {tot} months start on a different day ({diff / tot:.0%})  {dict(sorted(kinds.items()))}")
