# Azan: where the places come from

*Written on 2026-10-11 after the owner's questions: GPS, a city list, or both? Is the whole world too much to put in the app? Can the reader choose a country and the cities come in the background? And: no API of ours, whatever comes must come from the reader's side. The numbers below were measured that day, the sources are named, and where a number is an estimate it says so.*

## The answer in one table

| Question | Answer |
| --- | --- |
| GPS, a city list, or both? | **Both, and the typed coordinates stay.** "Use my place" is the exact way and needs no data. The list is for the reader who does not want to share the place, for the desktop, and for looking at another city (Makkah, a family abroad). |
| Is the whole world too big for the app? | **No: the cities are small, the maps are what is big.** We keep four things of a place (name, country, point, time zone). All 34,145 places of more than 15,000 people and every capital are **1.45 MB as text, 0.58 MB at the best deflate level and 0.68 MB as the debug APK stores it** (measured in the built APK of 2026-10-11, 25.5 MB in all, so the list is 2.7 percent of it). |
| Choose a country and download its cities in the background: possible? | **Possible, but it does not fit our rules and it is not needed.** (1) GeoNames' per-country files hold every feature of the country, not only cities: the United States is 71 MB, Indonesia 10 MB, Germany 7.5 MB, Pakistan 6 MB. The city-only files exist for the whole world only. (2) Every file is rebuilt daily (all of them were rebuilt on 2026-10-11 between 02:49 and 03:06 GMT), so our rule that a download is held against a pinned SHA-256 cannot hold. (3) Per-country packs of our own would be hosted by us, which is "from us". And a reader who opens the page offline could not pick a city at all. |
| An API? | **None.** The list is a file inside the app, a search is a pass over it on the phone, nothing is sent. The owner's rule from the downloads decision holds: everything is either **provided by us inside the app under a licence that allows it**, or downloaded by the reader straight from the source. This is the first kind. |

## What was measured (2026-10-11)

GeoNames, `download.geonames.org/export/dump/` (Creative Commons Attribution 4.0), sizes from the headers, nothing downloaded for these:

| File | Size | Holds |
| --- | --- | --- |
| `cities15000.zip` | 3.4 MB | places of more than 15,000 people and every capital (the readme says ca 25,000, the file has 34,159 rows) |
| `cities5000.zip` | 5.7 MB | more than 5,000 (readme: ca 50,000) |
| `cities1000.zip` | 11.1 MB | more than 1,000 (readme: ca 130,000) |
| `cities500.zip` | 13.9 MB | more than 500 (readme: ca 185,000) |
| `allCountries.zip` | 422 MB | every feature of the world |
| `US.zip`, `ID.zip`, `DE.zip`, `PK.zip`, `GB.zip`, `TR.zip`, `EG.zip`, `SA.zip` | 71.1, 10.4, 7.5, 6.2, 3.6, 3.6, 1.9, 1.2 MB | every feature of one country |

Natural Earth's populated places (public domain) were looked at as a second source: the simple file is 652 KB and was last changed on 2022-05-13, so it is older and a fifth of the size; GeoNames is the one we use.

**Our list** (made from `cities15000.zip`, fetched 2026-10-11 with the owner's yes, sha256 `f2948e3d98e6ff6897db42d93986b755892a1f11fe39d666c217823bac062dc4`): 34,145 places in 243 countries, 1,445,002 bytes as text, 577,379 bytes deflated. `CityListFileTest` holds it below 2 MB as text and 800 KB deflated, so growing it is a decision made again, not a number raised.

## The options and why

| Option | For | Against | Verdict |
| --- | --- | --- | --- |
| GPS only | exact, no data | the reader who does not want to share the place has nothing; no desktop; cannot look at another city | not alone |
| City list inside the app | works offline at once, no permission, private, simple to test | a village is not in it | **yes** |
| Bigger list inside the app (5,000 / 1,000 / 500 people) | more towns | 2 to 4 times the size for names few readers need; the typed coordinates and GPS cover a village | later, only if readers miss towns, measured then |
| Per-country download from GeoNames | smaller base app | wrong file shape, changes daily, offline first run fails, a new download kind for 0.5 MB | no |
| Per-country packs hosted by us | exact shape | "from us", a server and a manifest to keep | no |
| An online search service | any place | an API, the place leaves the phone | never |
| The zone list of the time zone database (what we had) | no download | 418 areas only, a big city may be missing, odd names | replaced |

## What is built

- **The city list** (`shared/src/commonMain/composeResources/files/places/cities.tsv`), made by `Code/Development/Places/make_cities.py` from the GeoNames zip. It keeps the plain name, the country, the point to three decimals (about 110 m) and the time zone, biggest city first, and changes what [the naming decision](../../Decisions/place_Names.md) says. The head of the file says where it is from and that it was changed (CC BY asks for both); the credits page says the same, with a plain thank you to GeoNames (not an Islamic institution, so no du'a).
- **The search** (`PlaceIndex`): names and search words first, then words of a name, then countries; letters without capitals or accents; the order of the file inside a group. Two places of one name in one country show their point (the Springfields). A place whose time zone the phone's system does not know (an old phone, a new zone) is shown with the reason and cannot be chosen.
- **Use my place** (`PlaceLocator`): one reading when the reader taps, the approximate place only. Android: `LocationManager` with the fused and network sources, `ACCESS_COARSE_LOCATION` only (never the exact one, never the background, `PrivacyClaimTest`). iOS: CoreLocation at a kilometre's accuracy, when in use. The place is kept to two decimals (about a kilometre), named "My place", with the time zone the phone is set to. A reading that fails says why and what to do (`LocateProblem`), and keeps nothing. The desktop has no locator, so it has no button.
- **Why our own code and not a library**: see [Place libraries](../../Investigation/Libraries/Places/linker_Places_Libraries.md). The best one (Compass, MIT) declares the exact-location permission in its manifest and brings five modules and a logger for a single reading.
- **The times are set in the phone's time zone** for "My place". A phone set to another zone than the one it is in (automatic zone switched off) gives times in that zone: the line under the place says the offset (UTC+3) so the reader can see it. A phone without a named zone cannot use the button and says so.

## Open tasks

- [ ] **Use my place on a real phone** (Android first): ask, allow once, deny, deny again, location off. The owner or the agent with the phone, see [on the phone](../../../Live_Working/Owner_Checks/on_The_Phone.md). The code is compiled and its answers are tested, it has not run on a device.
- [ ] **iOS**: the locator and the usage text in `Info.plist` are written and the klib compiles, they have not been built or run (no Mac).
- [ ] **Suggest the time zone for typed coordinates** from the nearest city of the list (a pass over 34,000 points, no data to add), so the reader does not have to know the zone's name.
- [ ] **Names of regions** to tell same-name places apart by state or province (`admin1CodesASCII.txt`, 152 KB, a download that waits for the owner's yes); the point does it for now.
- [ ] **Arabic names of the cities** for the Arabic interface: GeoNames has them in the alternate names, a 205 MB zip (`alternateNamesV2.zip`); probably only for the Arab world and the big cities, decided with the Arabic interface.
- [ ] **A bigger list** only if readers miss towns: measure `cities5000` made the same way first.
- [ ] **Check the merged release manifest** has no `ACCESS_FINE_LOCATION` after a library is added (the test reads our own manifest only).
