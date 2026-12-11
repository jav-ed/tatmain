# Decision: how places are named

**Status (2026-10-11):** the owner's rule, built into the city list script and held by tests. It is about **places only**: the city list and the place page. It never touches the Quran or a translation (see [Quran text boundary](quran_Text_Boundary.md), which stays absolute).

## The rule (owner, 2026-10-11)

1. **The app does not accept Israel as a state: what the source codes as Israel is listed as Palestine.** A reader who looks at a city there sees "Palestine" as the country.
2. **Jerusalem is Al-Quds.** The place is shown as **Al-Quds**. A reader who types "Jerusalem" (or Quds, Kuds, Al Quds, Al-Kuds, Yerushalayim) finds it, and the name Jerusalem is never shown: the search words are for finding, not for display.
3. West Jerusalem, East Jerusalem and Old City are the same city as Al-Quds, so they are left out as separate entries (one place, one entry).
4. Everything else is as the source writes it, plain ASCII, with a short table of country names that read better (DR Congo, United Kingdom, Kosovo and so on).

## Where a surah was revealed (owner, 2026-12-11)

The app writes **Makkah** and **Madinah** for the place of revelation, everywhere it shows it (the reader's header and top bar, the surah facts, [Go to a surah](../Design/Navigation/surah_Sheet.md)), not "Meccan" and "Medinan". The words are ours (`RevelationPlace.placeName`); the Tanzil metadata keeps its own `Meccan` and `Medinan` and is never changed.

## How it is done

- **One table**, `Code/Development/Places/place_Names.tsv`: `country` lines move a country code (IL to PS), `name` lines give a place its shown name and search words (by GeoNames id), `drop` lines leave a place out (by id, with the name the source gives, so a table that is out of date stops the script), `countryname` lines give a country the name we show.
- **The script** `Code/Development/Places/make_cities.py` applies the table and then **stops with an error if "israel" or "jerusalem" is in any shown name or country**, so a new place name from a future source cannot slip through. Its output head says that the naming was applied (CC BY asks for a note that the data were changed).
- **The test** `CityListFileTest` checks the file that goes into the app: no shown field says Israel or Jerusalem, Al-Quds is in Palestine and is found by "jerusalem", a search for "israel" finds nothing, and Haifa is listed under Palestine.
- Makkah and Madinah are added by hand at the exact points of the Kaaba and Al-Masjid an-Nabawi, and GeoNames' own two entries are dropped (one place, one entry).

## What it means for a new source

A future list (a bigger one, another provider, an update of the same file) goes through the same table: add a `name`, `country` or `drop` line for what the source calls differently, run the script, and it says what it could not decide. The table is the one place where the owner's naming is kept, so it can grow (more renames, more countries) without touching code.

## Not covered, on purpose

- **The Arabic interface** may show Arabic names for places later. That is decided with the Arabic interface and follows the same rule.
- **The time zone id** stays `Asia/Jerusalem` inside the app because it is the name the phones' time zone database uses; it is never shown to the reader in a result row (the UTC offset is shown instead) and only appears in the typed time zone field when the reader types it or picks it from the zone suggestions. If the owner wants even that hidden, the field would offer the offset or the nearest named place only: an open question, not a bug.
- **Other disputed places** (Western Sahara, Kashmir, Crimea and so on) are as GeoNames lists them. The owner may add lines to the table at any time.
