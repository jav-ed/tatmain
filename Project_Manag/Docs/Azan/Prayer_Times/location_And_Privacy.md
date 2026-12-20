# Azan: the place and privacy

The times depend on where the reader is: the latitude, the longitude and the time zone. The owner's rule is that privacy comes first: **the app sends the place nowhere**, the app needs no internet to compute a time, and the Privacy page says so in the owner's natural voice before the first line of code reads a place. The phone's own backup or transfer can include private app data when the reader allows it, under the existing [system-backup decision](../../Decisions/local_Database.md); saved places are excluded from the app's manual export.

The reader chooses the place. The [starting calculation method](calculation_Methods.md#first-use) is independent of it. Search works without permission and only tapping a result selects a city.

The [Qibla finder](qibla.md) can check a place once without changing the saved place or the prayer times. Closing the page discards that check.

## How the reader gives the place

| Way | What it needs | Status |
| --- | --- | --- |
| **Typed**: latitude and longitude, and a time zone the phone knows | nothing but the time zone data the platform has (`ZonedClock`: java.util.TimeZone on Android and the desktop, NSTimeZone on iOS); a name the platform does not know is refused with a message, never taken as UTC | **built 2026-10-11** |
| **A city from a list**: search by name or country, the list holds the name, the country, the coordinates and the time zone id | a list of 34,145 places **inside the app** (GeoNames, CC BY 4.0, made by `Code/Development/Places/make_cities.py`, [place sources](place_Sources.md)); a search is a pass over it on the phone | **built 2026-10-11** |
| **The device's place** ("Use my place"): one reading when the reader taps, never in the background | the **approximate** location permission only (`ACCESS_COARSE_LOCATION`; never the exact one, tested), asked by the phone when the reader taps, with the reason said first on the Privacy page; the place is kept to two decimals (about a kilometre), named "My place", with the time zone the phone is set to; a failed reading says why and keeps nothing | **built 2026-10-11** on Android and iOS, compiled and tested by answers, **not yet run on a phone** ([on the phone](../../../Live_Working/Owner_Checks/on_The_Phone.md)) |
| **Several saved places**: home, work, a city on a journey; the page shows the one chosen | the private SQLite place records ([Saved prayer places](../../Decisions/saved_Prayer_Places.md)) | **built 2026-10-25**: choose, rename and delete; each place keeps its own minute adjustments |

The time zone is part of the place, not a guess from the phone's clock: a reader looking at the times of another city sees that city's local time and says so ("in Makkah").

## The city list

**The list (built 2026-10-11).** Every place of more than 15,000 people and every capital, from GeoNames (geonames.org, Creative Commons Attribution 4.0: credit and a note that we changed the data, both on the credits page and in the head of the file). Each entry keeps the plain name, the country, the point to three decimals and the time zone. 34,145 places in 243 countries, 1.45 MB as text and 0.58 MB deflated. Makkah (the Kaaba) and Madinah (Al-Masjid an-Nabawi) are in front by hand. Israel is listed as Palestine and Jerusalem is Al-Quds, by the owner's rule ([How places are named](../../Decisions/place_Names.md)). The list is **inside the app and is never fetched**: why no per-country download and no service of ours, with the measured sizes, is in [Where the places come from](place_Sources.md).

A place whose time zone the phone's system does not know (an older phone, a newer zone) is shown with the reason and cannot be chosen, so the page never computes a time for a zone it cannot read; the reader can use "Use my place" or type the coordinates instead.

Nothing is taken from a map service: no request leaves the phone to find a city.

## What the Privacy page says

Written first, tested like the rest of the page: the place is used only on the phone to compute the times; it is not sent anywhere and is not kept anywhere but the reader's own data; the device's place is read once and only when asked, as the approximate place only; the adhan alarms are set by the phone's own clock; and the reader can delete the saved places. The words are in the [natural voice](../../Brand/natural_Voice.md), with inshallah where a "will" stands.

## Open

- Whether the first release keeps the device's place on: it is built with the approximate permission only, and the owner may switch it off ([to decide](../../../Live_Working/Owner_Checks/to_Decide.md)).
- The rest of the place side (a time zone suggestion for typed coordinates, region names and Arabic names) is in the tasks of [Where the places come from](place_Sources.md).
