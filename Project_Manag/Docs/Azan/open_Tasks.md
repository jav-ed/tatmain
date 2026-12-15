# Azan: open tasks

The work on prayer times and the adhan that is still to do, by part (owner, 2026-12-03: each topic keeps its own open tasks in its folder, and an agent's task file only points here). A feature's definition and whether it is built stay in [Features](features.md); the open feature rows of prayer times and the calendar are in [Open features: Prayer and calendar](../Descr/Features/Open/prayer_And_Calendar.md). What needs the owner's ear or answer is written in [Owner checks](../../Live_Working/Owner_Checks/linker_Owner_Checks.md) and only linked here. A finished task leaves this page.

## Adhan voices

- **Better recordings.** The 117 Islamweb recordings await written permission for direct downloads and the owner’s [listening choices](../../Live_Working/Owner_Checks/to_Hear.md). See [correspondence](../../Live_Working/Emails/letters.md) for the submission status.
- **More sources, then a wider search:** what TvQuran, MP3Quran, Assabile and the Haramain publish as adhan, each with its terms; each source gets a provider page with its fact block in Quran_Assets (`Project_Manag/Docs/Providers/`).
- **Drop the poor Commons voices** once better ones are in; the owner's ear decides which.
- **AlAdhan listening review.** Ahmad al-Nafees is the chosen default. See [remaining listening checks](../../Live_Working/Owner_Checks/to_Hear.md).
- **Audio processing:** one workflow for the recitations and the adhan (owner, 2026-12-03), owned by Quran_Assets (`Project_Manag/Docs/Audio_Processing/linker_Audio_Processing.md`). The owner allows any processing that makes the sound high end (2026-12-03); parked until the owner starts it.

## Words and phrase times

Deferred until after the early release by the owner on 2026-12-15. The early release focuses on listening and choosing voices.

- **The seven phrases:** the owner reads them once, then each row is approved ([to decide](../../Live_Working/Owner_Checks/to_Decide.md), [words of the adhan](Adhan/Words/linker_Words.md)).
- **The phrase times of seven voices:** the owner hears them ([to hear](../../Live_Working/Owner_Checks/to_Hear.md)); each voice heard right is approved with `phrase_file.py --approve`.
- **The voices without times:** Malmö and aladhan-a2 (doubtful cuts) and Makkah 2013 (no clean pauses). Later: times marked by ear, or the voice shows the quiet list for good.
- **Islamweb's voices:** timed with `phrase_times.py --islamweb` once chosen and allowed.

## The adhan screen

Built so far ([screens](screens.md), "The adhan"): the screen with the prayer and its time over the reader's home scene in the sky of the hour, the light of the call, Stop, the head dropped, and the words: the phrase called between the one before and the one after where a voice has checked times, the whole adhan as a quiet list otherwise; and its own settings page with the screen live ("The adhan's settings page"). Pictures first for every part ([DESIGN.md](../../../DESIGN.md)); option pictures of the first round in `Scratch/Design/Doc_References/Adhan/`.

- **More backgrounds and effects for the settings page** ([screens](screens.md), "The adhan's settings page"). The owner wants the choice wide: four drawn places are built ([drawn places](screens.md#drawn-places)); more effects follow, each hosted by us where it is downloaded.
- **The settings page with TalkBack on a phone.** The labels and the order read well on the emulator (the preview is one line, then Back, the grip and the tabs, each choice named), and the sound tab works there with the real voices; the emulator has no TalkBack, so hearing it once on a phone is left.
- **The drawn places on a phone.** Built and public ([screens](screens.md#drawn-places)); one download from our server and a call on a phone are left.
- **On-device call check.** Verify the scheduled call in the foreground, the notification tap with Tatmain in the background and Stop on a physical phone. See [playback](Adhan/adhan_Playback.md).
- **Large text and a wide window.** The settings page holds at the largest text (the phrase called stands alone, the tabs and the sheet scroll). On its side, a sheet that was open in portrait stays open and covers the screen it shows (the home's picture page shares it): in a short, wide window the choices could stand beside the screen instead of over it (`ChoicesSheet`). The call screen itself in a wide window is still to be pictured.
