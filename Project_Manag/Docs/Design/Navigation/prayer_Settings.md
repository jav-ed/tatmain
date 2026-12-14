# Prayer settings

**Method and place** opens from the timetable or the [Settings index](settings_Pages.md#finding-a-setting). Keep the original open place and method rows. The clock comes next so changing between 12 and 24 hours takes one tap. Both Asr choices remain visible.

Time adjustments, Imsak and the two rules for high latitudes show their current values. Expanding one reveals its controls in place, with a rotating arrow. The reader can compare sections without closing the previous one. An adjustment belongs to the saved place and uses its own minutes. See [prayer times](../../Azan/screens.md) for calculation and location choices.

## Compared and chosen

The original gives every setting the same weight. The clock sits after six minute steppers and the longer explanations, so a frequent choice takes several screens to reach. The place and method are quiet rows among those controls.

| Option | Composition | Decision |
| --- | --- | --- |
| A: timetable | The six calculated times first, then setup and choice summaries | Useful feedback, but repeats the prayer page and moves the controls further down. |
| B: open groups | Plain place and method rows, visible Asr and clock controls, refinements below | Easy to change the daily choices; the setup still lacks a clear focal point. |
| C: setup summary | Place and method together on the deep card, daily choices and named refinement summaries | Strongest first view. Keeping Asr closed adds a tap without enough benefit. |

The owner preferred the original to the deep setup card in the earlier comparison (2026-10-25). Keep the flat rows and direct access to Asr. The current refinement puts only the less frequent controls behind a summary to avoid a long trip past the six minute steppers.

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
