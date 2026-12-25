# linker_Decisions

Decisions the owner has made for the Quran app, each with its reason and the alternative that was not taken. Read the matching file before changing the thing it covers, so a settled choice is not reopened by accident. Each file is short and dated.

The entries are grouped by the part of the app they settle.

## The text of the Quran and its translations

What may never change, how the text is counted and shown, and how the translations are searched and sized.

- [Quran text boundary](quran_Text_Boundary.md): the absolute rule that the Quran is never changed, what counts as a change, why a translation with known mistakes is offered and not corrected by us, how the Arabic text and translations are git-tracked once we have them, and the proposed checksum guard. The natural voice covers our own words only. Read it before touching anything that shows, stores or tests Quran text.
- [More than one Arabic script](arabic_Scripts.md): the Indo-Pak script as a choice next to the Madani one, built as pairs of text and font in one list of Arabic styles (King Fahd Nastaleeq first, no longer offered, then AlQuran Neo; QUL 566 with Digital Khatt when its licence is known, QUL 89 and 90 not), how the shown text reaches the screens, why the Bismillah is drawn on the surah card for a script that does not hold it, and what ships. Read it before adding an Arabic text or font.
- [King Fahd Indo-Pak style removed](king_Fahd_Style_Removed.md) explains why the app uses Tanzil for plain text and the standalone Bismillah, keeps QuranWBW for Indo-Pak reading and retains the Nastaleeq font for names and headings.
- [Word count](word_Count.md): how the words of a surah are counted for the surah facts (a word is a piece between two spaces that holds a letter, the Bismillah in front of the first ayah is not counted), the check against the Quran.com word list (4 ayat differ by one word because of spacing), and why no letter count is shown. Read it before showing or changing any number counted from the text.
- [Native translation search](translation_Search.md) covers offline word matching, exact highlights, translator selection, cache limits, remaining device checks and why direct semantic search is shelved.
- [Additional translation sizes](translation_Sizes.md): source-specific sizes, shared-size inheritance, role/reorder behavior and persistence. Read it before changing R7 typography or its controls.

## Reading

How the reader loads, notes and shares what is read.

- [Continuous reading](continuous_Reading.md): R12 loading in both directions, exact prepend anchoring, stable keys for saved references and the saved window. Read it before changing reader prefetch or position restoration; records the rendered baseline and remaining native checks.
- [Range notes](range_Notes.md): selected-passage ownership, overlapping notes and scope-preserving edits in the existing reader/editor. Read it before changing the range-to-note flow.
- [Upright on phones](upright_Only.md): why turning the phone does not turn the app, what a reader gives up, what tablets and the iPad still do, and where it is set. Read it before adding an activity or a layout for wide windows.
- [Languages of the interface](interface_Languages.md): one folder of word files per language and the same subjects inside, why the words are built in and not fetched from our server, why English stands in for what is missing and how that stays visible, and why a generator instead of the string resources of Compose. Read it before moving a word file or changing how a sentence reaches the screen.
- [Passage images](passage_Images.md): extending the existing card to a selected range, with exact imported lines, full credits, bounded rendering and saved choices. Read it before changing P9 image export.

## Listening

Where the recitations come from and how the player and the reader start, follow and find each other.

- [Audio route](audio_Route.md): where the first recitations come from (Al Quran Cloud, no account, checked against EveryAyah), why they go into the app's folder by script and not into the package, and the Hugging Face hosting assessment with its limits and the permission question. Read it before changing where audio comes from or how it is hosted.
- [QUD's ayah times](qud_Times.md): how the app fetches QUD's times from its newest release and keeps and checks them, the one source of times each surah has, the options dropped, the three tries and what the listener is told, the credit and the fault note. Read it before changing where ayah times come from.
- [Recitation streaming](recitation_Streaming.md): A7's direct-provider route, bounded device cache, original/timing integrity, Wi-Fi policy and native evidence. Our own recitation hosting is a later permission-dependent task. Read it before changing progressive playback or its cache.
- [Playing a page or a juz](play_Spans.md): how a page or a juz (which cross surahs) is played: a list of parts one per surah, each part played like a range and the next one started when it ends (not one queue across surahs), repeating, stopping, moving inside it, the two rows in the sheet of a held ayah, and why the one voice in a file per surah says it cannot yet. The options weighed for each part are in a table. Read it before changing how the player starts or follows a run of ayat.
- [Starting from an ayah](start_From_An_Ayah.md): how the reader starts the recitation at a chosen ayah: a tap chooses the ayah and a small bar offers "Listen from here", Save and More, the long press still opens the whole sheet; six options in a table (the number as a button, a named top button, double tap and swipe rejected) and how the bar behaves. Read it before changing taps, holds or the bars over the reader.
- [Listening from the lists](listen_From_The_Lists.md): a quiet play button at the end of every row of the All surahs page (surah, juz, hizb quarter, page, ruku, manzil) so a surah or a juz of the day starts in one tap without opening the reader; five options weighed in a table. Read it before changing the rows of the All surahs page or where listening can start.
- [Back to the playing ayah](back_To_The_Playing_Ayah.md): the way back to the ayah that plays, weighed in parts (a pill in the reader, a row in the full player, an action in the banner of another surah) and what was built (A20, 2026-10-30). Read it before changing how the reader and the player find each other.

## Downloads and assets

What is fetched, from where, under which rules, and what stays out of the package.

- [Asset delivery](asset_Delivery.md) covers APK size, the Brotli download decision, integrity checks and responsibility for publication.
- [The three repos](repo_Boundaries.md): what Quran_Code, Quran_Resources each own, where the picture and the folders disagree today (two kinds of files in one folder, the facts about the assets in the code repo, hosting tools in the code repo), the options and the four steps to finish the split. Proposed, the owner decides. Read it before moving a script, a manifest or a hosting tool between repos.
- [Downloads for the reader](downloads.md): permitted provider or self-hosted downloads, every file held against the manifest hash, Ktor behind our own `FileFetcher`, one generic pack and a source per kind, saved stages and the shared Downloads interface. Read it before writing or changing a download, a loading message, or the credits page.
- [Download controls](download_Controls.md): Wi-Fi-only queue policy, connection observation and coordinated bulk removal with explicit confirmation and selected-font protection. Read it before changing download scheduling or cleanup.
- [Optional fonts](font_Downloads.md): verified font/notice downloads, explicit missing-choice recovery, active-font removal protection and package exclusions. Read it before changing font availability or moving a face out of the offline baseline.
- [Juz downloads](juz_Downloads.md): A6 implementation plan, exact metadata membership and safe sharing of recording files between surah/juz packs. Read it before adding overlapping file paths to the installer; shared ownership is a prerequisite, not implemented by a second pack ID alone.

## Prayer times, calendar and places

The code the prayer times and the calendar stand on, the notices, the saved places and the names of places.

- [Code for the prayer times and the calendar](prayer_And_Calendar_Code.md): Adhan's calculation taken over into our own `core/prayer` (MIT, notice kept), our own arithmetic for the tabular calendars, a table for Umm al-Qura limited to the 1420 to 1450 AH that two sources confirm, other-language libraries as witnesses only, Aladhan as a test reference and never in the app, the licence rules for taking code over and the checklist for a new library. Read it before adding a library for prayer times, dates or the calendar.
- [Calendar notices](calendar_Notices.md): explicitly selected, approximate reminders before the existing source dates, count/zone handling and Android background ownership. Read it before changing C9 timing, permissions or renewal.
- [Saved prayer places](saved_Prayer_Places.md): Z7/Z6 storage, active-place selection, per-place adjustments, legacy migration and the rendered baseline assessment. Read it before changing location persistence or the place picker; records the bounds used for UI captures.
- [How places are named](place_Names.md): the owner's rule for the city list (what the source codes as Israel is listed as Palestine, Jerusalem is Al-Quds and found by its English name without ever showing it, the same city is one entry), the one table and the script that holds it with a hard error, the test, and what stays open. About places only, never the Quran or translations. Read it before changing the city list, adding a source of places or showing a place name.

## The project, the code and the interface

The build, the naming, the targets, the storage, the helpers for the interface and the bar for it.

- [Build tool](build_Tool.md): why the project uses classic Gradle and not JetBrains' new Kotlin Toolchain (officially Alpha), and what would make us revisit. Read it before touching build files or suggesting a different build system.
- [Code naming](code_Naming.md): the Standard naming style for Kotlin and Swift (with the exact Kotlin rules in a table), which names the tools dictate, and why docs keep the Improved style. Read it before writing or reviewing any code.
- [Desktop target](desktop_Target.md): why a desktop (JVM) target exists although we only ship Android and iOS, namely Compose Hot Reload for fast UI work on Linux, and what is out of scope. Read it before adding desktop features or removing the module.
- [Repository visibility and license](repo_License.md): the repo is private with no license on purpose, the intent to become open source inshallah, and the checklist to finish before it goes public.
- [Rust interoperability](rust_Interop.md): the owner's current choice of handwritten JNI for Android, its control/maintenance tradeoff, the reusable path for additional crates and deferred UniFFI/device work. Read it before selecting a Rust binding framework or proposing native feature adoption.
- [Local database](local_Database.md): the decision (SQLDelight on SQLite from the first version, for everything the reader owns), how it is built (`core/personal`, the tables, updated_at and deleted on every row, the SQL for the oldest system SQLite, migrations from the first release), the five reasons for a database, and why the Quran text and translations never move into it. Read it before adding a storage library or putting personal data anywhere.
- [UI helpers](ui_Helpers.md): the standing rule for icons, SVG, animation and effects: Lucide through our own converter script (no icon library), our own marks for what no set has, Compose's own animation instead of Motion JS, Lottie or WebViews, Haze and Valkyrie held back with their triggers, and the nine-point checklist any new helper must pass. Read it before adding an icon set, an animation or blur library, or a widget kit.
- [Mobile app quality](Mobile_App_Quality/linker_Mobile_App_Quality.md): the override map of the `mobile-app-quality` skill: which of our documents decide each part of the bar for readers, patterns, platform behavior (permissions, notifications, speed), motion, language and proof, whether each overrides or adds to the skill, and what is not decided yet (failure reporting, the exact-alarm basis, speed budgets, accessibility depth). Read it before UI work and before calling UI work done.
