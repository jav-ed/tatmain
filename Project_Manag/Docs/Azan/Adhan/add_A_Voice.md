# Azan: adding an adhan voice

**Working guide, 2026-12-15.** Follow one recording from its source to the voice picker. A muezzin can have several recordings, each with its own opening, ending and permitted uses. Keep one ID per recording. A voice can be ready for listening while its word timings are still a draft.

## 1. Identify the copy

Look up the source in [Adhan voices](adhan_Voices.md) and in Quran_Resources, `Project_Manag/Docs/Internal/Categories/Adhan/linker_Adhan.md`. Use the [repository shortcuts](../../Setup/internal_Repo_Paths.md) to find the checkout. Check previous decisions before fetching anything. A different file at the same address needs another review.

Record the source page, actual file address, title, credited author or muezzin if known, byte count and full duration. Keep the provider's credit separate from an unverified claim about who called the adhan. Check the provider page and permission register in Quran_Resources for the intended use. Permission to link, download directly, host a copy or make an excerpt can differ. Keep unresolved uses out of the catalogue.

## 2. Hear the whole call

Use the **Recording quality** guide in the assets folder above. Reuse earlier findings for the same copy. For a new recording, measure the original and listen from the first sound through the end, including any speech after the call. A short preview can help choose candidates.

- Use the `codex-audio` skill for permitted native listening. Mono PCM is usually enough for the words. Check the original if a channel, a noise or a quiet sound is in doubt.
- Record each phrase in the order heard, including repetitions. Mark uncertain words. Check the opening, both closing takbirs and the final declaration. For a dedicated Fajr call, listen for both additional phrases. Keep other speech separate.
- Compare the source with playback from the proposed start. If the source contains the first word but the player skips it, correct the start. If the source cuts off a word, seek a complete copy.

## 3. Record the decision

Keep the evidence in Quran_Resources under `Project_Manag/Docs/Internal/Categories/Adhan/recordings.md` and the phrase sequence in `Code/Adhan/Quality/reviews.json` where applicable. Distinguish the owner's assessment, the listening grade, completeness and permission. Record only what is known.

| Decision | What to keep or do |
| --- | --- |
| Include | Identify the exact accepted copy, its eligible prayers, reviewed start and credit. |
| Hold | Name the unanswered question and the passage to replay or permission still needed. Link the [owner checks](../../../Live_Working/Owner_Checks/to_Hear.md) when a listening decision is needed. |
| Reject | Keep the source and a short reason. For example, Makkah 2013 ends during the first closing takbir. |
| Replace an existing voice | Review the replacement independently. A complete but noisy recording may remain available by owner choice. For a withdrawal follow [retired recordings](adhan_Voices.md#retired-recordings). Never reuse a retired ID for a different file. |

## 4. Add the accepted recording

Run each command from the root of the named repository. The two existing routes have different checks.

| Route | Edit and verify |
| --- | --- |
| AlAdhan direct download | In Quran_Code add the nine fields documented in [the AlAdhan list](../../../../shared/src/commonMain/composeResources/files/downloads/adhan_aladhan.txt). Run `uv run Code/Development/Assets/Adhan/aladhan.py`. It reuses local files and downloads missing ones. Resolve any size, duration or opening mismatch against the provider copy. |
| Commons recording we host | In Quran_Resources follow `Project_Manag/Docs/Architecture/source_Intake.md` for the original, attribution and any video extraction. Add the reviewed entry to `Code/Adhan/selection.json`. Run `uv run Code/Adhan/catalog.py` to generate the catalogue, then `uv run Code/Adhan/catalog.py --check`. The app imports this catalogue. Publication is a [separate step](../../Setup/asset_Hosting.md). |

For a new provider, establish its permission, delivery, identity checks and credits before adding support. The AlAdhan reader accepts only its own CDN. Keep the audio outside the app package.

## 5. Check what the listener gets

Check the generated list for duplicate IDs, the displayed name, duration after the start offset, credits and eligible prayers. Update affected counts and download sizes in `Code/Development/Preview/Flows/Adhan_Voices/`. On withdrawal, check favourites, defaults, queued downloads, existing installations and scheduled calls.

Check download, preview, pause, replay, prayer selection and offline playback. Hear the beginning and ending on a device. Report which checks actually ran. The [playback guide](adhan_Playback.md) distinguishes a silent preview from native playback and scheduled delivery.

## What can change as we learn

Keep the [open tasks](../open_Tasks.md) separate from this procedure. If a new source or listening check changes the decision, update the relevant step here and keep the evidence with the recording. Update the grading guide in Quran_Resources when the grading criteria change.

For optional highlighting, follow [Words of the adhan](Words/linker_Words.md) and the **Word times** page in Quran_Resources. Use the original recording clock, apply the playback offset once and check joined words by ear. Arabic and Latin share word starts. The meaning belongs to the whole phrase. Keep uncertain timings in draft.
