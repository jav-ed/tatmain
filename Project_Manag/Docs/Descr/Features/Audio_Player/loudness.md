# One loudness for every voice

*Why a recitation, a translation and the next reciter are heard equally loud, how a voice gets its number without anybody setting it, and where the code is.*

## What the listener meets

- A translation is as loud as the ayah recited before it, and a change of reciter does not send the hand to the volume. There is no setting for it.
- A voice gets **one gain for everything it says**, so the strong and the quiet places of a recitation stay as they were recited. A gain that follows the sound all the time was dropped for that reason.
- The recordings are never changed, not on the phone and not on a server; only what is heard is.

## The level (2026-12-23)

Every voice is brought to **-14 LUFS**, the level of YouTube and Spotify. The owner's measure was Ahmad Al Nufais, with leave to adapt him too when that makes sense. It does: he is louder than most (-12.5; the middle of all 110 voices is -13.9), and the peaks of the translations already touch full scale. Raising them to him would press their peaks down by more than 3 dB for up to 12 % of the time; at -14 it is 0 to 3 %. So he comes down by 1.5 dB and they rise by 4 to 5. Changing the files instead was dropped: it would mean hosting other people's recordings.

## Where the numbers come from

- **A voice of the catalogue** is measured on the computer and its number ships with the app. After adding a voice run `uv run Code/Development/Speech/Loudness/measure.py`: it measures every voice that has no record yet and writes `MeasuredVoices.kt`. The records, one per voice, and how they are measured belong to Quran_Resources (`Project_Manag/Docs/Internal/Audio_Processing/voice_Loudness.md`).
- **A voice that is uneven in itself** (surahs recorded at different times, 5 to 16 dB apart) is set by its loudest surah, so nothing gets too loud; its quiet surahs stay as quiet as recorded. The even voices keep a small rest for the same reason: in surah 36 the English reading is 2.7 behind Ahmad Al Nufais, the German 1.3. A number per surah would even both out, but needs about 100 recordings measured per voice ([open](../Open/listening.md)).
- **A voice without a number** is measured by the phone while it plays. After two minutes its loudness is known, kept, and used from the next start of the player on, never in the middle of a recitation.
- No voice is changed by more than 8 dB, or the noise of an old recording would be raised with it.

## In the code

- `core/audio/loudness`: `LoudnessMeter` (how loud), `Leveler` (louder or quieter, a peak is turned down before it comes), both without any knowledge of reciters or of a platform, so other sounds can use them; `VoiceLoudness` (the level and what is known of each voice), `MeasuredVoices.kt` (written by the script from the records), `LoudnessStore` (what the phone learned).
- `androidApp`, `audio/loudness/LevelingProcessor.kt` puts it into ExoPlayer. At every border between two recordings ExoPlayer lets the last one run out and names the next, so the gain changes exactly there, and the last milliseconds the leveler holds back are never lost (`LevelingProcessorTest`).
- The same calculation in Python: Quran_Resources, `Code/Sound/loudness.py`. A change is made in both; `LoudnessTest` holds them together with the numbers of `Code/Development/Speech/Loudness/reference.py`.
- On a phone: `Code/Development/Device_Checks/Player/heard_level.py` reads how loud each voice really comes out while the app plays. The same passage calculated from the recordings should differ by the same amount; it does to about 1 dB.
- iOS and desktop play the recordings as they are.
