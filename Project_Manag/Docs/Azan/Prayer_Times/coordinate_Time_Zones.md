# Time-zone suggestions for coordinates

**Parked, 2026-10-26:** the owner questioned the value of this convenience and prioritized listening to different reciters and multiple adhan voices. It is not shipped. The partial implementation is preserved in Git stash `df61c42` (`Paused coordinate helper for listening priority`); the working application keeps the original Place screen. Its Android/desktop/regression-source compilation and APK passed in 3m 16s, but its first headless acceptance check failed to find the asynchronous result. That is unresolved, not passing proof. Reconsider need before resuming.

The original scope below records a possible Z7 convenience: typed coordinates can use the nearest city in the existing bundled list to suggest a named time zone. This is not a time-zone boundary database: a nearby city can be across a border, and a remote point can be far from every listed city.

## Behavior and boundaries

The screen keeps the entered zone until the reader explicitly taps **Use suggested time zone**. It shows the suggested zone, the nearest listed city's name/country, an approximate distance and a warning to check the zone. A changed or invalid coordinate pair hides the old result immediately. Lookup waits briefly after typing and runs away from the UI thread; cancelling an obsolete lookup cannot publish its result.

The nearest city is selected geographically, including across the date line and near the poles. Ties keep the list's order. If the device does not know that city's zone, the screen explains why it cannot apply it; it does not silently choose a more distant city or another zone. Manual entry remains available. The lookup uses no network, location permission, new asset or storage format. Saving uses the existing saved-place path and keeps the exact entered coordinates with the chosen zone.

Distance is an approximate great-circle distance on a sphere of radius 6,371 km ([NASA Earth fact sheet](https://nssdc.gsfc.nasa.gov/planetary/factsheet/earthfact.html), checked 2026-10-26). It is a distance to a listed city, never confidence in a time-zone boundary.

## Structure

Before: `core/prayer/place/PlaceIndex.kt` owns bundled city search; `feature/prayer/place/PrayerPlaceScreen.kt` owns manual input, with validation in `PlaceInput.kt`.

After, preserving those owners:

```text
core/prayer/place/
  PlaceIndex.kt                 # existing list and name search
  NearestPlace.kt               # geographic nearest-city lookup and distance
feature/prayer/place/
  PlaceInput.kt                 # one validated coordinate parser for save and suggestion
  CoordinateZoneSuggestion.kt   # asynchronous suggestion and explicit acceptance
  PrayerPlaceScreen.kt          # existing fields and save path
```

Core has no UI dependency. The screen composes the new feature-local control rather than growing another calculation in the page. These are new responsibilities, not file moves; no refactor of unrelated reader or prayer code is needed. Regression sources mirror the core package.

## Visual baseline and proof plan

The current shared app was captured at 375 × 667 logical points, normal text, Light. The Place form rates **8/10**: clear labels, readable values and familiar controls. Preserve its design under the owner's rule, using existing text/button tokens for the addition. Blank/invalid input should retain the incumbent layout.

Proof covers geographic edge cases, explicit acceptance, a manually retained zone, changed/invalid coordinates, saved-place reload, 375-point normal and 2× mirrored Dark, and a wide window. Regression execution remains paused; source compilation and headless walkthroughs are allowed. Native keyboard, rotation/process restoration, screen-reader behavior and device performance remain separate phone checks; Linux cannot verify iOS.
