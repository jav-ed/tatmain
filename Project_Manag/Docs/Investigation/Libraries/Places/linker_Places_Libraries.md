# Place libraries and place data

*Asked by the owner on 2026-10-11 (city list or GPS, or both; the world is big; no API of ours). Searched the same day by the agent itself (no sub-agents) with `gh api` (the plain `gh search repos` gave empty answers for several words), the klibs.io pages and the readme and source of each candidate. The decision is in [Where the places come from](../../../Azan/Prayer_Times/place_Sources.md) and [How places are named](../../../Decisions/place_Names.md).*

## The answer

| Question | Answer |
| --- | --- |
| Is there a library for "where is the phone"? | **Yes, several, and we do not add one.** The best, Compass, is good, but for one reading on a tap it adds the exact-location permission to our manifest and about five modules. Our own code is 81 lines on Android and 99 on iOS (`AndroidPlaceLocator`, `IosPlaceLocator`) behind a 65-line interface file, with the coarse permission only (the owner's privacy rule: never the exact place). |
| Is there data for the cities of the world we may use in the app? | **Yes: GeoNames `cities15000`** (Creative Commons Attribution 4.0): 34,159 rows with the name, country, point and time zone, rebuilt daily, 3.4 MB zipped. We turn it into one text file of 0.58 MB deflated. |
| A second data source? | Natural Earth's populated places (public domain, 652 KB zipped) is **older (last changed 2022-05-13) and a quarter of the size**; kept as a witness for later. |
| Could the cities be a download after the reader chooses a country? | Not from GeoNames in the shape we need, see [Where the places come from](../../../Azan/Prayer_Times/place_Sources.md#the-answer-in-one-table). |

## Location libraries (read 2026-10-11)

| Library | Licence, state | What it does | Why not |
| --- | --- | --- | --- |
| **Compass** (`jordond/compass`, 455 stars, 4.0.1 released 2026-10-02, pushed 2026-10-08) | MIT, active, 0 dependents on klibs.io | geolocation with permission handling, geocoding, autocomplete; since 4.0 no Google Play Services on Android (built-in `LocationManager`, the fused provider is an extra module) | The mobile module's manifest declares **`ACCESS_COARSE_LOCATION` and `ACCESS_FINE_LOCATION`**, so our app would ask the store for the exact place we promise never to read; it brings `compass-core`, `-permissions`, `-permissions-mobile`, `-geolocation` and kermit; its geocoding and autocomplete (online services) are not wanted. Used as a **witness**: its iOS delegate pattern (one manager for a one-shot request, delegate on the main thread) is what our `IosPlaceLocator` does too. |
| **moko-geo** (`icerockdev/moko-geo`, 243 stars) | Apache-2.0, last push 2025-08-29 | geolocation for Android and iOS | Last push 13 months before the reading, and it is a bigger kit (controllers, tracking) than one reading on a tap needs. Its code was not read in depth. |
| **klocation** (`addhen/klocation`) | v1.0.0 of 2024-08-31 (the latest release) | small location library | Its latest release is two years old; not read in depth. |
| GeoQibla, KMP "Prayer-Times", Anchor and other repos that turned up | various; GeoQibla has no clear licence | prayer or background location apps | Not a place library (qibla and times we have), or background location, which we refuse. |

## Place data

| Source | Licence | Size and age | Fit |
| --- | --- | --- | --- |
| **GeoNames `cities15000.zip`** | CC BY 4.0 (credit and a note of changes) | 3.4 MB zipped, rebuilt daily, 34,159 rows, newest record 2026-10-11 | **used**. The data are our own copy inside the app, taken once and recorded (date, sha256) in the head of the file. |
| GeoNames `cities5000/1000/500` | CC BY 4.0 | 5.7 / 11.1 / 13.9 MB zipped | the same shape for a bigger list, measured if readers miss towns |
| GeoNames per-country files | CC BY 4.0 | 1.2 to 71.1 MB each, every feature of the country | wrong shape for a city list |
| Natural Earth populated places (simple) | public domain | 652 KB, last changed 2022-05-13 | older, fewer places; a witness |
| The time zone database's `zone.tab` | public domain | 418 areas | what we had first; too few cities |

## What GeoNames data cost us to keep clean

Three places in the Al-Quds area appear as separate entries (West Jerusalem, East Jerusalem, Old City) and GeoNames lists Makkah and Madinah at points that are not the Kaaba and Al-Masjid an-Nabawi: all five are left out and ours are added by hand. Nine pairs of the same name close to each other (GeoNames has some twice) are merged. Country names come from the time zone database's ISO list, which writes some long ("Korea (South)"): a table gives those shorter names (South Korea, DR Congo, United Kingdom and so on). The rest is as the source writes it. See [How places are named](../../../Decisions/place_Names.md).

## Tasks of this folder

- [x] Search GitHub and klibs.io for location libraries, read the manifest and dependencies of the best one (2026-10-11).
- [x] Measure the GeoNames files and Natural Earth (2026-10-11).
- [ ] If the owner later wants **nearby places by name** (reverse geocoding: "you are in Cairo"), the data is already in the list: the nearest city of the 34,000 by distance, no service needed. A task for when the page shows the device's place by city name.
- [ ] Read the licence of GeoNames' **alternate names** file for the Arabic names of cities before an Arabic interface uses them.
