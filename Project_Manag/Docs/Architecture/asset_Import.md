# Architecture: How Assets Enter the App

The Quran text, the translations and the fonts are not in git yet (The local copy (Quran_Resources, `Project_Manag/Docs/Descr/inventory.md`)), and the Quran text must reach the screen exactly as it was imported ([Quran text boundary](../Decisions/quran_Text_Boundary.md)). So the app does not carry its own copy of them in the source tree. It imports them at build time, from the verified assets folder, and refuses to build from anything that does not match the tracked checksums. Proven on 2026-10-08 with tests and two failure experiments.

## The path, step by step

1. **Fetch** (once per machine): `fetch_tanzil.py` and `fetch_fonts.py` (Quran_Resources, `Code/`) store the files byte for byte in the Quran_Resources folder, read-only, and record their SHA-256 in its `Manifest/assets_manifest.json`, which is tracked in git.
2. **Import** (every build): the Gradle task `:shared:importQuranAssets` (code in `buildSrc/src/main/kotlin/quran/build/`) checks each file listed in `QuranAssetImports.kt` against the manifest, and only if all pass copies them, byte for byte, into `shared/build/generated/quranAssets/`, and writes `files/quran/checksums.txt` (`path|sha256` for every text file that shipped, the hash it just passed) next to them for the on-screen proof (SD8). That folder is registered as the Compose Multiplatform resources directory of `commonMain` (`compose.resources { customDirectory(...) }` in `shared/build.gradle.kts`), so Android, iOS and desktop all package the same files.
3. **Read**: `QuranRepository` reads them through the generated `Res` class (`Res.readBytes("files/quran/quran-uthmani.txt")`), decodes UTF-8 and throws on an invalid byte, then hands the text to the parsers. The clean script `quran-simple-clean.txt` is read next to it and folded once ([ArabicFold](../../../shared/src/commonMain/kotlin/com/example/quran/core/model/text/ArabicFold.kt)) into `Quran.arabicSearch`, the text the Arabic search (N4) looks in. It is never shown.
4. **Parse**: `TanzilTextParser`, `TanzilMetadataParser` and `TranslationParser` keep every ayah line exactly as it is (no trimming, no normalizing) and throw on anything unexpected. `Quran` cross-checks the text against the metadata (ayah count of every surah).
5. **Show** (feature SD8): the page "Check Arabic (Quran)" hashes the text files that came inside the app and compares them with `checksums.txt`. The two Tanzil files still shipped are left out of it, as the reader is shown the downloaded ones; those are held to the final checks of their download again ([the reading pack](../First_Run/reading_Pack.md#the-final-checks)).
6. **Prove**: the tests in `shared/src/jvmTest` rebuild every line from what the parser kept and compare with the file, for the Arabic text and all bundled translations, and check the metadata structure (114 surahs, 30 juz, 604 pages and so on). Failures name the line, never print the text.

## What makes the build refuse

| Situation | What happens |
| --- | --- |
| The assets folder does not exist | The build fails and says to run the fetch scripts, or to point `-Pquran.assets.dir=<folder>` at a copy. |
| A listed file is missing | The build fails and names it. |
| A listed file is not in the manifest | The build fails: record it with `verify_assets.py adopt` and tell the owner. |
| A file's SHA-256 differs from the manifest | The build fails with `CHANGED`, both hashes, and "do not edit or replace anything, tell the owner". Tested on a tampered copy. |
| Any of the above | Nothing is half-copied: every file is verified before the output folder is touched. |

There is no fallback text and no "load what we can": a missing or changed file is a stop, as the project's coding rule asks (hard breaks only).

**Two folders, 2026-11-01.** The build imports only from the assets folder (`-Pquran.assets.dir`, by default the Quran_Resources checkout beside this one). What other providers serve (the recitations, the translations readers download, files held for study) is in the provider copies folder (`-Pquran.providerCopies.dir`, default the sibling `04_Quran_Provider_Copies`). Only tests and the offscreen run read it. A path means the same in both and a file is in exactly one of them: the test helper `AssetFiles` (`shared/src/jvmTest/.../testing/`), the Python `assets_manifest.locate` and `data_files` stop with a descriptive error when a file is in neither or in both.

## What ships

The list of shipped files lives in one place, [`QuranAssetImports.kt`](../../../buildSrc/src/main/kotlin/quran/build/QuranAssetImports.kt). It keeps the verified texts/metadata and their established Arabic/script font pairs, the existing development translations and the offline interface/title faces. The translations and fonts are **development defaults**: the public release's exact contents remain the owner's decision (Translations (Quran_Resources, `Project_Manag/Docs/Internal/Categories/translations.md`), Fonts (Quran_Resources, `Project_Manag/Docs/Internal/Categories/Fonts/linker_Fonts.md`)). The build also writes `files/quran/translations/index.txt` from that same list, because the app cannot list a resource folder.

**The texts of QuranEnc (2026-12-23)** are the CSV files that QuranEnc publishes: text, explanations and version in one file, unchanged. The app ships the English one, the others are downloaded by the reader ([Downloads](downloads.md)). `QuranEncParser` reads both kinds and stops when a number in a text has no explanation or the other way round. Some texts begin at 1 in every ayah, others count on through the surah; the reader always sees 1, 2, 3 in an ayah, and the published numbers stay in the file. The file does not name its translator, so `TEXTS` in `fetch_quran_enc.py` (Quran_Resources, `Code/`) does, and it reaches the build through the download catalog. QuranEnc wants its name and the version shown and new versions taken over: before a release run `Code/fetch_quran_enc.py --check` in Quran_Resources, which says when a newer one is out.

**Optional Latin fonts, 2026-10-25:** Atkinson Hyperlegible regular/bold, Lora and Literata no longer enter the resource import map. Their tracked catalogue is generated by `Code/Fonts/catalog.py` in Quran_Resources; `FontCatalogCheck` compares every file and original OFL notice with the reviewed selection and manifest before writing `files/downloads/fonts.txt`. All runtime font URLs use our own service's immutable objects, configured by `-Pquran.assets.fontBaseUrl=https://<publication-base>`. Local development uses the Caddy HTTPS simulation. Upstream addresses remain internal provenance, never a font delivery fallback; the font UI contains no legal gate. Runtime installation, recovery and proof: [Optional fonts](../Decisions/font_Downloads.md).

**Optional adhan originals, 2026-10-26:** `Assets/Adhan/selection.json` explicitly selects two reviewed originals; `fetch.py` acquires the unchanged bytes and API evidence into the sibling assets repository. `catalog.py` generates the small tracked catalogue. `AdhanCatalogCheck` validates each original's manifest identity, author, terms and provenance, then emits `files/downloads/adhan.txt` with our own publication URLs. It uses the existing `quran.assets.fontBaseUrl` service origin; the flag's name predates adhan. Only metadata enters the APK, not the 2,677,326 audio bytes. Local originals are needed to publish/serve the assets, not to package their metadata. [Sources and playback proof](../Azan/Adhan/adhan_Playback.md).

## Why not copy the files into the source tree

The owner has not yet chosen the source of the Quran text, and wants the Arabic text and translations tracked in git once it is chosen. Copying them into resources now would make that choice by stealth. Importing at build time keeps one source of truth (the assets folder), keeps git free of 170 MB of text, and keeps the checksum check in the loop of every build. When the owner decides to track the files, this page changes and the import task can read from the tracked folder instead.

## Cost for a newcomer

A fresh clone needs the assets before it builds: run the two fetch scripts (they need only `uv`), or copy the folder from another machine. The error message says so. Android Studio builds use the same Gradle task, so there is nothing else to set up.
