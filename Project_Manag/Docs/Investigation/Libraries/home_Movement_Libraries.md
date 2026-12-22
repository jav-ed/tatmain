# Libraries for the movement of the home

*Asked for by the rule to search before building ([Search libraries before building](linker_Libraries.md#how-this-was-done)): the movements of the home picture are clouds, falling leaves, rain, snow, fireflies and a breeze ([backdrop layers](../../Design/Home/backdrop_Layers.md)). Searched on 2026-11-04 with `gh search repos` in Kotlin, one keyword at a time (the search needs every word).*

## Verdict

**None is added. The movements are drawn by our own code** (`core/design/scene/movement/`, about 200 lines in all). Each library does one effect or is made for another toolkit, and what the home needs from a movement is not in any of them: nothing may fall over the date, the sky must turn grey and the sun dim for rain and snow, every color must sit under the light of the hour, and the small clock must stop when the picture is still or the app is hidden.

## What was found

| Candidate | What it is | Why it does not fit |
| --- | --- | --- |
| Skeptick/snowfall-compose (Apache-2.0, 5 stars, updated 2026-08) | A snowfall modifier for Compose Multiplatform | Snow only, 5 stars, and it draws over the whole composable: the fade under the date and the grey sky would have to be built around it anyway |
| Manabu-GT/Aether (Apache-2.0, 2 stars, updated 2026-10) | Rain, snow, clouds and lightning for Jetpack Compose | Android only as far as its page says, 2 stars, lightning we do not want; the weather would still need our date fade and our overcast |
| idapgroup/Snowfall (MIT, 36 stars) | Snowfall animation for Android Compose | Snow only, Android only |
| MatteoBattilana/WeatherView (Apache-2.0, 517 stars) | Weather animations as an Android View | A View, not Compose, and not multiplatform |
| DanielMartinus/Konfetti (ISC, 3,393 stars), vinceglb/ConfettiKit (MIT, 160 stars) | Confetti particle systems | Confetti is not weather: no leaves, no fireflies, no fade under a date |

## Why our own code is small

A movement is a handful of things whose place is a pure function of the time (`position = (seconds * speed + start) % height`), so there is no state to keep and nothing to integrate. The numbers come from a fixed seed ([`Lcg`](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/Lcg.kt)), so the picture is the same on every device. The clock is the one the reader's moving backgrounds already use (`CanvasClock.kt`: at most 30 updates a second, read only in drawing code, no frames while the app is not visible).

## Tasks

- Frame times of the moving pictures on the owner's phone (feature Q13) are still owed before any movement is recommended as a default.
