# First run: how the app starts

*How the app starts when Arabic (Quran) is not in it. Decided by the owner on 2026-11-01 ([overview](linker_First_Run.md)); what is still unknown or unproven is on [the last page](first_Run_Gaps.md).*

## What ships and what downloads

| Part | Size today | After | Why |
| --- | --- | --- | --- |
| Surah, juz and page tables (`quran-data.xml`, no Quran text) | 77 KB | **ships** | The first frame, the surah list and the check of every saved place need them; the file has not changed since 2010. Also the yardstick for the check of the text. |
| Figtree and Newsreader (the interface and the voice of the app) | 0.5 MB | **ships** (default, the owner may overrule) | Without them the first frame shows a system font and then jumps. Plain Latin fonts, no credit needed. |
| Portraits, logo, icons | 0.1 MB | ships | Ours. |
| Arabic text, search text | 2.2 MB | **reading pack** | Tanzil, downloaded from tanzil.net. |
| Default Arabic font | 0.2 MB | **reading pack** | See the font row below. |
| One default translation | about 1 MB | **reading pack** | The reader sees the meaning from the first moment. The other three that ship today become ordinary translation downloads, which exist already. |
| Indo-Pak text and font | 1.6 MB | **its own pack** (FR8), installed when the reader chooses that script | Not everyone reads it. The link it comes from is held by Quran_Resources. |
| Arabic fonts (Amiri Quran; the King Fahd Uthmanic Hafs and Hafs Nastaleeq) | 0.7 MB | **hosted by us, hashed** | Amiri is OFL; the King Fahd licence lets us copy and distribute the font unchanged. What we host gets a hash (Quran_Resources, `Project_Manag/Docs/Decisions/hash_Policy.md`). |

The reading pack is about 4 to 5 MB on the phone. It is plain text on disk: the transfer may be compressed, but nothing is compressed at rest, so there is no decode step and nothing to go wrong between the checks and the inclusion. Today it holds the Arabic text and the search text; the default translation, the Arabic fonts and the Indo-Pak text still ship until FR7, FR5 and FR8 ([overview](linker_First_Run.md)).

## The first start

1. The app opens on the home view. Settings, saved places and the prayer times do not need Arabic (Quran), so they work at once.
2. At start the app asks the store whether the reading pack is **ready**. The marker written last by the installer is the only truth ([how it is built](../Architecture/downloads.md)).
3. If it is not, the app starts the install by itself. This is the one install the app starts without being asked because it cannot do its first job without it; [the first background](../Design/Home/background_Upgrades.md#the-first-background) follows it for a new reader, and the welcome page says so. It is not invisible: the bar is on the home view from the first second. The rule "nothing invisible starts from opening a screen" ([asset delivery](../Decisions/asset_Delivery.md)) stays true.
4. A pack that is stopped, failed or not yet started is one thing for the reader: the place that needs Arabic (Quran) says so, with one action.

The loader shows three steps, downloaded, final checks and inclusion, and says only what happens: no step is held to make it visible, and on a fast line all three pass in a second ([the loader](loader.md)). The checks ask whether what arrived is a Quran text of the shape the app can use, and nothing more, because the app cannot tell what Tanzil changes ([the final checks](reading_Pack.md#the-final-checks)). The screens that need the text keep their title and their way back and say that Arabic (Quran) is being prepared; the rest of the app works at once ([the model split](model_Split.md)). The reader never sees a half text: the Quran model exists whole or not at all.

## Network and failure

- Offline at first start: the home works, and the bar says there is no connection and holds a Try again; the next start asks again.
- The reading pack is about 5 MB and "Wi-Fi only" is off until the reader turns it on, so the first install is not held by it. A reader who restored a backup with it on waits for Wi-Fi, and the bar says so.
- Not enough space: the message names the space needed, from the storage facts the app already has.
- Tanzil is down or answers wrongly: the same stopped card, retry later; there is no copy of ours to fall back to, and no soft fallback to old data. This is the single-door risk the owner accepted with "most assets are downloads".
- The app is killed at any moment: the marker is written last, so the next start sees "not ready" or "ready" and nothing between; a cut file is fetched whole again.

## After the first run

- The text is **never updated by itself**, because we cannot tell that it changed. A new app release can ask for a different edition by name; the reader then sees an ordinary update row, never a silent change.
- "Remove all downloads" keeps the pack and names it among what is kept because the app reads it. Saved places and favorites are numbers, not text, so they never depend on the pack.
- A restore from a backup brings the settings back but not the text; the app then finds "not ready" and installs it (not yet proven on a device, see [what is still open](first_Run_Gaps.md#still-open)).
- The Settings screen **Text check**, which compares the installed files with fingerprints the build wrote, becomes "check my text again" (FR7): it runs the final checks on the installed text and says what it can, that it checks the shape and not the letters.

## Options weighed and dropped

| Option | Dropped because |
| --- | --- |
| Pin the text by hash and size, as for what we host | We do not own the text and Tanzil can change it without a signal; a pin would break the install the day it changes and would give a false sense of control (owner, 2026-11-01). |
| Host the text ourselves so we control it | Against the rule that we host no Quran files and no API of ours. |
| Keep the text in the app and download only the rest | Keeps the shipped checks and the 10 MB; the owner chose a small app. |
| Split the pack by surah and fetch on demand | Many more states and failures for a 2 MB gain; the text is read from any surah, search needs all of it. |
| Compress the text at rest | About 3 MB saved on the phone for a decode step and one more failure mode; the transfer may still be compressed. |
| A fake delay so the three steps can be seen | Dishonest; the loader shows only what happens. |
| Compare the Uthmani and the clean edition to catch a changed letter | The editions spell words differently, so the comparison finds thousands of differences that are not changes ([evidence](../Investigation/Downloads/tanzil_Text_Evidence.md)). |
