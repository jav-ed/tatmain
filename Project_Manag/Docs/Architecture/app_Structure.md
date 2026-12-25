# Architecture: App Structure

How the shared code is organised so that it stays easy to read and to extend: where files go, which direction dependencies point, how screens and state are built, and what we decided not to use yet. The coding rules behind it are the project's `coding` skill: one responsibility per file, at most 300 lines of code per file, early returns, comments that keep the reasons, and **no fallbacks: hard breaks only**. Code names follow the Kotlin community standard ([Code naming](../Decisions/code_Naming.md)).

## One module, packages by purpose

All shared code is in the module `shared` under `com.example.quran` (the Kotlin package, which is not the application id, see [App overview](../Descr/app_Overview.md)). The platform apps (`androidApp`, `desktopApp`, `iosApp`) only start it. One module keeps the build simple while the app is small. Splitting into Gradle modules later is possible because the package boundaries below already follow the dependency rules.

```
com.example.quran
├── App.kt              root composable: theme, the splash, the player and the screens (7 parameters)
├── PlatformServices.kt what the device brings to the app in one object: sharing, the backup file, downloads, the clock, the call to prayer, the theme hooks (every one optional)
├── AppActions.kt       what a screen can ask the app to do, made from the parts of the view model
├── viewmodel           AppViewModel (loads the Quran once and puts the parts together) and one small class per subject: ReadingChoices, ReadingPlaces, SavedPlaces, PersonalActions, SearchHistory, Translations, SavedChoice (prayer, call, home, calendar) and AppStateHolder (the one state); `arriving/` holds what the app fetches by itself (the Quran text, the faces, the first background, the list of translations)
├── navigation          Routes (the places on the back stack), StartRoute (what a launch shows and the development aid that starts on a screen), ReaderLink (the quran:// links), AppScreens (the navigation display and the back stack) and NavigationRequests (how the player sheet or a link asks the back stack to open a place) and ScreenTransitions
├── entries             the one layer that composes features: ScreenWiring (the one holder of what the screens are wired from), WiringFromViewModel (makes it from the parts of the view model, each subject read where it is used), one file of `entry<...>` per area (the Quran, Settings, prayer and calendar, what the reader owns), and home/ (the home, the page of all features and the overviews that the slides of the home bring, which are made of the features' own pieces)
├── core                the domain and what every feature shares; no screen of a feature
│   ├── app             AppState (Loading, then Ready with the Quran and the choices) and PersonalState, as the screens see them
│   ├── model           the Quran as plain data (AyahRef, SurahInfo, QuranMetadata, Quran), with `text/` (the Arabic and its scripts), `translation/` and `words/` (our own names and counts that several pages say)
│   ├── data            reading and parsing the imported files, the repository
│   ├── settings        the reader's choices (layout, marks, text, translation order, recent places and searches) and the store that keeps them with the last position
│   ├── home            the choices of the home (slides, starting picture) and the store that keeps them
│   ├── calendar        the day in both calendars: `count/` (how a Hijri date is counted), the month grid, the special days, the phase of the moon, the choices of the calendar and their store
│   ├── prayer          `times/` (the calculation, taken over from Adhan, with `model/` and `solar/`), `schedule/` (what the app makes of the times: the outlook, the month, Ramadan), `place/`, `call/` (the call to prayer) and the choices with their store
│   ├── audio           the player's model and engine, the ayah timings, the reciters and their pictures
│   ├── personal        what the reader owns: saved passages, notes, collections, backup
│   ├── download        the packs the reader fetches from their source
│   ├── time            the day, the clock and the words for a time
│   └── design          theme, type, motion, layout, gestures (the four ways of a finger and what decides a lifted view), icons, marks, backdrops and the components every feature uses (the swipe views among them)
└── feature             one subject each, and never another feature: surahlist, reader, player, reciters, surahfacts, settings, menu (the page of all features), home (the slides, the starting pictures and `scene/`, the sky that only the home draws), prayer, calendar, personal (saved, notes, collections, goals, backup), downloads, textcheck, welcome
```

**Layers and dependency rules.** `core` uses `core` only (`core.design` and `core.data` use `core.model`; `core.model` uses nothing of ours and no Compose). A `feature` uses `core` and never another feature. If two features need the same thing, it moves down into `core`; if one feature uses it, it lies in that feature. `entries` is the one layer that knows several features: it wires them into screens and composes their pieces (the overviews of the home), and `navigation` knows the routes and the entries. `App.kt`, `AppActions.kt` and `viewmodel/` are the shell on top. Where a new file goes, which folders stay flat on purpose and how files are moved: [File tree plan](../../Live_Working/file_Tree_Plan.md). The layout is a first good shot and is changed as we learn; the plan says how ([a first good shot](../../Live_Working/file_Tree_Plan.md#a-first-good-shot-changed-as-we-learn)).

## Screens and state

- **Navigation:** Navigation 3 for Compose Multiplatform (`navigation3-ui`). The back stack is a plain list of routes the app owns: a `sealed interface Route : NavKey` with `@Serializable` members, saved and restored on every platform with a polymorphic `SavedStateConfiguration`. Typical routes: the surah list, the reader at a place (`Reader(surah, ayah)`), settings. The quick jump field (N1) and the settings screen are features still to come, each its own package under `feature`. The reader's quick sheet is built by the settings feature and handed to the reader as a slot by `App.kt`, which is how two features share a screen without importing each other. A jump from a dua or a search result is just pushing a route onto the stack, which also gives the way back ([N10](../Descr/Features/Navigation_And_Search/linker_Navigation_And_Search.md)).
- **State:** a screen has a `ViewModel` (`lifecycle-viewmodel-compose`) that exposes one immutable UI state as a `StateFlow`. The composable only draws that state and sends events back. Loading the Quran happens once, in the app-level view model.
- **Persistence of choices:** `SettingsStore` in `core.settings` keeps the view layout, Arabic font, text sizes, theme, translation and the last position in a small preferences file on the device (DataStore, one store per process, created by each platform app). The view model loads it before the app says Ready and saves on every change, the reader reports its position after it stands still for a moment, and the app opens where the reader stopped. Saved ayat are one more value in the same file (a set of `surah:ayah` words, checked against the metadata when the app loads; a broken word stops the load). Notes and collections will need a database and are decided with them. **What is saved stays, and where nothing is saved our defaults apply, also after an update that brings new ones** (owner, 2026-12-24). The settings are saved together at the first change, so from then on a new default no longer reaches that reader: someone who only changed the text size in 0.15.0 keeps Saheeh International too. A file with only some values, or a name that no longer exists, stops the app with an error.
- **Tests:** unit tests in `commonTest` (made-up ASCII data) and `jvmTest` (the real imported files, read through the manifest-checked assets folder). `AppFlowTest` runs the whole app headless on the Compose test library and goes through the flows a reader uses: the quick jump, the menu and credits, a saved theme, a saved background, holding an ayah to save it and finding it on the Saved ayat page, copying an ayah, a relaunch at the last position. `ThemeContrastTest` measures every theme. A new feature gets a flow test beside its unit tests. Assertions look at names, numbers and screen titles only, never at Quran text, so a failure cannot print any. The copy of every ayah is compared with the imported files in the same way (the message names the ayah, not its text). Run all with `./gradlew :shared:jvmTest`.
- **Looking at the UI:** the app can run with no window and be driven by a script (tap, type, scroll, pictures) through the Compose test library, see [Run the desktop app](../Setup/desktop_Setup.md). Every screen should be reachable by text or description for that, which is also what a screen reader needs.
- **Failures:** loading errors are not caught and replaced by defaults. The app stops with the error, because a Quran app that quietly shows partial or substitute text is worse than one that stops.

## Text on screen

The Arabic and translation strings are shown exactly as the repository returns them. Derived things (a search index, word boundaries, a share image) are built beside the text and never replace it. The ayah number marker is drawn by us as an eight-pointed star with the number inside, placed inline after the last word as a placeholder (its gap is part of the placeholder, so no character is added to the text). The number is set in the interface font, because the Uthmanic Hafs font draws its own ring around digits. It is not part of the text. The Bismillah in front of the first ayah of most surahs is part of the source's first ayah and is shown as the source has it, until the owner decides how to separate it ([Reading and views](../Descr/Features/Reading_Views/linker_Reading_Views.md), Arabic text (Quran_Resources, `Project_Manag/Docs/Internal/Categories/arabic_Text.md`)).

## What we deliberately do not use yet

| Not used | Why |
| --- | --- |
| Material 3 | Only alpha on Compose Multiplatform 1.12.1. The reader needs its own look anyway, so components are built on `foundation`. |
| A dependency injection framework | Not needed for a few repositories passed down from `App.kt`. Added if the wiring grows. |
| Several Gradle modules | One module is enough for now, see above. |
| A database | Settings and favorites are small. Added if search or tafsir needs it. |

The build and library versions are in [Versions snapshot](../Research/versions_Snapshot.md).
