# Recognition models

Models that write down what they hear in a recitation. For us they only give rough anchors: which ayah is recited about when. All are on Hugging Face (`huggingface.co/<name>`) unless it says otherwise; read 2026-11-30, none run here. What is not helpful: [set aside](set_Aside.md).

| Model | Built on, size | Error its maker reports | License | Verdict |
| --- | --- | --- | --- | --- |
| **`Abdou/quran-asr-tiny`** | Small Conformer, 16 million, 19 MB; Hafs and Warsh | 6.9% of words on recordings of many kinds, 1.8% on studio reciters | MIT | **First look**, inside quran-word-align ([alignment](alignment.md)) |
| **`tarteel-ai/whisper-base-ar-quran`** | Whisper Base, 74 million, the most used of all; from 2022 | 5.75%; **8.7% and the best of eight in the Tadabur paper**, ahead of models up to 95 times its size | Apache-2.0 | **Keep**: old, yet still good and free. Writes words into silence |
| `naazimsnh02/whisper-large-v3-turbo-ar-quran` | Whisper large-v3-turbo, 809 million | 1.18% on EveryAyah | Apache-2.0 | **Keep** |
| `muhdur/tilawi-fastconformer-quran` (code `github.com/Tilawi/quran-asr`, MIT) | FastConformer, 88 MB, runs on a phone; says which ayah is recited | 599 of 600 studio clips identified | CC BY 4.0 | **Keep**: good for finding the ayah |
| `mohammed/fastconformer-quran-ar` | NVIDIA FastConformer, 115 million; also live | 0.14% on EveryAyah validation data | CC BY 4.0 | **Keep** |
| `rabah2026/wav2vec2-large-xlsr-53-arabic-quran-v_final` | wav2vec2, 315 million; writes Uthmani letters | about 4% known, 6% unknown reciters | Apache-2.0 | **Keep**, not needed now |

## Following a live voice

Another job than timing a recording (a person recites, the app follows). Listed so that it is not mixed up with times.

| Software | What to know | Verdict |
| --- | --- | --- |
| **TajweedFormer V4** (Quran Lab) | On the device, Kotlin SDK. Page: Quran_Resources, `Project_Manag/Docs/External/Providers/Speech/quran_Lab.md` | **Keep** for a recitation check; not for timing recordings in bulk without their written approval |
| **Tilawa 2** | Open models of 25 and 68 MB, CC BY 4.0. Page: Quran_Resources, `Project_Manag/Docs/External/Providers/Speech/tilawa.md` | **Keep**: the open second way |

## Announced, to look for again

The [Tadabur site](https://fherran.github.io/tadabur/#models) lists two larger models as "Coming Soon", without a date: **Tadabur-Whisper-Medium** (on Whisper Medium) and **Tadabur-Whisper-Large** (on Whisper Large V3). They will inshallah come; on 2026-11-30 its Hugging Face page (`huggingface.co/FaisaI`) held only the Small one and an embedding model. Voltaro Studio decided on 2026-11-30 to train a successor of quran-asr-tiny. Project pages: Quran_Resources, `Project_Manag/Docs/External/Providers/`.

## Why the numbers cannot be compared

Each maker measures on other data, mostly on recitations of the ayat the model learned from. A student project shows the effect on one model: 0.33% on familiar data, 4.46% on surahs it never heard. The ayat are a closed set, so a model can know the words by heart and write the expected one where the reciter said another or repeated himself. For anchors that is fine; for judging a recitation it is not. The one comparison on the same recordings that was found, the Tadabur paper, shows that tuning on recitation matters more than size (Quran_Resources, `Project_Manag/Docs/External/Providers/tadabur.md`).

Whisper also gives times only roughly and can write words into silence (both seen in [our runs](../full_Yasin_Run.md)), so an [alignment](alignment.md) step follows.
