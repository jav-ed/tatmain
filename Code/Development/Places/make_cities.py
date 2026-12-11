#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = []
# ///
"""Make the city list of the prayer times page from the GeoNames file cities15000.zip, and say what it cost.

  uv run Code/Development/Places/make_cities.py PATH/cities15000.zip --fetched 2026-10-11

The zip is the only input that is not ours: GeoNames (https://www.geonames.org, Creative Commons Attribution 4.0), the file from
https://download.geonames.org/export/dump/cities15000.zip, all places with more than 15,000 people and every capital. It is read in place (never unpacked, never run) and the
reader of the app never fetches it: the list is made here, once, and goes into the app as one text file (shared/src/commonMain/composeResources/files/places/cities.tsv).
Only these things are kept: the plain (ASCII) name, the country, the point to three decimals (about 110 m, the times differ by less than a second) and the time zone.
The time zone is checked against the zone database of this machine, a name it does not know stops the script, because the app could not show a time for it.

The naming of places (Code/Development/Places/place_Names.tsv) is applied on the way: what GeoNames codes Israel is listed as Palestine, Jerusalem is Al-Quds, and a place that is
the same city as another is left out. The rest is as GeoNames has it. CC BY asks for the credit and for a note that we changed the data, both are on the credits page and in the head
of the file this script writes. The Quran and its translations are never touched by this, it is only about places.
"""
import argparse
import hashlib
import sys
import zipfile
import zlib
import zoneinfo
from pathlib import Path

REPO = Path(__file__).resolve().parents[3]
NAMES = Path(__file__).with_name("place_Names.tsv")
ISO3166 = Path("/usr/share/zoneinfo/iso3166.tab")
OUT = REPO / "shared/src/commonMain/composeResources/files/places/cities.tsv"
MEMBER = "cities15000.txt"
FIELDS = 19
# Two rows with the same name and country closer than this are one place (GeoNames has some twice, like Binyamina-Giv'at Ada).
SAME_PLACE_DEGREES = 0.05


def fail(message):
    sys.exit(f"make_cities.py: {message}")


def read_naming():
    """The four kinds of line of place_Names.tsv."""
    country_map, country_names, renames, drops = {}, {}, {}, {}
    for number, line in enumerate(NAMES.read_text(encoding="utf-8").splitlines(), 1):
        if not line.strip() or line.startswith("#"):
            continue
        parts = line.split("\t")
        kind = parts[0]
        if kind == "country" and len(parts) >= 3:
            country_map[parts[1]] = parts[2]
        elif kind == "countryname" and len(parts) >= 3:
            country_names[parts[1]] = parts[2]
        elif kind == "name" and len(parts) >= 4:
            renames[parts[1]] = (parts[2], [a for a in parts[3].split(",") if a])
        elif kind == "drop" and len(parts) >= 3:
            drops[parts[1]] = parts[2]
        else:
            fail(f"{NAMES.name} line {number} is not a country, countryname, name or drop line with its columns: {line!r}")
    return country_map, country_names, renames, drops


def read_iso_names():
    names = {}
    for line in ISO3166.read_text(encoding="utf-8").splitlines():
        if line and not line.startswith("#"):
            code, name = line.split("\t")
            names[code] = name
    return names


def trimmed(value):
    """A coordinate with at most three decimals and no trailing zeros ("51.508", "-0.125", "12")."""
    text = f"{value:.3f}".rstrip("0").rstrip(".")
    return "0" if text in ("-0", "") else text


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("zip", type=Path, help="the downloaded cities15000.zip")
    parser.add_argument("--fetched", required=True, help="the day the zip was fetched, like 2026-10-11, written into the head of the file")
    args = parser.parse_args()

    raw_zip = args.zip.read_bytes()
    sha = hashlib.sha256(raw_zip).hexdigest()
    with zipfile.ZipFile(args.zip) as archive:
        if archive.namelist() != [MEMBER]:
            fail(f"{args.zip} holds {archive.namelist()}, expected exactly [{MEMBER!r}]")
        records = [line.split("\t") for line in archive.read(MEMBER).decode("utf-8").splitlines()]
    for record in records:
        if len(record) != FIELDS:
            fail(f"a row of {MEMBER} has {len(record)} fields, GeoNames documents {FIELDS}: {record[:3]}")

    country_map, country_names, renames, drops = read_naming()
    by_id = {r[0]: r for r in records}
    # Every id the naming file names must be in the data and be the place it says, or the table is out of date.
    for geonameid, name in drops.items():
        if geonameid not in by_id:
            fail(f"place_Names.tsv drops {geonameid} ({name}) but the file has no such place")
        if by_id[geonameid][2] != name:
            fail(f"place_Names.tsv drops {geonameid} as {name!r} but GeoNames calls it {by_id[geonameid][2]!r}")
    for geonameid in renames:
        if geonameid not in by_id:
            fail(f"place_Names.tsv renames {geonameid} but the file has no such place")

    known_zones = zoneinfo.available_timezones()
    iso_names = read_iso_names()
    kept = []
    for r in records:
        geonameid, ascii_name, lat, lon, code, population, zone = r[0], r[2], float(r[4]), float(r[5]), r[8], int(r[14] or 0), r[17]
        if geonameid in drops:
            continue
        shown, aliases = renames.get(geonameid, (ascii_name.replace("`", "'").strip(), []))
        code = country_map.get(code, code)
        if not shown or any(c in shown for c in "\t|\n"):
            fail(f"place {geonameid} has the name {shown!r}, which is empty or has a tab, a bar or a line break")
        if zone not in known_zones:
            fail(f"place {geonameid} ({shown}) has the time zone {zone!r}, which the zone database of this machine does not know")
        kept.append((population, geonameid, shown, code, lat, lon, zone, aliases))

    # Biggest first: the order of the list is the order of the search results inside one rank.
    kept.sort(key=lambda row: (-row[0], int(row[1])))
    places, seen, merged = [], {}, 0
    for population, geonameid, shown, code, lat, lon, zone, aliases in kept:
        key = (shown.casefold(), code)
        if any(abs(lat - other_lat) < SAME_PLACE_DEGREES and abs(lon - other_lon) < SAME_PLACE_DEGREES for other_lat, other_lon in seen.get(key, [])):
            merged += 1
            continue
        seen.setdefault(key, []).append((lat, lon))
        places.append((shown, code, lat, lon, zone, aliases))

    used = sorted({p[1] for p in places})
    countries = {}
    for code in used:
        name = country_names.get(code) or iso_names.get(code)
        if not name:
            fail(f"the country code {code} has no name: add a countryname line to place_Names.tsv")
        countries[code] = name

    # The rule of the owner, held by the script itself: nothing that is shown may say Israel, and Jerusalem is only a search word of Al-Quds.
    for text in list(countries.values()) + [p[0] for p in places]:
        if "israel" in text.casefold() or "jerusalem" in text.casefold():
            fail(f"{text!r} is in the list: Israel is Palestine and Jerusalem is Al-Quds here, add a rule to place_Names.tsv")

    newest = max(r[18] for r in records)
    lines = [
        "# The cities of the prayer times page, made by Code/Development/Places/make_cities.py. Do not edit by hand.",
        f"# Source: GeoNames, cities15000.zip from https://download.geonames.org/export/dump/ (Creative Commons Attribution 4.0, https://creativecommons.org/licenses/by/4.0/), fetched {args.fetched}, the newest record is of {newest}, sha256 of the zip {sha}.",
        "# Changed by us: only the plain name, the country, the point and the time zone are kept, coordinates are rounded to three decimals, places that are one city are one entry,",
        "# and the naming of Code/Development/Places/place_Names.tsv is applied (Israel is listed as Palestine, Jerusalem as Al-Quds).",
        "# Format: [countries] then lines CODE<TAB>name, [places] then lines name<TAB>CODE<TAB>latitude<TAB>longitude<TAB>time zone<TAB>search words (the last column only where there are some), biggest city first.",
        "[countries]",
        *[f"{code}\t{name}" for code, name in countries.items()],
        "[places]",
        *[f"{n}\t{c}\t{trimmed(la)}\t{trimmed(lo)}\t{z}" + (("\t" + ",".join(a)) if a else "") for n, c, la, lo, z, a in places],
    ]
    text = "\n".join(lines) + "\n"
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(text, encoding="utf-8")
    raw = text.encode("utf-8")
    print(f"wrote {OUT.relative_to(REPO)}")
    print(f"  {len(places)} places in {len(countries)} countries from {len(records)} rows ({len(drops)} left out by name, {merged} merged as the same place)")
    print(f"  {len(raw):,} bytes as text, {len(zlib.compress(raw, 9)):,} bytes deflated (what the APK stores, about)")
    print(f"  renamed: {[renames[i][0] for i in renames]}; country codes moved: {country_map}")


if __name__ == "__main__":
    main()
