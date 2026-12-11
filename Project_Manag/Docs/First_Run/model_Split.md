# First run: the model split

*The tables of the Quran ship with the app and the text comes after them, so the app state holds them apart. This page says the shape, who needs which part, what was weighed and the rule for new code. The text comes from the installed reading pack ([reading pack](reading_Pack.md)). Part of [the first-run change](linker_First_Run.md).*

## The shape

- `AppState.Ready` holds `metadata` (the surah, juz and page tables, `QuranMetadata`) and `text` (`QuranTextState`). It no longer holds a `Quran`.
- `QuranTextState` is `Coming` (not read yet) or `Available(quran)`. `Quran` stays the whole: the tables plus the Arabic text, the search text and the Indo-Pak text, checked against each other (a surah with another number of ayat stops the app). What can fail on the way is not a state of the text: the loader keeps it in a value of its own (`ReadingLoad`), so the ticks of the bytes do not redraw the screens that read the text ([the loader](loader.md)).
- `QuranRepository.loadMetadata()` reads the tables alone; `loadQuran(metadata, pack)` reads the text of the installed pack and checks it against them.
- Three small pieces in `core/design/components/loading/QuranTextGate.kt` draw a screen from the text: `QuranTextPage` (a whole page: title and way back stay, the card says Arabic (Quran) is being prepared, the page opens by itself), `QuranTextPart` (a part of a page) and `QuranTextComing` (the card, the app's loading banner). `QuranTextComing` says "Preparing Arabic (Quran)", and "Arabic (Quran) is not ready yet" once the install has stopped; the bar at the foot of the page says why ([the loader](loader.md)).

## Who needs what

About 14 places read the text; the rest read only the tables.

| Needs the text (through the gate or a `null` while it is on its way) | Needs only the tables (`state.metadata`, `metadata: QuranMetadata`) |
| --- | --- |
| The reader and its sheets, the copy and share texts (`passageText`, `passageCardContent`) | The list of surahs, the quick jump and the places it finds, the browse lists |
| The search in the Arabic text (a search for words says Arabic (Quran) is being prepared) | The player bar and sheet, the follow-ups of the player |
| The facts page (it counts the words) | Saved places, notes, collections, the reading goal |
| The dua passages | The home, the main menu, the duas list, the settings that name places |
| The preview on the text size page, the samples of the Arabic styles, the Bismillah of the loading banners, the Arabic name on the credits card, the Bismillah card of the welcome page | The checks of saved places at start (position, favorites, recent places) |

A screen that reads the text takes a `Quran` handed in by the gate, so it cannot be drawn without it; a screen that needs only the tables takes `QuranMetadata`. Where a decoration needs the text (the banner, the samples, the credits name, the preview, the welcome card) it has a state for "not here yet" that says so in our own letters or leaves the decoration out, never an invented text.

## At start

The text is read beside the rest of the start, not after it, and is awaited before the app is shown, because it is installed: a reader who comes back sees no "Preparing Arabic (Quran)" card flash for the 0.3 to 0.8 s the reading takes. When the reading pack is not installed, the app is shown at once with `Coming` and the install starts (the home view first); [the reading pack](reading_Pack.md) says how.

## Options weighed and dropped

| Option | Dropped because |
| --- | --- |
| `Ready.quran` stays and becomes nullable | Every read of the tables would get a null check for something that is always there, and `null` cannot say "coming" apart from "stopped". |
| `Ready.quran` stays and throws a descriptive error while the text is missing | A screen drawn at the wrong moment (the first run, a removed pack) would crash on the phone, and the tests rarely stand in that moment. The gate turns it into a compile-time fact. |
| The app is shown only when the text is read, as before | It is the plan's opposite: the first run would wait for a download behind the splash. |
| The app is shown at once even when the text is installed | A reader who comes back would see the card flash in the reader for the time the file is read. |
| A lazy `Quran` whose reads wait for the text | A screen would block without a sign and nothing could show "coming" or "stopped". |
| A second model of the text only for the first run | Two paths for the same screens. |

## Not decided here

- The Indo-Pak text stays inside `Quran` and ships with the app until FR8 makes it a pack of its own; it then becomes a state of its own beside the reading text.
