# German ayah times

*The German recording is one file per surah. This page says how the place of each ayah in it was found, and how that was proved.*

Made by us for this one reading with the owner's yes (2026-12-22); the Whisper timing work stays on hold. The known words of the translation are looked for in the sound, so no text is written, only milliseconds. Tools in `Code/Development/Speech/Spoken_Translations/`:

1. `letters.py`: how likely each letter sounds, every 20 ms, with `jonatasgrosman/wav2vec2-large-xlsr-53-german` (Apache 2.0). On an MX550 convolutions give no numbers in half precision, so they run in full; about six times faster than the sound lasts.
2. `align.py`: the best path of the known words through these letters over the whole surah. The spoken heading before ayah 1 (about ten seconds) stays outside.
3. `check.py`: an independent proof on the sound alone: is there a pause at every border, and how often is there one a few seconds beside it.
4. `missing_words.py`: finds ayat where words are missing inside the recording itself, by a second model that writes down what it hears. In 15:40 the word that means "except" is gone, which turns the meaning around. Such an ayah is left out like a missing one (`WORDS_MISSING` in `lists.py`) until there is a whole recording of it. What the tool prints is a question, because the reader sometimes follows another wording: hear the place again with the ayat around it before the list changes.
5. `lists.py`: writes the list. A cut keeps the natural pause after an ayah and never clips the first sound of the next.

**Ayat in a file of their own.** The end of Al-Baqarah (283 to 286) is a second file, hosted by us. `letters.py` and `align.py` take its name, `002-283-286`, as they take a surah, on exactly the file that is served; `lists.py --ours` finds the file by the same name and writes its address into the list.

The reader sometimes says another word than the published text; the ayah stays in its place all the same. A sentence he reads on without a pause is cut between two words.
