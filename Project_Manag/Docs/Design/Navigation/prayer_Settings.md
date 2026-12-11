# Prayer settings

*The "Method and place" comparison for N11. **The original is kept.** The owner preferred it to the implemented C/B mix (2026-10-25), so that mix is not in the app. The settings and calculation contracts are in [Azan](../../Azan/screens.md).*

## Compared and chosen

The original gives every setting the same weight. The clock sits after six minute steppers and the longer explanations, so a frequent choice takes several screens to reach. The place and method are quiet rows among those controls.

| Option | Composition | Decision |
| --- | --- | --- |
| A: timetable | The six calculated times first, then setup and choice summaries | Useful feedback, but repeats the prayer page and moves the controls further down. |
| B: open groups | Plain place and method rows, visible Asr and clock controls, refinements below | Easy to change the daily choices; the setup still lacks a clear focal point. |
| C: setup summary | Place and method together on the deep card, daily choices and named refinement summaries | Strongest first view. Keeping Asr closed adds a tap without enough benefit. |

**Tried and rejected: C's setup card with B's open Asr and clock controls.** It grouped three refinements behind their current-value summaries. The owner said the original looked better. Do not treat its deep setup card or closed refinements as an approved pattern.

## Where the code is

`feature/prayer/settings/PrayerSettingsScreen.kt` is the page owner, with its place and method editors as siblings.

## AI concepts, waiting for the owner

The owner asked to try AI images, using the original page as the reference, before deciding whether any further change is worth doing.

| AI option | Direction |
| --- | --- |
| A | Closest to the original, with typography and spacing refinements. |
| B | Place and method lightly grouped, with stronger selected rows. |
| C | More serif type and an editorial hierarchy, without the deep green card. |

These are generated concepts, not screenshots of a working app, and none is approved. A chosen direction would still need accurate controls, copy, responsive layout and accessibility in native code.
