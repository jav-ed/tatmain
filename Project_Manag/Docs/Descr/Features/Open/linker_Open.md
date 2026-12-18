# Open features

The central backlog of work still wanted in Tatmain, grouped by what the reader does. Each row names only the unfinished part, its existing feature ID and what stops it. The [catalogue](../linker_Features.md) owns feature definitions and built behavior; the linked topic docs own the calculations, sources and implementation decisions. This backlog was reconciled with the catalogue, the old feature queue and Scratch task notes on 2026-10-24. It is a planning inventory, not a claim that every feature has been checked again on a device.

**Open** means implementation remains with no recorded external blocker. **Waits** names a required source, permission, owner answer or device. **Later** means deferred or an idea awaiting selection. A catalogue level such as Core or Next is a product priority, not authorization to start it. Existing IDs are retained; Home H6 and H8 belong to the home plan, while N1 to N12 here refer to the navigation/search catalogue, not the separate design pass.

**Owner scope update, 2026-10-27:** the current media selection is enough; further catalogue and portrait expansion is paused. The [current reciter catalogue](../../../Assets/Reciters/current_Catalogue.md), [adhan sources](../../../Azan/Adhan/adhan_Voices.md) and portrait record (Quran_Resources, `Project_Manag/Docs/Internal/Categories/Reciter_Pictures/linker_Reciter_Pictures.md`) own the selected resources and their evidence. All selected reciters have normal surah downloads; adhan downloads, previews and per-prayer playback have shared/Android implementations, and portrait galleries support up to five reviewed photographs with individual credits. The source-verification worker is stopped; unselected evidence is retained without changing app choices. This is a scope decision, not a permanent product cap or completion of the remaining rights, listening and platform checks. Those remain under their owning records and Platform and verification. The coordinate time-zone helper stays parked.

## By purpose

- [Reading and search](reading_And_Search.md): word selection/copy options, script choices and the Mushaf page reader; names the source and text-integrity boundaries. N5 search, R7 translation sizes and R12 backwards reading are built; their remaining device proof is under Platform and verification.
- [Listening](listening.md): streaming/cache, word timings and conditional catalogue performance work. Further media expansion is paused. Bounded playback and exact shared-file juz downloads are built; device evidence is under Platform and verification.
- [Study and duas](study_And_Duas.md): word meanings, tafsir, surah explanations, footnotes, topics and the dua section; makes the missing curated sources explicit.
- [Personal space](personal_Space.md): remaining backup choices and the deferred sync decision. Range notes and passage image sharing are built; native proof stays under Platform and verification.
- [Prayer and calendar](prayer_And_Calendar.md): approval of adhan word timings, time-zone suggestions, custom angles, the compass, fasting and Ramadan. Saved places, per-place adjustments, downloadable adhan voices and Android calendar notices have implementations; their device proof is under Platform and verification.
- [Downloads and settings](downloads_And_Settings.md): remaining resource delivery/release choices, additional asset kinds, first-run downloads, interface languages, and installed-content indicators. Wi-Fi policy, bulk removal and the credits inventory are built.
- [Platform and verification](Platform_And_Quality/linker_Platform_And_Quality.md): home behavior, Mac-dependent iOS work, phone checks, the pending UI test-group verification and the prayer-check harness.
- [Later ideas](later_Ideas.md): wishes without an implementation commitment, with links to their feature definitions rather than a second specification.

## Keeping one list

- Add or update the unfinished part in its purpose page. Keep its feature definition and built behavior in the catalogue.
- When implementation is done, mark the catalogue row Built with its date and remove the open row. If only device proof remains, keep a verification row and link the exact [owner check](../../../../Live_Working/Owner_Checks/linker_Owner_Checks.md); do not describe it as unbuilt.
- Put a required owner answer in Owner Checks and link it from the feature. Keep legal terms and decisions in their owning docs.
- A topic's work tasks that are not feature rows (sources to search, owner checks to follow up, work handed to another session) live in its folder's `open_Tasks.md`, linked first from the topic's linker (owner, 2026-12-03): [Azan](../../../Azan/open_Tasks.md), [Reciters](../../../Assets/Reciters/open_Tasks.md). A feature row stays here.
- Scratch holds only the current session's short task reminder, which points to those pages. The [old Live Working queue](../../../../Live_Working/feature_Queue.md) is a pointer to this folder.
- Design records and their remaining work live in [Design](../../../Design/linker_Design.md). The owner's revised 2026-10-24 direction is owned by [DESIGN.md](../../../../../DESIGN.md); selecting a functional feature here does not itself select a visual redesign.
