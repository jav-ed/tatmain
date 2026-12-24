# Features: Audio Player

Listening is as central as reading. The owner's picture: you play an ayah, its position is marked, and when it ends the next one is marked and plays, the natural feeling of following along. The reciter is easy to switch, and anything that has to be downloaded is shown clearly. Data behind it: audio (Quran_Resources, `Project_Manag/Docs/Internal/Categories/audio.md`). Audio is the hardest asset to license, so the audio providers (Quran_Resources, `Project_Manag/Docs/External/Providers/linker_Providers.md`) and what each allows decide how some of these features are delivered (stream, download by the user, or bundle).

**Owner clarification, 2026-10-27:** ayah-level matching/highlighting is the standard target. Word-by-word matching is an optional next level and must not block it. For generated timing data, manual audio/text/boundary review and logged corrections are mandatory before publication; [timing investigation](../../../Investigation/Audio_Timing/linker_Audio_Timing.md). The Arabic remains unchanged.

## Features by topic

- [The player bar, speed and sleep timer](player_Bar.md): The bar under every screen, how fast a recitation plays and when it stops by itself.
  - A1 Player: Built
  - A22 The recitation waits for you: Built
  - A9 Speed: Built
  - A11 Sleep timer: Built
- [Following along and finding the playing ayah](follow_Along.md): The ayah or word marked while it is recited, and the way back to it.
  - A2 Follow along: Built
  - A3 Word by word highlight: Built
  - A20 Back to the playing ayah: Built
  - A21 Full view for listening: Built
- [Reciters](reciters.md): Choosing a reciter, hearing one before deciding, and what the app says about each.
  - A4 Reciter picker: Built
  - A5 Reciter preview: Built
  - A13 Reciter details: Built
- [Repeat, ranges and skipping](repeat_And_Skip.md): Play modes, skipping by ayat or surahs, and moving to another surah.
  - A8 Play modes: Built
  - A16 Skip by 1, 5 or 10 ayat: Built
  - A17 Skip a surah: Built
  - A18 Next surah of Makkah or Madinah: Built
  - A19 Change over to another surah: Built
- [One loudness for every voice](loudness.md): why all voices are heard equally loud, the level and its reason, and the one command that measures a new voice. Open it when a voice is added or sounds too loud or too quiet.
- [Downloads, streaming and spoken translations](audio_Sources.md): Where the sound comes from: files on the phone, a stream, and a translation read aloud.
  - A6 Downloads: Built
  - A7 Streaming and cache: Built
- [Translations read aloud](../../../Spoken_Translations/linker_Spoken_Translations.md): a topic of its own: the choice in the player, the voices, the ayah times and the open tasks.
  - A14 Spoken translation: Built
- [Background, gapless play and other devices](background_And_Devices.md): Listening with the screen off, without gaps, and on a car, speaker or watch.
  - A10 Background playback: Built
  - A12 Gapless between ayat: Built
  - A15 Car, Cast, AirPlay, watch: Later

## Where it stands (2026-10-08)

A first version listens: Mishary Alafasy and Mahmoud Khalil Al-Husary, from files on the device. The route and what was chosen: [Audio route](../../../Decisions/audio_Route.md).

Each feature's record stands under this heading in its topic page.

| ID | State |
| --- | --- |
| A3, A15 | Not started. |

## Notes for the design

- Two audio shapes exist in the wild: one file per ayah (small, easy to follow along, many files) and one file per surah with a table of ayah times (few files, needs the times). The player must handle both. Which one a reciter has decides how A2 and A12 are built for that reciter.
- Word by word highlight needs timestamps for each word. Only some reciters have them, so A3 shows only where the data exists and never guesses times.
- Audio files are large. Measured samples: ayah 1:1 is 147 KB and the whole of surah 1 about 0.8 MB at 128 kbps. Measured on 2026-10-08 at 64 kbps: Alafasy 860 MB and Husary 1232 MB for every ayah. That is why the base app ships without audio and the downloads manager exists.
