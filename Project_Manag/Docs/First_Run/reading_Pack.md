# First run: the reading pack

*Arabic (Quran), the files the app reads, as one pack that the app installs by itself on the first start. This page says what the pack is, which repo holds which part, how it is fetched and judged, how the app starts with it and what was weighed. Part of [the first-run change](linker_First_Run.md).*

## What it is

One pack, `reading:quran`, of the kind `AssetKind.QuranText`: Tanzil's Arabic text (`quran-uthmani.txt`) and the text the search looks in (`quran-simple-clean.txt`). It lies in `Downloads/quran/` as plain text. The default translation is not in it: `en.sahih` stays an ordinary translation pack. It is asked for together with this one when the translations leave the app (FR7); today they ship, so there is nothing to ask for. The Indo-Pak text still ships and stays inside `Quran`; it leaves the app as a pack of its own, from the link we hold (see [the gaps](first_Run_Gaps.md), row on the Indo-Pak text).

## Who holds what

The rule of the owner (2026-11-01): the app keeps only the code that downloads; each item comes from our own hosting or from a link we already hold, and which one is decided in the asset and hosting repos. For the reading pack it is the link we hold.

| Part | Where |
| --- | --- |
| The addresses and sizes | Quran_Resources, `Code/download_catalog_reading.txt`, written by `download_catalog.py` from the manifest, which records the address each held file was fetched from. `download_catalog.py --check` says when the list fell behind. |
| Held against the manifest, shipped | The build: `ReadingCatalogCheck` refuses a list that names another file, size or address than the manifest, and `ImportQuranAssets` ships it as `files/downloads/reading.txt`. |
| Read as a pack | `ReadingPacks` (`core/download/kinds`): exactly the two files, in order. Any other shape is broken data and stops the app. |
| Installed | The same `DownloadCenter` and `PackInstaller` as every download: queue, states, the row in Downloads, the policy. |
| Judged | `QuranTextCheck`, the `ContentCheck` of the pack. |

## The size is a hint

Tanzil makes the text when it is asked for and may change it without telling us: no ETag, no Last-Modified, and the gzip answer has no length. So the size in the list is not a pin.

- `PackFile.sizeIsHint` marks such a file. It cannot carry a hash, and its pack must carry a `ContentCheck`, because nothing else would judge what arrives. Both are enforced where the pack is made.
- The fetch (`FetchRequest.sizeIsHint`) takes any length up to eight times the guess. That bound (`limitBytes`) only stops an answer without an end from filling the phone; it is not a pin. An empty answer, or one shorter than the length the server announced, is a cut connection.
- A file of unknown size is never continued: a body of unknown length cannot be told from a complete one, so a cut file is fetched again whole (2 MB), and a file already in place is fetched and judged again too.
- The bar never runs past its end when the file is bigger than the guess.
- The receipt names the size that was installed. A later release may guess another size without making the installed pack look foreign, and the file on the phone must still have the recorded size: one changed from outside is removed and reported, never read.

## The final checks

`QuranTextCheck` asks whether the files that arrived are of the shape the app can use, and nothing more. The same checks run on both files.

1. Strict UTF-8.
2. Every line is `sura|aya|text`, with no carriage return, no empty text and the ayat in order. These are the rules of the parser (`TanzilTextParser`), so the shape is defined in one place.
3. Every surah has exactly the number of ayat that the tables of the app say, so all 114 surahs and 6,236 ayat are there.
4. The notice of Tanzil is at the end, because the licence asks to keep it.

A file that fails is never placed, and nothing of the pack is. The staging folder is deleted, so a retry fetches again, and the failure is `ChangedAtSource(file, why)` with the exact reason (which line, which surah) for the log; the reader sees one plain message. What the checks cannot catch is a changed letter that keeps the structure intact: that is the price of having no pin, and the owner chose it.

## At start

- The app reads the tables, builds the pack from the shipped list and asks the store. If the pack is ready the text is read beside the rest of the start and awaited, so a reader who comes back sees no "Preparing Arabic (Quran)" card.
- If it is not, the app is shown at once with the text `Coming`, and `ReadingTextInstall` asks the center for the pack. It is the one install the app starts by itself, because the app cannot do its first job without the text. It reads the text as soon as the pack is ready, and the cards that said "Preparing Arabic (Quran)" open by themselves. It also says where the install stands to the loader ([the loader](loader.md)).
- Every start asks again while the pack is not ready, also after a stop or a failure: it is the app that needs this text, not the reader who asked for it.
- The pack is protected in the center: "remove all downloads" keeps it and names it among what is kept because the app reads it.
- "Wi-Fi only" is off until the reader turns it on, so the very first install is not held by it. A reader who restored a backup with it on waits for Wi-Fi, and the loader says so and names the way out ([the loader](loader.md#a-stop)).
- A text file that changed on the phone stops the app with a descriptive error and is removed, so the next start installs again.
- A platform without downloads (iOS until it has them) stops with a descriptive error when the text is missing, instead of showing a loader that never ends.

## Tests

The app does not carry the text, so a test installs the pack first, from the held real files, through the real installer and its checks (`ReadingText` in the test sources): no network, no invented text, no double of the Quran. The seam and the offscreen lines are described in [Testing](../Setup/testing.md) and [Desktop setup](../Setup/desktop_Setup.md). The tests that make a file fail cut it or break its structure, never change a letter.

## Options weighed and dropped

| Option | Dropped because |
| --- | --- |
| The exact size from the list, as for the translations | A byte of change at Tanzil would stop every new install until a release. It is a pin by another name. |
| A separate installer for the text | It would copy the staging, the resume, the policy, the states and the row in Downloads that already exist. |
| Continue a cut file | A body of unknown length cannot be told from a complete one, and the file is 2 MB. |
| The two addresses typed in Kotlin | They would copy what the manifest holds. The list is written from the manifest and the build refuses a difference. |
| The lines in the translation list | Its reader stops on any other line, and the promise differs (an exact size there, a guess here). |
| The kind of a translation | The pack would be offered as a translation to read with. |
