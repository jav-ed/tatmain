# Downloads: what the app may accept, and one design for every kind

*The question: where does the list of downloadable things come from, how is each file proven to be the one we hold, and how do many kinds of asset (translations, audio, pictures, adhan voices, tafsirs, fonts, Mushaf pages) share one downloader?*

## Where the list comes from

| # | Option | What it gives | What it costs | Verdict |
| --- | --- | --- | --- | --- |
| 1 | **Tracked catalogs, written by scripts from the manifests** | each line names the address, the SHA-256 and the size of a file we hold, plus the words to show. The build checks every line against the manifest and ships the list in the app. The list is in git, so anyone can see which bytes the app accepts. | an app update when a provider changes a file (the app then refuses it, see below). A check script that asks the provider before each release shows the change early. | **Chosen** |
| 2 | A list read from the provider at run time (Tanzil's list page, the MP3Quran API) | always current | no hash to hold the bytes against, so the Quran text boundary cannot be kept. We would show whatever the server says today. | Drop for anything the boundary touches |
| 3 | A mutable list we host | one place to change | accepting new fingerprints at run time would let the server replace the bytes an installed app trusts | Drop as the trust source. Hosting verified files is now permitted by the [asset delivery decision](../../Decisions/asset_Delivery.md); the app's tracked catalogue still defines accepted hashes. |
| 4 | Lists typed in Kotlin | no script | duplicates the manifest and drifts from it | Drop |

Written so far (the translation lines lost their hash on 2026-11-01, they are held by size: Quran_Resources, `Project_Manag/Docs/Decisions/hash_Policy.md`): `download_catalog.py` (Quran_Resources, `Code/`) makes `download_catalog.txt` (115 translations) from the manifest and the footers of the files. `verify_assets.py` checks the catalog is current and the Gradle import refuses a line whose hash is not the manifest's. A new kind adds one function to that script and one catalog file.

## What happens when a provider changes a file

The app computes the SHA-256 of what arrived. Different from the catalog: nothing is installed, the staged file is deleted, and the app says the file did not match the verified copy. It does not assume that a newer app exists or accepts those bytes. This is the same hard stop as the build has ([Quran text boundary](../../Decisions/quran_Text_Boundary.md)). An established fingerprint is never replaced automatically; any source change requires the boundary's verification and owner process.

One rule for every kind, no weaker mode for "unimportant" files, so there is nothing to forget.

## Per file or per pack

Hash per file. A translation is one file. A surah of one reciter is up to 286 files, and 6,236 for a whole reciter, one line each in a catalog of about 0.5 MB per reciter, read only when the Downloads page opens. A hash per file names the bad file and lets a resume prove the files it already holds. A digest over a whole pack is smaller but loses both, so it was left out.

## One design for every kind

```
DownloadPack      id, kind, title, detail, provider, licence, files[ url, path, sha256, bytes ], processor?
PackSource        reads one catalog file and returns packs         (one per kind)
PackProcessor     optional step after the check, for kinds that cannot be used as they arrive
FileFetcher       moves the bytes
PackInstaller     fetch, check, process, move into place, in stages that are saved (see Processing)
DownloadCenter    the queue and the state of every pack, for the screens
DataProvider      who gave it: name, address, what they gave, the thanks line
License           id, short text, long text, address
```

Nothing above the sources knows about translations. A new kind is: a script function that writes its catalog lines from the manifest, a `PackSource` of about thirty lines, an entry in the list of kinds that says where its files land and which processor it needs, and one row in the Downloads page. The installer, the queue, the screens, the animation, the thanks and the licence display are shared.

| Kind | Pack | Files | Provider | Processing | Lands in |
| --- | --- | --- | --- | --- | --- |
| Translation (now) | one translation | 1 file, 0.9 to 2.5 MB | Tanzil | none (read as it is) | `translations/<id>.txt` |
| Audio, one surah of a reciter (next) | surah N of reciter R | 1 to 286 mp3 files | Islamic Network | none | `Audio/<reciter folder>/` (the folder the player reads today) |
| Audio, per-surah recitation (dev only) | surah N | 1 mp3 and its times file | MP3Quran.net | check that the times parse | `Audio/<folder>/` and `<folder>-timings/` |
| Reciter picture | one picture | 1 image | to be found, licence per picture | cut to the sizes the screens use | `Pictures/reciters/` |
| Adhan voice | one muezzin | 1 or 2 files | to be found | none, or a copy into the notification sound folder on Android | `Adhan/` |
| Tafsir, word by word, Mushaf pages (later) | per work | one or many | QUL, Quran Foundation, others (logins, ask first) | unpack, build a database for search | own folder |
| Font | one font | 1 file | per font | register it | `Fonts/` |

## The options for the shape

| # | Shape | Verdict |
| --- | --- | --- |
| 1 | **One generic pack and a small source per kind** (above) | **Chosen** |
| 2 | One downloader per feature (translations, audio, pictures) | Drop: the installer, resume, check, queue, animation and credits would be written three times and drift |
| 3 | Plugin objects, each kind implements a `Downloadable` interface with its own logic | Drop: more freedom than needed, and every kind could then skip the check |

The folder layout in the code (regrouped 2026-10-10 with `refac`): `core/download/model/` (what a pack is), `core/download/transfer/` (the fetcher), `core/download/install/` (installer, store, queue), `core/download/kinds/` (one file per kind), `feature/downloads/` (the screens). When a folder passes nine files the file-tree skill and `refac` regroup it.
