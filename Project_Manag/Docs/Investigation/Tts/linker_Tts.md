# Text to speech (TTS)

**Paused, 2026-10-29:** the owner chose to skip TTS for now, inshallah. Nothing here is queued; the pages stay as the record.

**Owner request, 2026-10-29:** speech made from text gets its own place in the investigation area. We write down what we get here first. When something works well, inshallah, its stable parts move into the main docs and this folder keeps the evidence behind them.

- [Translation audio (English first)](translation_Audio.md): a TTS voice (OpenRouter, HeyGen Voice Turbo) reads an imported translation ayah by ayah, so our own audio exists where only the Arabic recitation does today. First test: Saheeh International, surah 112, two voices. The 8 clips exist and sounded very good, but the free listing cannot carry a whole translation.
- [Licences for translation audio](licences.md): the four layers (our code, the translation's words, the voice output, the free listing that ends 2026-11-30), what was read and what is still open, for the owner's decision of fully open audio: public-domain text and a local open-weight voice instead of the HeyGen free listing.
- [Local LFM3 speech samples](../lfm3_Speech.md): the owner's local Arabic, German and English comparison with the LFM3 model. It sits one level up for now and may move into this folder later.
- **Recordings that already exist (2026-12-16):** QuranEnc offers 13 translations read aloud, one MP3 per ayah, under a policy that allows apps (Quran_Resources, `Project_Manag/Docs/External/Providers/Collections/islamic_Content_Association.md`). EveryAyah and Al Quran Cloud have a few more. Weigh them before making speech ourselves when TTS resumes.
- **Outside this repo:** the multi-model TTS repo (`01_Text_2_Speech`) owns the Kokoro investigation and the note on HeyGen's own API allowance (`heygen_Tts.md`). It is not copied here, so the facts stay in one place.

## Separate from Audio timing

[Audio timing](../Audio_Timing/linker_Audio_Timing.md) has audio and lacks timestamps (Whisper on Cloudflare). Here the text exists and the speech is missing. The two share no code, no key and no results.

## Rules for this folder

- The Quran text and every translation stay exactly as imported ([Quran text boundary](../../Decisions/quran_Text_Boundary.md)). Speech is generated from them, they are never edited for the voice.
- Each round of runs gets its results written the same day: voices, what the owner heard, errors, what it cost in allowance.
- A fact that holds up goes to the page that owns it (feature description, asset category, credits) and this folder links to it instead of repeating it.
