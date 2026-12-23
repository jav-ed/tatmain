# Audio player: Downloads, streaming and spoken translations

Where the sound comes from: files on the phone, a stream, and a translation read aloud. Part of [Audio player](linker_Audio_Player.md).

| ID | Feature | What it does | Needs | Level | From |
| --- | --- | --- | --- | --- | --- |
| A6 | Downloads | Download a reciter whole, one surah, or a juz. Clear progress, size, pause and resume, delete. Offline playback of everything downloaded. Managed in the [downloads manager](../Settings_And_Downloads/linker_Settings_And_Downloads.md). **Built**, including exact juz groups on **2026-10-25**, for the eight catalogue voices. Surah/juz requests share verified original files and required lead-ins; removing one keeps the files another requested group needs. A covered surah can be kept independently while offline. [Juz downloads](../../../Decisions/juz_Downloads.md) owns the contract, upgrade behavior and remaining device proof. | audio files, license that allows it | Core | Owner |
| A7 | Streaming and cache | **Built on Android 2026-10-27:** missing permitted originals stream directly from their pinned provider; a 256 MiB temporary cache reuses verified complete recordings. Waiting/cancel, buffering, Wi-Fi-only enforcement and explicit retry preserve the existing player design. Explicit Get remains a separate verified install. Desktop/iOS adapters and phone acceptance remain open. [Delivery, permissions and native evidence](../../../Decisions/recitation_Streaming.md). | permitted provider and connection, or a complete verified cache | Core | Added |
| A14 | Spoken translation | A translation read aloud in a chosen language. | audio in that language: 15 languages ([Translations read aloud](../../../Spoken_Translations/linker_Spoken_Translations.md)) | Built | Added |
