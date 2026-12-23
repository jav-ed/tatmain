# Translations in the player

*What the listener meets when a translation is read aloud, the decisions behind it, and its place in the code.*

## What the listener meets

- **One quiet line under the reciter's name** in the player says what is heard: "Hear a translation", "Arabic, then German", "Only German". It opens the page "What you hear" with the three ways and the languages, each language under its own name with the reader and the translation that is read. Options has a row to the same page. Three other ways were drawn and dropped: a row per voice with a switch (it always takes a second row and shrinks the reciter's picture), three words on the face (crowded), only in Options (nobody finds it).
- **A choice is heard at once,** from the ayah that plays, so no sample button is needed. Where the new voice must be fetched first, what plays goes on until it is ready. Choosing a language while only Arabic is heard turns the translation on.
- **The Arabic comes first and whole in every turn.** A translation is never laid over the recitation. "Play each ayah 3×" repeats the recitation and reads its translation once; heard alone, the translation repeats.
- **Next and Previous** go from ayah to ayah, never to the translation of the same one.
- **The language offered first** is the one of the translation the reader reads, else English.
- **Where a translation is heard alone,** its reader is named and the two letters of the language stand in the place of a face, because nobody recites. The same holds in the player widget. The lock screen names the reader and shows the scene of the Home without a face. The reader page then offers "Listen from here" for every ayah, also with a reciter whose recording cannot start at one.
- **What cannot be done is said.** A surah whose recording does not say where its ayat end (458 of 10,488 recordings) plays on in Arabic with a note. Ayat a reading lacks are only recited, or left out when it is heard alone, and the note names them.
- **A reading may follow another text than the one on the page:** Shaykh Neil Bin Radhan reads Bubenheim & Elyas, while the German text in the app is Abu Rida. The page names what is read.

## In the code

- `core/audio/spoken`: `TranslationVoice` (a kind of its own beside `Reciter`, never one of them), `Heard` (what sounds), `SpokenList` (the file list of a voice, read when it is first heard), `SpokenLibrary`.
- `core/audio/queue/TranslationTurns.kt` puts the readings into the queue. `PlayerState.Playing.turns` says for every item which ayah it belongs to and whether it is a translation.
- The lists are `composeResources/files/spoken/<voice>.txt`: numbers only. A platform without streaming hands the player no `SpokenLibrary`, and then the choice is not shown (iOS and desktop today).
