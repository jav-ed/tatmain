# Features

*The feature catalogue of the app, one page per area. It starts from the owner's list of 2026-10-08 and completes it with what a good Quran app has, so the owner can accept, cut or move each item. Every row says what the feature does, which data it needs (the data pages are in [Assets](../../Assets/linker_Assets.md)), when it should come (Level) and who named it (From).*

## The product in one paragraph

A Quran app that reads, sounds and feels as good as we can make it, inshallah. The owner named these pillars: an audio player that follows along, a quick jump and search (type `2` then `34` and land on Al-Baqarah ayah 34), favorites, several reading views (Arabic beside translation, Arabic above translation, Arabic only, translation only), font choice, quick switching of translation language and reciter right where you read, clear downloads, a section for duas that opens the Quran at the exact place, tafsir later, word meanings, Makkah or Madinah for every surah, and a natural feeling of following the recitation ayah by ayah. The aim is not "a working Quran app", Alhamdulillah there are many. The aim is the highest quality we can reach in technology, design, UI and UX.

- [Tatmain at a glance](at_A_Glance.md): about one screen of plain lines on what the app does and what it does not do yet, for a store listing, the README, the website or an ad, each line with its IDs. The catalogue stays the source. After a change, `uv run Code/Development/Features/website_drift.py` says where the website's features page and the catalogue disagree.

## How to read the catalogue

- **ID**: a short stable handle (`R3`, `A2`) so tasks, commits and issues can point at one feature.
- **Where a row is**: a big area is a folder. Its linker lists each feature with a status word and links the topic page that holds the row; change that word together with the row.
- **Level**: **Core** means the first release we are proud of needs it. **Next** means right after that release. **Later** means wanted, but it needs research, a bigger data source or a decision first.
- **From**: **Owner** means the owner named it. **Added** means an agent proposed it to complete the list, and the owner decides.
- **Status**: the tables define features and record built behavior ("Built <date>" or "Partly built: what is missing"), sometimes in a separate "Where it stands" table. The initial code audit was 2026-10-09; later dated records take precedence over older wording in the same row. The central implementation backlog is [Open features](Open/linker_Open.md), reconciled on 2026-10-24 and grouped by purpose with explicit blockers. Completed work leaves that backlog and keeps its built mark here. Standards Q1 to Q14 are ongoing quality requirements, not automatically unbuilt features.
- **Needs**: the data or capability behind it. A feature whose data is missing or unclear says so, and the matching row in Needs from the owner (Quran_Resources, `Project_Manag/Live_Working/needs_Owner.md`) or the asset page tracks it.

## Rules every feature follows

- The Quran text is never changed ([Quran text boundary](../../Decisions/quran_Text_Boundary.md)). Anything the app derives from it, such as a search index, word boundaries or a share image, is built beside the text and never replaces it. What is shown is the imported text, byte for byte.
- Our own words (labels, notices, empty states, notifications) speak in the [natural voice](../../Brand/natural_Voice.md) in every interface language.
- A choice the user makes (view, translation, reciter, font) is applied at once and remembered. Nothing needs an account.
- Anything that needs a download says so first, with its size, and offers the download on the spot.

## Areas

- [Open features](Open/linker_Open.md): unfinished implementation and verification, grouped by purpose, including source-gated and deferred work. This replaces the task lists in Scratch and the old Live Working queue; use it to select the next feature.
- [Reading and views](Reading_Views/linker_Reading_Views.md): the reader itself. Ayah view and Mushaf page view, the four layouts of Arabic and translation, fonts and sizes, themes, tajweed colors, markers, the long-press menu on an ayah. Read it for anything about how the Quran looks on screen.
- [Navigation and search](Navigation_And_Search/linker_Navigation_And_Search.md): jumping by typing `2 34`, surah, juz, page and ruku lists, search in Arabic and in translations, deep links, and the way back after a jump. Read it for anything about finding a place.
- [Audio player](Audio_Player/linker_Audio_Player.md): playing, following along ayah by ayah and word by word, choosing and switching reciters, downloading audio, repeat and range modes, background playback and sleep timer.
- [Study tools](study_Tools.md): translations, tafsir (later), word meanings, root and grammar, Makkah or Madinah and the order of revelation, surah introductions, transliteration, similar ayat and topics.
- [Android widgets and Overview](android_Widgets.md) (W1 to W7) covers five home screen widgets, the optional live prayer countdown and the page inside the app.
- [Personal space](Personal_Space/linker_Personal_Space.md): favorites, notes, highlights, the place where you stopped, reading goals, sharing an ayah, backup. Everything that is the reader's own.
- [Duas](duas.md): the duas section, how a dua that comes from the Quran opens the Quran at its exact ayah and returns, and what is needed for duas that are not from the Quran.
- [Settings and downloads](Settings_And_Downloads/linker_Settings_And_Downloads.md): the quick switch panel inside the reader, the settings screen, the downloads manager, first run, interface languages, the sources and credits screen, privacy.
- [Design and quality](design_And_Quality.md): the design language, performance, accessibility, adaptive layouts, offline use, app size and the tests that protect the text. The bar the other pages are measured against.
- [Prayer times and the adhan](../../Azan/features.md) covers calculations, location, the qibla, reminders, scheduled playback, voice selection and synchronized listening.
- [Qibla finder for the website](qibla_Features.md) gives Tatmain_Web the page copy, visual sequence, accuracy limits and release checks for Z9.
- [The Islamic calendar](../../Calendar/linker_Calendar.md): the feature table of its own (C1 to C12): the Hijri date by several countings, the reader's adjustment and the days that matter. The core and the screens are built (2026-10-11): the month page, the days that matter, the choice of the count and the adjustment, and the Hijri date on the prayer page.
- [Later ideas](later_Ideas.md): memorization mode, more widget ideas, sync across devices, hadith links and other wishes that need a decision before they become features.
