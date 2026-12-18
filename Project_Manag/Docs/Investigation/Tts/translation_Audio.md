# Translation audio (English first)

**Paused, 2026-10-29:** the owner chose to skip TTS for now, inshallah. Nothing runs and nothing is queued. The notes below stay as the record so the work can resume where it stopped.

**State when paused, 2026-10-29:** the first 8 clips exist (surah 112, `bram` and `nadine`, free model) and sounded very good to the owner. The free listing cannot carry a whole translation (50 requests a day, ends 2026-11-30), and the owner chose fully open audio, so the clips stay a quality reference and the open route (public-domain text, a local open-weight voice) is on [Licences](licences.md). Its first test (Kokoro on Pickthall and, like for like, on Saheeh, surah 112) is generated and waits for the owner's listening. This is a separate project from [Audio timing](../Audio_Timing/linker_Audio_Timing.md): there we have audio and lack timestamps (Whisper), here we have text and lack speech (TTS). No Whisper and no Cloudflare is involved.

## The idea

The Arabic recitation exists. The translations have no audio. A TTS voice reads each imported translation ayah by ayah, so a reader who wants to listen in English gets our own English recitation. The owner decided on 2026-10-29 that audio we synthesize ourselves is ours and may be hosted by us. Compression (Opus) and hosting come after the first listening, inshallah.

## First test

- **Text:** `en.sahih` (Saheeh International), surah 112, 4 ayahs. It is the English translation the app ships (Translations (Quran_Resources, `Project_Manag/Docs/Internal/Categories/translations.md`)).
- **Brackets:** in this surah `en.sahih` has one ayah with a bracketed insertion (two bracket characters), so the bracket question is tested for real. Other English files: `en.ahmedraza` and `en.hilali` have it in two ayahs, `en.sarwar` in one, the other 13 files (twelve translations and the transliteration) in none (checked 2026-10-29).
- **Voice and model:** `heygen/heygen-voice-1-turbo:free` (the free listing, not the paid one, see the results log) through OpenRouter's [speech endpoint](https://openrouter.ai/docs/api/api-reference/tts/create-speech), ten voices (`nadine`, `tabitha`, `bram`, `gareth`, `noelle`, `meredith`, `sabrina`, `lucian`, `weston`, `vincent`). The page does not say which are male or female, listening will.
- **The text is not changed.** It is sent exactly as imported, brackets included, and the receipt keeps only hashes, never the text. If the brackets sound wrong, a spoken-form copy would be a separate derived text and needs the owner's explicit yes first: a translation is never edited ([Quran text boundary](../../Decisions/quran_Text_Boundary.md)).

## Run it

The script is `Code/Development/Speech/Translation_Audio/speak.py` (`uv run`). The default is an offline preview that prints the exact text of each request and sends nothing:

```sh
uv run Code/Development/Speech/Translation_Audio/speak.py \
  --translation en.sahih --surah 112 --voice bram nadine --out Local_Data/Speech/Translation_Audio/sahih_112_first
```

To send, the key is injected from `Code/Secrets/openrouter.toml` (fnox, age, recipients: this machine and g12, the same as `assets.toml`; both files stay on javPc outside git since the repository went public, 2026-12-11). The same command gets `--execute` behind `fnox exec`:

```sh
fnox exec -c Code/Secrets/openrouter.toml -- uv run Code/Development/Speech/Translation_Audio/speak.py \
  --translation en.sahih --surah 112 --voice bram nadine --out Local_Data/Speech/Translation_Audio/sahih_112_first --execute
```

Store, inject and "stored value is encrypted" were verified on 2026-10-29 with a fake value in a scratch file. Only the owner supplies the real key, and nothing prints it.

What the script guarantees: the translation file is checked against `assets_manifest.json` first; one request per ayah and voice, one second apart, no retry, no redirect; an answer is accepted only with Content-Type `audio/pcm;rate=44100;channels=1`, a whole number of 16-bit samples and an `X-Generation-Id`; the raw `.pcm` and a playable `.wav` copy are written read-only and never overwrite; any other answer is a hard error. Output goes below `Local_Data/Speech/Translation_Audio/`, which git ignores.

## Run it with Kokoro (the open route)

`kokoro_speak.py` in the same folder hands the exact text of one ayah at a time to the TTS repository's generator, which owns the model cache and its requirements (eSpeak NG, CUDA 12, see `Project_Manag/Docs/Investigation/Kokoro/local_Generation.md` in the TTS repository). It needs no key and no network once the model files are cached. The default is an offline preview, `--execute` runs it. On this machine the generator is at `/home/jav/Schreibtisch/Javed/0_Right_Sirat/1_Code/02_Online_Presence/05_Content/02_Audio/02_TTS/01_Text_2_Speech/Code/Kokoro/generate_Narration.py`:

```sh
uv run Code/Development/Speech/Translation_Audio/kokoro_speak.py --translation en.pickthall --surah 112 \
  --voice am_michael af_bella --generator <path to generate_Narration.py> --out Local_Data/Speech/Translation_Audio/pickthall_112_kokoro
```

Use `--language en-gb` with British voices. Each ayah is written once to `Input/<SSS><AAA>.txt` exactly as imported (the generator trims only the whitespace around it), then one WAV per ayah and voice is made, read-only, with a receipt that holds hashes and durations but no text.

## Results log

**2026-10-29, first attempt (surah 112, `bram` and `nadine`, 8 requests): rejected, and it was my mistake.** HTTP 403, `Key limit exceeded (total limit)`, `$0.00 of $0.00 used; does not reset`. The script had used `heygen/heygen-voice-1-turbo`, which is the **paid** listing ($0.000004 per input token). The pasted OpenRouter doc is headed "(free)" but gives that id without the `:free` suffix, and the key's own total limit is $0, so the paid model was refused. Nothing was billed and nothing was retried. (An earlier note here claimed a free model does not skip the key's limit. That was wrong, it had never been tried with the free id.)

**Diagnosis, same day:**
- `GET https://openrouter.ai/api/v1/models?output_modalities=speech` lists both ids: `heygen/heygen-voice-1-turbo` ("HeyGen: HeyGen Voice Turbo", price 0.000004) and `heygen/heygen-voice-1-turbo:free` ("HeyGen: HeyGen Voice Turbo (free)", price 0). The plain `/models` list hides speech models (456 listed, 689 with `output_modalities=all`).
- The doc's own example with `:free` returns HTTP 200 with the same key and its $0 limit, so no limit needs raising.
- `GET /api/v1/key` is read-only: `limit`, `limit_remaining`, `is_free_tier: true` and `free_model_daily_requests` (50 per day, 16 used at the first check). Leave out its `label` when printing, it holds part of the key. `GET /api/v1/credits` showed `total_credits: 0` and `total_usage: 0.04`; where that usage came from is not known.
- Format: the service answers 400 to `mp3` (`HeyGen Voice only supports response_format "pcm"`) although the doc lists it. A pcm answer carries `Content-Type: audio/pcm;rate=44100;channels=1` and the docs say 16-bit little-endian. Checked on the clips: mean about -25, peak below full scale, no clipped samples, so the samples are signed. The same text and voice gave identical bytes twice.

**2026-10-29, first run (surah 112, `bram` and `nadine`, free model, pcm):** 8 of 8 clips in `Local_Data/Speech/Translation_Audio/sahih_112_first/<voice>/<SSS><AAA>.wav`, 2.27 to 3.20 s each, no errors. The receipt keeps hashes, generation ids and durations, no text. Ayah 1, the one with the bracketed insertion, is the longest in both voices (3.20 s `bram`, 2.99 s `nadine`) although ayah 3 has almost the same number of characters and takes 2.27 s. Only listening can say how the brackets and the quotation sound. **Listening verdict (owner, 2026-10-29): sounds very good.**

**2026-10-29, Kokoro test (surah 112, `am_michael` and `af_bella`, `en-us`, GPU):** 16 clips, no errors: Pickthall (the public-domain candidate) and, for a like-for-like comparison with HeyGen, Saheeh International, both for private listening only. Each clip is 1.56 to 2.41 s, 24 kHz mono 16-bit WAV. One run of 8 clips took 26 s including 8 start-ups of the generator. Sample checks: no clipping except 2 samples in one clip (the bracketed ayah, `af_bella`). Kokoro plays about 3 dB quieter than HeyGen (RMS about 2,300 against 3,300 to 4,300), so turn it up before comparing. Six joined listening files (each system and text, four ayahs with 0.7 s pauses) are in `Local_Data/Speech/Translation_Audio/listen_112/`. **Listening verdict: pending (owner).**

## Not known yet (Gap)

- How far the free allowance goes: 50 free-model requests per day on this key (see the results log). That fits surah 112 with a few voices, but a whole translation is 6,236 ayahs per voice, about 125 days at that rate, so the free tier is for experiments only. How the allowance can be raised is not checked yet.
- Licences: who may do what with the output, whether a translation's licence allows an audio version, and the free listing's end date (2026-11-30). All of it is on [Licences](licences.md). Settle it before any clip is hosted.
- The Opus step: the clips are 44.1 kHz mono 16-bit PCM, a good source to encode Opus from directly, with no second lossy step. Not tried yet.
- What the paid listing would cost for whole translations: $0.000004 per input token, but how the service counts tokens for speech is not verified, and the owner has not decided to spend anything.
- Pronunciation of names and Arabic terms inside translations, and how the voice reads the brackets: only the owner's listening can tell.
