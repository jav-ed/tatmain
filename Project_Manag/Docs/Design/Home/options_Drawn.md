# Home: the options drawn (H1)

*What was weighed for the home, what is weak about each option and what was kept. The idea and what is still open are in [Home](linker_Home.md).*

## The looks (the home itself)

| | Look | Verdict |
| --- | --- | --- |
| A | **Dusk dunes**, dark: a gold crescent over layered dunes, the date in serif | Beautiful and easy to read, but layered dunes are a stock wallpaper trope, and it is dark only. Good as the scene, not as the whole idea. |
| B | **Olive morning**, light: olive branches and a pale sun | Gentle, but the branches fight the text for room, and it only works in Light. The weakest of the six. |
| C | **Arch window**: an arch like a niche framing a small scene | The strongest identity, and the riskiest. It decorates quickly, a niche is a place of prayer (use it as geometry, never as a copy of one), and a frame costs the calm. Keep as a later option. |
| D | **Moon of the month**: the phase of the moon follows the Hijri day, the Hijri date large | A real idea that changes by itself every day. Weak point: the Hijri count of the calendar can be a day away from the real moon, so a thin crescent on day 1 reads like a claim of sighting. It must be decoration and say so in the settings, or follow the real moon and stay unlinked from the date. |
| E | **Quiet typography**: a greeting, the date, two faint gold arcs | The calmest, no licence, no art to keep. It is not the "beautiful image" the owner described. Keep it as the calm state (reduced motion, a reader who turns the scene off). |
| F | **Five skies by prayer time**: the same dunes under the sky of Fajr, Dhuhr, Asr, Maghrib and Isha | Not a look but a mechanism, and the one that answers "the image changes over time". One set of art, five skies, and it tells the hour without a word. Costs: the text colour has to flip between the bright and the dark skies, and with no place chosen there are no prayer times, so it needs an explicit state (a neutral sky and a calm line to choose a place), not a silent guess. |

**Photographs or our own drawn scenes.** Photographs need a licence for each and weigh more; a scene drawn in code is free, a few kilobytes, can move, and takes the sky from the prayer times. Our own scene came first, a photographic desert of six AI-made images was a choice in the settings for a while, and the owner took it out (2026-11-02) for the drawn scenes, which follow the hour without a step ([Backdrop layers](backdrop_Layers.md)). How optional pictures are delivered follows the [asset delivery decision](../../Decisions/asset_Delivery.md) and the [package measurements](../../Setup/asset_Hosting.md).

## The overviews (what a slide shows)

| Overview | Verdict |
| --- | --- |
| **Prayer times** (up): the next prayer large with its time and the time left, the arc of the day with the sun marker, the five times | Strong, and live. It is the short form of the real page and a tap opens the page. States needed: no place chosen, a day without times (polar), the rule note. |
| **Quran** (right): a continue-reading card with a thin progress line, a row for all surahs, a row to go to a place, recent places | The most wanted thing on a Quran app. Only names and numbers, never an ayah. The two rows are the doorway again and could be one search field. |
| **Today** (a left candidate): a reading-goal ring "3 of 5", counts of saved ayat, notes, collections | Weak. A goal ring is a streak mechanic, which presses the reader (against the calm of [Navigation](../Navigation/linker_Navigation.md)), the goal does not exist yet, and the counts are filler. Dropped. |
| **Calendar** (a candidate for left): the Hijri month in serif, the month grid, today circled, the next day that matters | Built already ([Calendar screens](../../Calendar/screens.md)), Hijri first as everywhere, no new feature needed. Chosen for the left. |
| **All features** (down or from a control): the current main menu | The page that stays as it is, reached from the home. |

## The slide

The owner's sentence has two readings:

1. **The finger goes where you said** (slide up: prayer; slide right: the Quran). The page moves with the finger, so prayer rises from below, the Quran comes in from the left, the left one from the right, and all features come down from the top.
2. **The page lives where you said** (prayer is above, the Quran to the right). Then the finger goes the other way: down for prayer, left for the Quran, and slide up would open all features.

Reading 1 matches the words used, so it is the one built, with the direction table held in one place in the code so the other reading is a one-line change.

**Where a slide can start.** In gesture navigation the system takes a strip along the left and right edges (Back), the top (the notification shade) and the bottom (home and recents). The width of the Back strip is the reader's own setting, so no fixed number is safe. A slide that starts in those strips never reaches the app. So the home keeps a margin of the width of those strips, the pager takes slides that start inside it, and both navigation modes (gestures and three buttons) are tried on the emulator. The directions stay physical for right to left ([Home](linker_Home.md), H6).

## The hint that there is more

| Hint | Verdict |
| --- | --- |
| **Quiet arrows**: faint chevrons at each edge | The calmest. Permanent arrows look like a game. Fine for two seconds after opening, then fading. |
| **Peek**: a sliver of the next page at the edge | The one that says what is there. A card always at the bottom hides the picture, and the slivers at the sides are too thin to read and look like a glitch. At the bottom only it is the home's one info line (the next prayer), which makes it earn its place. |
| **Words at the edges**: small words that fade after a few seconds | Clear, but four words around a picture read like a compass, they are busy for a minimal home, and the turned words are harder to read. Weak. |
| **Shown once**: a bubble and a finger the first time, then nothing | No clutter, but a hint seen once is forgotten, so it is never the only way. Right as the first-run layer. |

What the home shows now is in [Home arrows](home_Arrows.md).

## The control for all features

| Control | Verdict |
| --- | --- |
| **Corner button** (top right) | Calm, always there, conventional, no system strip near it. A grid glyph is generic, so it has its name for a screen reader and the first-run hint points at it. Thumb reach is poor on large phones, hence a second way. |
| **Bottom pill** | Easy to reach, but it sits where the prayer sheet rises, next to the home gesture strip, and it takes the best part of the picture. Dropped. |
| **Pull-down sheet** | Good as a shortcut, never the only way: it starts near the notification shade and is easy to confuse with it. |
| **Hold anywhere** | Invisible, nobody finds it, and it needs an alternative for a screen reader. Dropped. |

## What was chosen (the mixture)

- **Scene:** our own drawn dunes, the sky by the five prayer times (F over A), the moon of D only in the night skies and kept apart from the calendar day. E is the state for reduced motion.
- **Directions (reading 1):** up prayer times, right the Quran (the finger goes right and the Quran comes in from the left), left the calendar, down all features. Chains stay off.
- **Hints:** the next prayer as the one line at the bottom (the peek, since 2026-11-06 a ring in two tiers that stands on the arrows of the slide up); the marks at the edges and the teaching are in [Home arrows](home_Arrows.md).
- **Control:** the corner button, and a slide down brings all features.
