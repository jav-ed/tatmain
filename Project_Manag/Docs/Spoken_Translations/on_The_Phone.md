# Translations read aloud, on the phone

*A translation that is read aloud can be downloaded like a recitation (owner, 2026-12-25): one surah, one juz, or everything.*

## Where the listener finds it

- **Downloads has a row "Translations read aloud"**, behind it the languages with their size, and behind each the page of one language: who reads, "Hear this translation", all surahs in one go, and the surahs or juzs one by one. The parts are those of a reciter's page (`feature/reciters/PackRows.kt`, `WholeSheet.kt`), so both behave the same.
- **The page "What you hear" in the player** leads to the page of the language that is heard.
- **Dropped: a second tab "To hear" inside Translations.** The owner chose the row of its own (2026-12-25). It is found more easily, and Downloads then shows what these recordings take.

## How it works

- **The packs** are made in `core/download/kinds/SpokenPacks.kt` from the same list the player reads (`SpokenList`), so what is downloaded is what is looked for. A juz names the files of its surahs again, so nothing is fetched or kept twice. German has a file per surah and therefore no juz.
- **The packs of a language are made when its page is opened**, and at the start only for languages of which something is on the phone or was asked for. All 15 together are about 93,000 files, too many for every start.
- **There is no hash,** because the recordings are the providers'. A file is held by its size, also when it is played: where a newer list means another recording, its times would not fit the old file, so that ayah is streamed until it is downloaded again.
- **Files** lie in `Spoken/<voice>/` in the app's folder, beside the `Audio` of the recitations.
- An ayah a reading lacks is in no pack ([which ones](voices.md#ayat-a-reading-lacks)).

The pictures: [`spoken.toml`](../../../Code/Development/Preview/Pages/spoken.toml).
