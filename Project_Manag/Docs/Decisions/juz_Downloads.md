# Decision: juz downloads share verified recording files

A6 implementation, 2026-10-25. The owner asked for autonomous feature work using existing verified recordings and the current design. The reading checkpoint is `778843b`; shared-file ownership was committed as `a3fffd6` before the juz UI. No new recording source, resource acquisition or original asset change is needed to define a juz from the existing ayah-file catalogue and imported metadata.

## Options

Scores are engineering judgments for the existing installer, not performance measurements.

| Option | Score | Tradeoff |
| --- | --- | --- |
| Queue every complete surah touching the juz | 5/10 | Reuses today's ownership unchanged, but can download hundreds of unrelated ayat for a juz boundary inside a long surah. That needs a different user-facing promise and wastes storage/data. |
| Give each juz a separate copy of its audio files | 3/10 | Simple isolation, but a surah and its juz duplicate the same recording bytes and the player needs multiple lookup paths. |
| **One verified file location, with explicit ownership by installed and unfinished packs** | **9/10, chosen** | Exact juz membership, reuse of existing bytes and one player location. Requires safe shared-file claims, publication and removal before offering overlapping packs. |

## Storage prerequisite

At checkpoint `778843b`, `DownloadStore.remove` deleted all paths of a pack, and `PackInstaller.takeBackPlacedFiles` moved unmarked files into that pack's staging. Those behaviors were valid for exclusive paths and unsafe for overlapping juz/surah packs. The shared-file implementation now replaces them; its durable contract and verification are in [download architecture](../Architecture/downloads.md#shared-files-and-explicit-requests).

The common store owns claims, receipts, locking, conflict checks, reuse and reference-safe release. That behavior is documented once in the architecture above. Juz packs add group membership; they do not own a second cache or transfer queue.

## Intended tree

```text
core/download/
  install/
    DownloadStore.kt, PackInstaller.kt, DownloadCenter.kt, AtomicFiles.kt
    SharedFiles.kt                    # shared identities, claims and reference-safe release
  kinds/
    RecitationPacks.kt                 # existing surah catalogue
    JuzPacks.kt                        # exact metadata spans, original PackFile references
feature/reciters/                      # existing rows/asks and a purpose-grouped juz view
```

Keep every file below 300 code lines and inspect the tree before any move. Refac is for supported file/symbol moves; new ownership behavior must be implemented explicitly. The [asset acquisition lifecycle](../Architecture/asset_Acquisition.md) owns the general download contract.

## Pack and UI boundaries

Use `juzSpan` from the imported metadata; never infer boundaries from text. Select the existing checked ayah files within those parts and include only a required existing lead-in recording where the player needs it. Files keep their original URL/hash/size and the player's existing `Audio/<reciter>/…` path. Preserve all provider/secondary-source and licence information. Current public-release permission gaps remain in the register (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`); this feature does not clear them.

The reciter screen's 375×667 Light baseline rated 8/10 on 2026-10-25. Its composition is retained, with a Juz downloads route using the existing rows and consent/progress/removal sheet. Sizes name total bytes or an upper bound, because verified shared files are reused. A juz is not ready until every required file is verified. Surah, juz and whole-recitation state agree with the same disk data. Native playback/removal and the source regressions require their own evidence; do not treat compiling them as execution.

Keep **availability** separate from **ownership**. A fully covered surah can be available through requested juz downloads without creating an unrequested ownership receipt that would unexpectedly keep its files after the juz is removed. A borrowed ready pack explains that its recordings are kept by other downloads and offers no misleading removal action. Removing an explicitly requested pack releases its receipt; other groups retain the shared files they need, with that consequence explained before removal. The existing manager and player must not claim that shared files disappeared.

## Playback dependencies and existing installations

The catalogue still records exactly the existing source ayah files. `RecitationPacks` now includes the same original 1:1 file as a shared dependency of every surah except 1 and 9, matching `PlaybackQueueBuilder`. Previously an individually downloaded surah could be marked ready while its required lead-in was missing. Each juz similarly includes that file only when its span opens a surah that needs it. No audio is generated, cut or rewritten.

An older surah receipt that omits the required lead-in cannot declare the expanded pack ready. Get verifies and reuses its existing files, obtains the missing dependency only after consent, then writes the current receipt. There is no automatic background download after an update.

The eight catalogue voices each expose 114 surah groups and 30 juz groups, 1,152 groups in total. These are references to the existing 49,888 unique audio files, not new audio or duplicated on-disk copies. The MP3Quran voice remains unoffered here until its separate catalogue/timing work is complete.
