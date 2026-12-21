# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Turn Diyanet's yearly prayer tables of European cities into the rows of the app's test of the joint calendar (DiyanetTables.kt).

Diyanet publishes one table a year per city (namazvakitleri.diyanet.gov.tr). The pages are fetched once into Scratch/Investigation/Diyanet_Europe and read from
there; the test itself never goes online. Every `--every`th day is kept, and 21 June always, which is enough to pass through each ramp of the summer rule.

    uv run Code/Development/Prayer_Check/Diyanet_Europe/table_rows.py --year 2026 > shared/src/commonTest/kotlin/com/example/quran/core/prayer/times/DiyanetTables.kt
"""
import argparse, html, re, sys, urllib.request
from datetime import date
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
CACHE = ROOT / "Scratch" / "Investigation" / "Diyanet_Europe"
# name: (Diyanet id, latitude, longitude of the city centre, minutes the app may differ). Diyanet gives no coordinates, so the centre is ours.
CITIES = {
    "freiburg": (11011, 47.995, 7.850, 1),
    "koln": (11019, 50.9375, 6.9603, 1),
    "berlin": (11002, 52.520, 13.405, 1),
    "flensburg": (11118, 54.784, 9.437, 1),
    "stockholm": (14351, 59.329, 18.069, 2),
}


def page(city: str, ident: int, year: int) -> str:
    path = CACHE / f"diyanet_{city}_{year}.html"
    if not path.exists():
        CACHE.mkdir(parents=True, exist_ok=True)
        request = urllib.request.Request(f"https://namazvakitleri.diyanet.gov.tr/en-US/{ident}/prayer-time-for-{city}", headers={"User-Agent": "Mozilla/5.0"})
        path.write_bytes(urllib.request.urlopen(request, timeout=60).read())
    return path.read_text(encoding="utf-8", errors="replace")


def rows(text: str, year: int) -> dict[date, list[str]]:
    found = {}
    for row in re.findall(r"<tr[^>]*>(.*?)</tr>", text, flags=re.S):
        cells = [html.unescape(re.sub(r"<[^>]+>", "", c)).strip() for c in re.findall(r"<td[^>]*>(.*?)</td>", row, flags=re.S)]
        if len(cells) == 8 and cells[0].endswith(str(year)):
            d, m, y = map(int, cells[0].split("."))
            found[date(y, m, d)] = cells[2:]
    if len(found) < 365:
        sys.exit(f"Diyanet's table holds only {len(found)} days of {year}: the page changed or is not the year's table")
    return found


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--year", type=int, required=True)
    parser.add_argument("--every", type=int, default=7)
    args = parser.parse_args()
    out = [
        "package com.example.quran.core.prayer.times",
        "",
        f"// Made by Code/Development/Prayer_Check/Diyanet_Europe/table_rows.py from Diyanet's {args.year} tables (namazvakitleri.diyanet.gov.tr): do not edit by hand.",
        "// A row is the day (MMdd) and Fajr, sunrise, Dhuhr, Asr, Maghrib and Isha on the wall clock of the city.",
        "internal class DiyanetTable(val city: String, val latitude: Double, val longitude: Double, val toleranceMinutes: Int, val rows: String)",
        "",
        f"internal val DIYANET_YEAR = {args.year}",
        "",
        "internal val DIYANET_TABLES = listOf(",
    ]
    for city, (ident, lat, lon, tolerance) in CITIES.items():
        table = rows(page(city, ident, args.year), args.year)
        kept = sorted(d for d in table if d.timetuple().tm_yday % args.every == 1 or d == date(args.year, 6, 21))
        out.append(f'    DiyanetTable("{city}", {lat}, {lon}, {tolerance}, """')
        out += [f"        {d:%m%d} " + " ".join(table[d]) for d in kept]
        out.append('    """),')
    out.append(")")
    print("\n".join(out))


main()
