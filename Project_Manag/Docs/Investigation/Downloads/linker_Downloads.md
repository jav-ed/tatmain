# Downloads for the reader: requirements and options

*Checked on 2026-10-10 with `gh`, Maven metadata, the Android docs (`android docs`) and the providers' own pages. The owner asked (2026-10-10) that the reader can fetch what they need straight from the original source, with a calm and lively install flow in the natural voice, a thanks and du'a for the provider, the licence shown, and everything reusable, before any code is written. This page holds the requirements and the verdicts, the leaf pages hold the evidence.*

## What we need (the requirements)

| # | Requirement | Where it comes from |
| --- | --- | --- |
| R1 | Download from a permitted provider or our own licensed static copy. Keep optional assets out of the package where practical. | Owner update, 2026-10-25: [Asset delivery](../../Decisions/asset_Delivery.md), current Caddy choice and layout options |
| R2 | Every file is held against a SHA-256 that the build took from our manifest. A file that differs is not installed and nothing half-installed is left. | [Quran text boundary](../../Decisions/quran_Text_Boundary.md) |
| R3 | The app is honest about where the data comes from: provider, address, who recorded or translated it. | owner |
| R4 | After an install the app thanks the provider and makes a du'a for them, in the natural voice, in the flow and on the credits page. | owner |
| R5 | The licence or terms are shown: a short line, the longer text hidden until asked, before the download and on the credits page. | owner |
| R6 | Size first, then the action. Progress, cancel, delete, what is on the phone and how much room it takes. Offered right where it is needed (translation and reciter pickers) and in one manager page. | [SD3, SD4](../../Descr/Features/Settings_And_Downloads/linker_Settings_And_Downloads.md) |
| R7 | A lively install flow: steps said in words (downloading, checking, putting in place, done), a drawn animation, reduce motion respected. | owner |
| R8 | Reusable. Many more assets are coming (audio, tafsirs, reciter pictures, adhan voices, fonts, Mushaf pages). A new kind of asset is a script, a small source and a row in the list, not new download code. | owner |
| R9 | One code for Android and iOS (desktop for our tests). iOS cannot be built here, so what only iOS runs must be small and maintained by someone. | [UI helpers](../../Decisions/ui_Helpers.md) checklist |
| R10 | Privacy: only the INTERNET permission, only file requests, no tracking. The Privacy page and its test say so. | SD10 |
| R11 | Offline after the install. A missing connection is said kindly and changes nothing. | SD3 |
| R12 | Testable here: a local server, the failure cases, a flow test, a look in the offscreen driver. | project standard |
| R13 | Every file we download is documented the same day, and the code stays in purpose folders (file-tree skill, refac). | owner, [working agreements](../../Setup/App_Skills/working_Agreements.md) |
| R14 | What arrives often cannot be used as it is, so there is a processing step after the check, run in the background, with its steps shown. | owner |
| R15 | The state survives a restart: the reader sees where it left off and the work resumes (file by file, byte by byte where the server allows). | owner |
| R16 | An asset center: the assets are very many, so the reader sees what is available, what is on the phone and in which state, in several views. | owner |
| R17 | Very high polish through animation, one motion language, reduce motion respected. | owner, said again and again |
| R18 | Every loading banner carries the Bismillah, as one reusable component. | owner |

## The verdicts in one table

| Question | Options looked at | Verdict | Page |
| --- | --- | --- | --- |
| How the bytes travel | Ktor client, our own `HttpURLConnection` and `NSURLSession`, OkHttp, Android DownloadManager, Media3 downloads, a KMP download library | **Ktor client** behind our own small `FileFetcher` interface (the way back to an own implementation stays open) | [Transfer](transfer_Options.md) |
| What the app may accept | tracked catalogs written by scripts, a list read from the provider, a list we host, lists typed in Kotlin | **Tracked catalogs from the manifests, one per kind of asset**, hash per file, strict | [Catalog and verification](catalog_And_Verification.md) |
| Processing and the saved state | state in a SQLDelight table, in one DataStore document, or on the disk itself | **The disk is the truth** (staging folders and marker files), a `StateFlow` for the screens, one small queue file; every stage saved and repeatable | [Processing and state](processing_And_State.md) |
| Resume | none, per file, per byte | **Per file always, per byte where the server answers 206** (measured: Islamic Network and MP3Quran yes, Tanzil no) | [Transfer](transfer_Options.md), [Processing and state](processing_And_State.md) |
| Background | in-app only, WorkManager long-running, iOS background session | **In-app first**, WorkManager later for the big audio sets | [Background and storage](background_And_Storage.md) |
| Seeing what exists | one list, tabs by state, a hub with a card per kind and a list per kind, inline buttons only | **The hub** (named Downloads on screen) with the lists, the queue strip and the detail sheet | [Asset center](asset_Center.md) |
| The loading banner | our Latin word, the imported Arabic, a cut file | **One `LoadingBanner`**: the imported Arabic of 1:1 with the Latin word under it, Latin only on the first splash | [Install experience](install_Experience.md) |
| Where the files live | app folder on external storage, internal storage, shared Downloads | **The app's own folder**, left out of the backup | [Background and storage](background_And_Storage.md) |
| The install experience | page, sheet with a scene, system notification only | **A sheet with the scene for one pack, calm rows in the manager** | [Install experience](install_Experience.md) |
| The animation | Compose's own, Lottie, Rive, shaders | **Compose's own** (the standing verdict in [UI helpers](../../Decisions/ui_Helpers.md)) | [Install experience](install_Experience.md) |
| Thanks, du'a and licence | one function over a provider list, text per pack, a screen with a web page | **One provider and licence list** that feeds the flow and the credits page | [Install experience](install_Experience.md) |
| Reuse | one generic pack, one downloader per kind, plugin objects | **One generic pack and a small source per kind** | [Catalog and verification](catalog_And_Verification.md) |

## The pages

- [Asset delivery](../../Decisions/asset_Delivery.md): the newer small-app direction, hosting layout options rated and the current replaceable Caddy choice. Overrides the old restriction against self-hosting; catalogue trust and source permissions remain required.
- [Transfer](transfer_Options.md): the options for moving bytes, with GitHub state and the Ktor docs, and the resume measured on the three providers.
- [Catalog and verification](catalog_And_Verification.md): where the list comes from, the strict hash rule, and the one design that every kind of asset shares.
- [Processing and state](processing_And_State.md): the stages after the download, the three ways to keep state rated, what the reader sees on return.
- [Background and storage](background_And_Storage.md): the Android background options from the docs, mobile data, room, where the files go.
- [Asset center](asset_Center.md): the shapes for seeing very many assets, the views, the states and their words.
- [Install experience](install_Experience.md): the sheet and the scene, the steps in the natural voice, the thanks and du'a, the licence, the animation, the Bismillah banner.
- [The Quran text from Tanzil](tanzil_Text_Evidence.md): what the text endpoint tells (no ETag, no Last-Modified, no byte ranges), what a content check could catch (the measure across the three editions) and why the structural checks are the line, the `agree=true` in the address and what is not known about tanzil.net. Read it before changing the final checks of the Quran text or writing to Tanzil.

## What waits for the owner

- **A new dependency family (Ktor).** It is the one thing the verdict adds. The owner said to decide, so it is decided and recorded, and the owner may overrule it. How to go back: [Transfer](transfer_Options.md).
- **Free and non-commercial for good?** Tanzil's translations are for non-commercial use (Translations (Quran_Resources, `Project_Manag/Docs/Internal/Categories/translations.md`), open decision 2). The downloads show that term plainly and name the translator. If the app ever earns money, the question must be answered first.
- **MP3Quran.net audio:** the site's copying/use permission was found on 2026-10-25. Its catalogue integration and timing checks remain open; the provider page (Quran_Resources, `Project_Manag/Docs/External/Providers/Recitations/mp3quran_Net.md`) owns the current scope.
- **iOS** (`NSURLSession` engine of Ktor, file placing, backup flag) is checked on the first iPhone run ([Open issues](../../../Live_Working/open_Issues.md)).
