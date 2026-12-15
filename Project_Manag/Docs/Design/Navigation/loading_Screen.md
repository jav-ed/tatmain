# The loading screen (N11, 2026-10-22)

*The first thing a reader sees: the screen while the Quran is read, and the way it gives way to the app. The versions drawn, the direction and what to know when building ([Navigation N11](linker_Navigation.md)).*

## The Android launch window

Android draws the launch window before Compose starts. The application defaults to the [water drop](../../Brand/app_Name.md#the-icon). The active launcher alias supplies its own icon, including Classic. Keep the system splash tied to these resources. A separate splash drawable would drift from the launcher. Opening from a link or notification targets the main activity directly.

On Android 12 and later, `MainActivity.matchLaunchThemeTo` reports the loaded [theme choice](../../../../shared/src/commonMain/kotlin/com/example/quran/core/settings/ThemeChoice.kt) to [Android’s per-app night mode](https://developer.android.com/develop/ui/views/theming/darktheme). Android can then choose `Theme.Tatmain` from `values` or `values-night` before Compose opens. Follow the phone clears the explicit override. The saved choice stays in the existing settings store. Screen-specific bar contrast is independent.

Until the app first reports the mode, and on older Android versions, the system launch window follows the device. Keep the loading fade opaque and let normal font verification run under the loading screen. Only a confirmed missing font needs the recovery page.

For a regression check, use a light emulator with Always dark selected. Restart the app and watch the first frames before the book appears. Switch back to Follow the phone and check both system modes. Changing the mode should keep the active page open.

## Versions drawn

Three versions, light and Night, with the real palettes (the word is Latin letters, because the Quran is not loaded yet and the Arabic is never typed).

| Version | What it is | Verdict |
| --- | --- | --- |
| A. Before | The word at page-title size in the exact middle of the screen, the sentence under it from the first frame | Complete. The sentence is noise when the wait is short (a load of a second shows a sentence nobody has the time to read), the word is small for the only thing on the screen, and the splash is dressed with the defaults, so a reader who chose Dark, Night or Black sees a bright page at every start. |
| B. Only the word | The word larger, with the light crossing it, and nothing else; the sentence fades in under it when the wait lasts longer than 1.5 s | Calm: most starts show one gold word. The sentence is there for the slow start. **Chosen.** |
| C. The rosette first | The six-petal rosette outline above the word, the sentence late | The rosette is the scene of work that has a size (the install sheet). Here it is a scene for a wait of a second. Kept for the install. |

**Direction: B.** The rules that came out of it: **a wait that is usually short says nothing until it is not short**, **the first screen is dressed in the reader's own theme and never flashes the wrong one**, and **a screen gives way to the next with a fade, at once when less motion is asked for**. The gold word on the paper is large text, which needs 3: it measures 3.35 in Light, 9.32 in Night and 8.76 in Dark.

## Gotchas

- **The splash is dressed from the saved choices.** `AppState.Loading` carries the reader's `ReadingSettings` once they are read, and `App.kt` dresses the splash with them; until then it follows the system.
- **A coroutine `delay` in a `LaunchedEffect` follows the hand-driven clock of the driver:** the sentence is not in the picture after `wait: 700` and is in it after `wait: 2200`.
- **A smart cast does not work on a state that is read through `by`:** `state as? AppState.Ready` on the delegated property fails to compile until the value is copied into a local first.
