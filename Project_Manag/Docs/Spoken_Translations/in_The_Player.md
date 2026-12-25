# Translations in the player

*What the listener meets when a translation is read aloud, the decisions behind it, and its place in the code.*

## What the listener meets

- **One quiet line under the reciter's name** in the player says what is heard: "Hear a translation", "Arabic, then German", "Only German". It opens the page "What you hear"; Options has a row to the same page. Three other ways were drawn and dropped: a row per voice with a switch (it always takes a second row and shrinks the reciter's picture), three words on the face (crowded), only in Options (nobody finds it).
- **The page shows two voices, each with a switch:** the reciter with their picture, and the reader of the translation with the two letters of the language. An arrow between them says that one follows the other, a ring marks who is heard right now, and a few languages stand below, each in its own words. The last voice cannot be switched off without the other coming on, so there is never silence. Three tabs with a list of languages were built first and dropped: the ways had to be read, and nothing showed who speaks.
- **At most four languages are buttons, and "All 15 languages" opens the list** (owner, 2026-12-23): the one heard, the phone's, and those used last. They keep one order, so nothing moves under the finger. The list has a search and looks like the one of the written translations; a tap chooses and leads back, so its rows have the ring of a choice and no arrow. Dropped: a button for every language (four rows of scripts nobody can scan, and it grows with each new one) and only a row that opens the list (two taps for the one or two languages somebody really uses).
- **A choice is heard at once,** from the ayah that plays, so no sample button is needed. Where the new voice must be fetched first, what plays goes on until it is ready. Choosing a language while only Arabic is heard turns the translation on.
- **The Arabic comes first and whole in every turn.** A translation is never laid over the recitation. "Play each ayah 3×" repeats the recitation and reads its translation once; heard alone, the translation repeats.
- **Next and Previous** go from ayah to ayah, never to the translation of the same one.
- **The language offered first** is the one of the translation the reader reads, else English.
- **Where a translation is heard alone,** its reader is named and the two letters of the language stand in the place of a face, because nobody recites. The same holds in the player widget. The lock screen names the reader and shows the scene of the Home without a face. The reader page then offers "Listen from here" for every ayah, also with a reciter whose recording cannot start at one.
- **What cannot be done is said.** A surah whose recording does not say where its ayat end (458 of 10,488 recordings) plays on in Arabic with a note. Ayat a reading lacks, or whose file is gone from its source, are only recited, or left out when it is heard alone, and the note names them ([every case](voices.md#ayat-a-reading-lacks)).
- **A reading may follow another text than the one on the page:** Shaykh Neil Bin Radhan reads Bubenheim & Elyas, while the German text in the app is Abu Rida. The page names what is read.

## In the code

- `core/audio/spoken`: `TranslationVoice` (a kind of its own beside `Reciter`, never one of them), `Heard` (what sounds), `SpokenList` (the file list of a voice, read when it is first heard), `SpokenLibrary`.
- `core/audio/queue/TranslationTurns.kt` puts the readings into the queue. `PlayerState.Playing.turns` says for every item which ayah it belongs to and whether it is a translation.
- The lists are `composeResources/files/spoken/<voice>.txt`: numbers only. On an iPhone, which streams nothing, only downloaded ayat are heard and the player says what is still to download (`SpokenFiles` without a catalogue). Desktop hands the player no `SpokenLibrary`, so the choice is not shown there.
- **A file that is gone** is found while the ayah before it still plays, because the player fetches ahead. The engine then puts a moment of silence in its place (`SilentTurn.kt`): the queue keeps its order, and the recitation is heard to its end. Skipping after the error was dropped, because the error stops the player and cuts off what still sounds.
