# Azan: open tasks

The work on prayer times and the adhan that is still to do, by part (owner, 2026-12-03: each topic keeps its own open tasks in its folder, and an agent's task file only points here). A feature's definition and whether it is built stay in [Features](features.md); the open feature rows of prayer times and the calendar are in [Open features: Prayer and calendar](../Descr/Features/Open/prayer_And_Calendar.md). What needs the owner's ear or answer is written in [Owner checks](../../Live_Working/Owner_Checks/linker_Owner_Checks.md) and only linked here. A finished task leaves this page.

## Adhan voices

Start with [Adding an adhan voice](Adhan/add_A_Voice.md) when reviewing a new recording or replacing one. The guide will change as we learn.

- **Next listening review.** Confirm the complete call by Hafiz Mustafa Özcan. See [the remaining AlAdhan listening check](../../Live_Working/Owner_Checks/to_Hear.md). Ahmad remains the default.
- **A clearer Fajr recording.** Look for a complete call with a clean opening. Malmö’s opening has a cough. See [Fajr sources](Adhan/adhan_Voices.md#the-search-of-2026-12-03).

- **Better recordings.** The 117 Islamweb recordings await written permission for direct downloads and the owner’s [listening choices](../../Live_Working/Owner_Checks/to_Hear.md). See [correspondence](../../Live_Working/Emails/letters.md) for the submission status.
- **The colleague's plan for better recordings (2026-12-15):** 15 to 25 very beautiful recordings, at least five good Fajr ones.
  - **Sources, researched (2026-12-16):** Assabile's 259 adhans (allowed under our stance; the list beside its provider page), TvQuran's 12 with 4 Fajr, AlAdhan (its forum allows bundling), and new names from dethar's search (Ahmed Khalaf, the Quba Mosque muezzins, Nasser al-Qatami). All in Quran_Resources: `Project_Manag/Docs/External/Providers/Recitations/` (assabile, tv_Quran), `External/Providers/Collections/islamic_Network.md`, `External/Open_Source/Sources/adhan_App_Sources.md`. Still open: MP3Quran and the Haramain.
  - **Choose the best:** listen through these and find the Fajr ones by ear (Assabile marks none).
  - **My recordings:** the reader adds their own file; it stays on their phone, so no permission is needed. Not started.
  - **Recordings made for Tatmain:** a muezzin records a regular and a Fajr adhan for us. Not started.
- **Drop the poor Commons voices** once better ones are in; the owner's ear decides which.
- **Recording quality.** Review Ahmad al-Nafees's proposed grade with the owner. Assess each further copy before timing it and look for a better source where needed. Quran_Resources, `Project_Manag/Docs/Internal/Categories/Adhan/linker_Adhan.md`, holds the grading guide and recording reviews.
- **Audio processing:** one workflow for the recitations and the adhan (owner, 2026-12-03), owned by Quran_Resources (`Project_Manag/Docs/Internal/Audio_Processing/linker_Audio_Processing.md`). The owner allows any processing that makes the sound high end (2026-12-03); parked until the owner starts it.

## Words and phrase times

Public use of the draft wording and timings still needs owner review. The [listening player](Adhan/listening_Player.md) supports reviewing the word starts offline.

- **The seven phrases:** the owner reads them once, then each row is approved ([to decide](../../Live_Working/Owner_Checks/to_Decide.md), [words of the adhan](Adhan/Words/linker_Words.md)).
- **The phrase times of six voices:** the owner hears them ([to hear](../../Live_Working/Owner_Checks/to_Hear.md)); each voice heard right is approved with `phrase_file.py --approve`.
- **Malmö and aladhan-a2.** Their automatic phrase cuts were doubtful. Check the word-level drafts before deriving phrase boundaries for the scheduled call.
- **Islamweb's voices:** timed with `phrase_times.py --islamweb` once chosen and allowed.

### Word by word

The [wording and approval rules](Adhan/Words/linker_Words.md) apply separately to wording and timing.

1. **Check phrase boundaries.** Resolve the discrepancy with the automatic phrase draft before approval. The source list and alignment rules are in Quran_Resources, `Project_Manag/Docs/Internal/Categories/Adhan/timings.md`.
2. **Use approved timings in public playback.** Check approval, recording identity, caption alignment and speech exclusions before enabling a revision. Keep audio usable without timings and report mismatched files explicitly.
3. **List the public drafts.** Quran_Resources’s `Project_Manag/Docs/Setup/static_Hosting.md` links the public index and explains versioned corrections. The owner chose the app’s ISL-C 1.2 for our timings only. In Tatmain_Web's Resources section, explain coverage, source, format, licence and corrections, link the files and consider a listening demo once audio use is settled. Keep the provider's audio out of the timing download.

## The adhan screen

See the [shared adhan player](Adhan/listening_Player.md) for what is available.

- **Du’a after the adhan.** Explore an optional “Listen to the du’a” action after a complete scheduled adhan. Keep it silent until chosen. Exclude stopped or interrupted calls, tests and voice previews. Check the [short du’a register](../Dua/Short_Duas/linker_Short_Duas.md) for approved wording and confirm recording permission before offering audio.
- **The settings page with TalkBack on a phone.** The labels and the order read well on the emulator (the preview is one line, then Back, the grip and the tabs, each choice named), and the sound tab works there with the real voices; the emulator has no TalkBack, so hearing it once on a phone is left.
- **The drawn places on a phone.** Built and public ([screens](screens.md#drawn-places)); check a fresh scene download and offline reuse on a phone.
- **Large text and a wide window.** The settings page holds at the largest text (the phrase called stands alone, the tabs and the sheet scroll). On its side, a sheet that was open in portrait stays open and covers the screen it shows (the home's picture page shares it): in a short, wide window the choices could stand beside the screen instead of over it (`ChoicesSheet`).

## Prayer times

- **Diyanet, Europe above 60° north.** The method gives no times there, because the joint calendar keeps day and night at least 5 hours long by a rule we have not matched (Trondheim and Tromsø tables). The same short-night rule probably moves Oslo's sunrise and Fajr by up to 7 minutes around midsummer. Work it out from Diyanet's tables of Trondheim, Tromsø and Oslo ([calculation methods](Prayer_Times/calculation_Methods.md)).
