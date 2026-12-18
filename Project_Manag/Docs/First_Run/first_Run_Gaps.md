# First run: decided and still open

*What the first-run design decided, and what is still unknown or unproven, each with what to do. A gap leaves this page the moment it is closed: the rule goes to the page that owns it, and long evidence to [Investigation](../Investigation/Downloads/tanzil_Text_Evidence.md).*

## Decided

The owner asked for the answers to be found without asking (2026-11-01); the recommendations were followed. They are listed once so the questions do not come back, each with the page that owns it.

- Figtree and Newsreader (0.5 MB) stay in the app, so the first frame is right; the other fonts leave. [The plan](first_Run_Plan.md), table.
- The surah, juz and page tables (`quran-data.xml`, 77 KB, no Quran text, unchanged since 2010) stay: the first frame, the surah list and the check of every saved place and of the text need them offline. The plan, table.
- The reading pack is not held by "Wi-Fi only" at the first start: the setting is off until the reader turns it on. [The reading pack](reading_Pack.md), "At start".
- The default pack is the Arabic text and the search text, with the default Arabic font (Amiri Quran, OFL) and the translation `en.sahih`; the other three translations that shipped become ordinary downloads. The plan, table; the font is FR5, the translation FR7 (it ships until then).
- The Indo-Pak text is a pack of its own from the link Quran_Resources holds, FR8 in [the overview](linker_First_Run.md); no door is left open here.
- The Settings screen "Text check" stays as "check my text again" and says what it can: it checks the shape, not the letters (FR7).

## Still open

| Gap | State | What to do |
| --- | --- | --- |
| tanzil.net as the single door for every new install. | Not known: its capacity, its terms for an app that fetches on every install, an outage plan. The licence is read (any app may use the text if Tanzil is named and linked and the notice is kept); the translation downloads already use this host. | A letter to Tanzil about the load belongs to the owner and goes with the other unsent letters (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`). Until then: the stopped card and a retry, no copy of ours. |
| The address carries `agree=true`. | Tanzil reads it as accepting its Terms of Use. The app keeps what the terms ask for (the text unchanged, the notice, the credit and the link; `License.kt`), but nobody agreed by hand. | Name it in the same letter. |
| The Indo-Pak text source (FR8). | The King Fahd Complex's own site did not answer from our machine; the file we hold is a JSON from a GitHub mirror, and QUL needs a login the app cannot use. | The source and its terms are Quran_Resources' to decide (`Project_Manag/Docs/External/Providers/Text_And_Fonts/king_Fahd_Complex.md`); the app needs only a catalog entry. Until FR8 the Indo-Pak script ships inside `Quran`. |
| May we host the King Fahd fonts (FR5)? | The fonts' own end-user agreement allows use, copy and distribution unchanged and free, with no converting, subsetting or renaming. The official terms page was never read. | Host them byte for byte with their notice, hashed; ask the Complex in writing if the owner wants certainty (same provider page). |
| A returned connection does not restart a failed first install by itself. | The reader presses Try again, and the next start asks again. | Decide whether a returned connection should restart it by itself. |
| The page and the loader bar share the inset of the navigation bar. | The page gives the inset up the moment the bar shows, which can make the page hop by the height of the bar when the bar appears or leaves. The desktop host has no system navigation bar, so no picture shows it. | Check on a device; a smooth fix animates the consumed inset. |
| Backup and restore. | The backup rules exclude the external domain. Not proven: what a restore does to the installed pack. | Prove on the emulator that a restore leaves "not ready" and the app installs again. |
| Low storage and a killed install. | A cut or shortened answer is fetched whole again, a file changed on the phone is not read and the marker is written last; the stopped card is under flow test. Not proven on a device. | Run on a device with the storage filled, and one with the process killed between the two files. |
| The cost of building the Quran in memory on a mid-range phone (parse, fold of the search text). | Not measured; today it happens at every start. | Measure once on the phone before and after FR7. |
| iOS. | No Mac here. `MainViewController.kt` passes no `downloads`, so an iOS start without the text stops with a descriptive error. The code is common, the same installer. | Waits for hardware, with the other items that do. |

## Pages that change with FR7

- [Quran text boundary](../Decisions/quran_Text_Boundary.md): the text is checked at install on the phone, not at build; the sentence that names the build changes.
- [Asset import](../Architecture/asset_Import.md): what the build still imports (the tables, the UI fonts, the images) and what it no longer does (the texts).
- Quran_Resources, `Project_Manag/Docs/Descr/what_We_Hold.md`: the row "Inside the app, from others" empties.
- [Asset delivery](../Decisions/asset_Delivery.md): the one install the app starts by itself.
- [Testing](../Setup/testing.md): the seam that installs the pack first (`ReadingText`, `PlatformServices.quranTextStore`).
- [How downloads are built](../Architecture/downloads.md): the file whose size is only a hint, and the check that judges it.
