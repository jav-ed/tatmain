# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Turn Aladhan's day by day Hijri conversions (out/aladhan_*.txt, from fetch_aladhan_hijri.py) and ICU's (out/icu_*.txt, from icu_hijri.js) into the test fixture
shared/src/commonTest/kotlin/com/example/quran/core/calendar/count/HijriWitnessFixture.kt, numbers only. Aladhan is the witness for Umm al-Qura and the civil tabular count, ICU for the
astronomical one (Aladhan has none); the script also checks that ICU agrees with Aladhan on the civil count (every day) and on Umm al-Qura (every day of 1420 to 1450 AH).

Every day of a window is read and checked to follow the one before it (the Gregorian day plus one, the Hijri day plus one or the first of the next month, and a month of 29 or 30 days),
so keeping only the first day of each Hijri month, the first day of each Gregorian month and the last day of each window loses nothing: the days between follow by counting.

    uv run make_fixture.py"""
from datetime import date, timedelta
from pathlib import Path

here = Path(__file__).parent
target = here.parents[2] / "shared/src/commonTest/kotlin/com/example/quran/core/calendar/count/HijriWitnessFixture.kt"


def read(name):
    lines = (here / "out" / f"{name}.txt").read_text().splitlines()
    header, rows = lines[0], []
    for line in lines[1:]:
        g, y, m, d = line.split()
        rows.append((date.fromisoformat(g), int(y), int(m), int(d)))
    return header, rows


def check_chain(method, rows):
    """Raise on any day that does not follow its predecessor (a window break between two fetched months is a jump of more than one Gregorian day and is allowed)."""
    for before, after in zip(rows, rows[1:]):
        if after[0] - before[0] != timedelta(days=1):
            continue
        same_month = (after[1], after[2], after[3]) == (before[1], before[2], before[3] + 1)
        next_month = after[3] == 1 and (after[1], after[2]) in ((before[1], before[2] + 1), (before[1] + 1, 1)) and before[3] in (29, 30)
        if not (same_month or next_month):
            raise SystemExit(f"{method}: {after[0]} is Hijri {after[1:]} after {before[1:]} on {before[0]}, which is no step of one day")


def pick(rows):
    chosen = {}
    for i, row in enumerate(rows):
        first_of_window = i == 0 or rows[i - 1][0] != row[0] - timedelta(days=1)
        last_of_window = i == len(rows) - 1 or rows[i + 1][0] != row[0] + timedelta(days=1)
        if row[3] == 1 or row[0].day == 1 or first_of_window or last_of_window:
            chosen[row[0]] = row
    return [chosen[k] for k in sorted(chosen)]


def block(rows):
    return "\n".join(f"        {g} {y} {m} {d}" for g, y, m, d in rows)


uaq_header, uaq = read("aladhan_UAQ")
math_header, math = read("aladhan_MATHEMATICAL")
tbla_header, tbla = read("icu_islamic-tbla")
_, icu_civil = read("icu_islamic-civil")
_, icu_uaq = read("icu_islamic-umalqura")
for name, rows in (("Aladhan UAQ", uaq), ("Aladhan MATHEMATICAL", math), ("ICU islamic-tbla", tbla)):
    check_chain(name, rows)
if icu_civil != math:
    raise SystemExit("ICU's islamic-civil and Aladhan's MATHEMATICAL differ: the civil count has no two agreeing witnesses")
confirmed = lambda rows: [r for r in rows if 1420 <= r[1] <= 1450]
if confirmed(icu_uaq) != confirmed(uaq):
    raise SystemExit("ICU's islamic-umalqura and Aladhan's UAQ differ inside 1420 to 1450 AH")
print("ICU agrees with Aladhan on the civil count (all days) and on Umm al-Qura (1420 to 1450 AH)")
uaq_picked, math_picked, tbla_picked = pick(uaq), pick(math), pick(tbla)
target.write_text(f'''package com.example.quran.core.calendar.count

/**
 * Gregorian days and the Hijri days that independent witnesses give them, kept as numbers only (a date and a date) so the tests have a witness for `core/calendar`.
 * Made by `Code/Development/Calendar_Check` (fetch_aladhan_hijri.py and icu_hijri.js, then make_fixture.py); it is a test reference of the developer's machine, never part of the app.
 * Each line is `yyyy-mm-dd hijriYear hijriMonth hijriDay`. Every day of the windows was read and checked to follow the day before, and only the first day of each Hijri month, the
 * first day of each Gregorian month and the ends of each window are kept: the days between follow by counting.
 *
 * Umm al-Qura: {uaq_header[2:].strip()}, {len(uaq)} days read, {len(uaq_picked)} kept (ICU's islamic-umalqura gives the same for every day of 1420 to 1450 AH).
 * Civil tabular, Aladhan's MATHEMATICAL: {math_header[2:].strip()}, {len(math)} days read, {len(math_picked)} kept (ICU's islamic-civil gives the same on every day).
 * Astronomical tabular, ICU's islamic-tbla: {tbla_header[2:].strip()}, {len(tbla)} days read, {len(tbla_picked)} kept (Aladhan has no such count).
 */
internal object HijriWitnessFixture {{
    val ummAlQura: String = """
{block(uaq_picked)}
    """.trimIndent()

    val tabularCivil: String = """
{block(math_picked)}
    """.trimIndent()

    val tabularAstronomical: String = """
{block(tbla_picked)}
    """.trimIndent()
}}
''')
print("wrote", target, len(uaq_picked), len(math_picked), len(tbla_picked))
