# The loading screen (N11, 2026-10-22)

*The first thing a reader sees: the screen while the Quran is read, and the way it gives way to the app. The versions drawn, the direction and what to know when building ([Navigation N11](linker_Navigation.md)).*

## The Android launch window

Android draws its own splash before Compose starts, and since Android 12 every app has one. Ours shows the [water drop](../../Brand/app_Name.md#the-icon) on the page of the theme the app will open in, whichever launcher icon the reader chose (Classic included): `splash_drop.xml` is written by `make_icons.py` from the same path as the icon, in the colour `?attr/splashDrop`.

- **The colours are the themes' own.** `splash_themes.xml` (in `values` and `values-night`) has one style per theme (`Splash_<Theme>`) and one per light and dark pair of a reader who follows the phone (`Splash_Follow_<Light>_<Dark>`, light in `values`, dark in `values-night`), each with the theme's paper and ink. `SplashThemesTest` writes them from `AppTheme`; when a theme is added or retuned it fails and leaves the new files in `shared/build/splash_themes/`, to be copied over the old ones. `Splash_Default` is a new install's pair and the parent of `Theme.Tatmain`.
- **The app names the reader's style for the next start.** On Android 13 and later `MainActivity.matchSplashTo` passes it to `splashScreen.setSplashScreenTheme`, which Android keeps; the first start after a change still wears the one before. Android 12 shows `Splash_Default`, and `MainActivity.matchLaunchThemeTo` still sets the per-app night mode, so it picks the light or dark face. A style name missing from the file stops the app with its name. The name is built at run time, which the release build's resource shrinker cannot see: `res/raw/keep_splash.xml` keeps the styles and their colours (without it the shrunk build stopped at start, 2026-12-18; the debug build does not shrink and never shows it).
- Opening from a link or notification targets the main activity directly and shows the same splash.

Keep the loading fade opaque and let normal font verification run under the loading screen. Only a confirmed missing font needs the recovery page.

For a regression check, film a cold start on the phone with `uv run Code/Development/Device_Checks/Performance/cold_film.py --device SERIAL Scratch/Screenshots/Cold` after the app has been opened once in the theme to check: the drop must stand on the same pixels and the page keep its colour from the splash to the loading screen.

## One moment, not two (owner, 2026-12-18)

The reader saw two screens in a row: Android's drop on black, then the book with Bismillah and Tatmain on the theme's page. Nothing held either of them; the start simply took about 1.9 s on the debug build (0.8 s to the first frame, 0.9 s of loading). Options weighed: keep Android's splash until the app is ready and drop our screen (one picture, but the words are lost), put the book into Android's splash (its round cut-out fights the book), or keep the drop and let the words come in around it.

**Chosen: the drop stays, the words come.** The loading screen draws the drop on the pixels where Android drew it (the 108-unit icon at 288 dp, so the drop's square is 128 dp tall, centred in the whole window), in the same ink on the same page, and Bismillah above it, Tatmain and the sentence below it fade in. The book is no longer on this screen; it stays on the first-run loader and the welcome. A warm return (the app still in memory) shows the page at once, with no splash and no loading screen. 

## How long the start takes, and where it goes (2026-12-18)

Judge the start on the shrunk build (`assembleReleaseCheck`, what readers get), never on the debug build: on the same phone the debug build is about five times slower (first frame about 790 ms against 155 ms, loading about 930 ms against 100 ms), so its two screens look far longer than a reader's. In the shrunk build Android's splash shows for about 50 ms and our loading screen for about 150 ms before the reader fades in.

Inside the loading, the reading of the saved choices (DataStore, about 42 ms) and of the Quran's metadata run side by side, and the three files of the Arabic text (Madani, the search script, the Indo-Pak signs) are read side by side in `QuranRepository.loadQuran`; the app shows when the text is in. A baseline profile of our own is not worth it: right after `adb install` the code is only verified (`status=verify`, nothing compiled ahead) and the first frame still comes after 145 to 180 ms, as after a forced `speed-profile` compile (2026-12-18). Next candidate, not done: the download center (about 40 ms) once the first page no longer needs it.

To measure, put temporary `println` marks with a `TimeSource` into `AppViewModel.init`, build `assembleReleaseCheck` with the same asset origin as the debug build (`-Pquran.assets.fontBaseUrl=…`, so the installed files stay valid), `adb install -r` it over the debug build (same key, the data stays), run `cmd package compile -m speed-profile -f <package>`, then force-stop and `am start -W` a few times and read the marks from `logcat`. Take the marks out before committing.

## Versions drawn

Three versions, light and Night, with the real palettes (the word is Latin letters, because the Quran is not loaded yet and the Arabic is never typed).

| Version | What it is | Verdict |
| --- | --- | --- |
| A. Before | The word at page-title size in the exact middle of the screen, the sentence under it from the first frame | Complete. The sentence is noise when the wait is short (a load of a second shows a sentence nobody has the time to read), the word is small for the only thing on the screen, and the splash is dressed with the defaults, so a reader who chose Dark, Night or Black sees a bright page at every start. |
| B. Only the word | The word larger, with the light crossing it, and nothing else; the sentence fades in under it when the wait lasts longer than 1.5 s | Calm: most starts show one gold word. The sentence is there for the slow start. **Chosen.** |
| C. The rosette first | The six-petal rosette outline above the word, the sentence late | The rosette is the scene of work that has a size (the install sheet). Here it is a scene for a wait of a second. Kept for the install. |

**Direction: B** (2026-10-22; the screen since became the drop with the words around it, above). The rules that came out of it: **a wait that is usually short says nothing until it is not short**, **the first screen is dressed in the reader's own theme and never flashes the wrong one**, and **a screen gives way to the next with a fade, at once when less motion is asked for**. The gold word on the paper is large text, which needs 3: it measures 3.35 in Light, 9.32 in Night and 8.76 in Dark.

## Gotchas

- **The splash is dressed from the saved choices.** `AppState.Loading` carries the reader's `ReadingSettings` once they are read, and `App.kt` dresses the splash with them; until then it follows the system.
- **A coroutine `delay` in a `LaunchedEffect` follows the hand-driven clock of the driver:** the sentence is not in the picture after `wait: 700` and is in it after `wait: 2200`.
- **A smart cast does not work on a state that is read through `by`:** `state as? AppState.Ready` on the delegated property fails to compile until the value is copied into a local first.
