# Licences for translation audio

**Owner decision, 2026-10-29: fully open audio.** Open source, free for the public, inshallah. That rules out two things found below: audio of a text that sits under a non-commercial notice, and the free HeyGen listing. This page is evidence read on 2026-10-29 and what is still open. It is not legal advice, and nothing here is settled in law.

| Layer | What fully open needs | Candidate | Evidence | Open (Gap) |
| --- | --- | --- | --- | --- |
| Our code (`Code/Development/Speech/Translation_Audio/`) | Any open licence | Ours | Python standard library only, no third-party code. | Which licence. |
| The words | A translation that is public domain or openly licensed, taken from a source that says so | Pickthall, Yusuf Ali, and Shakir (USA only) | [Project Gutenberg eBook 16955](https://www.gutenberg.org/ebooks/16955) lists all three as "Public domain in the USA". Its translator years are 1936 (Pickthall), 1952 (Yusuf Ali) and 1959 (Shakir). Our Tanzil copies carry Tanzil's non-commercial notice (Tanzil terms (Quran_Resources, `Project_Manag/Docs/External/Providers/Text_And_Fonts/tanzil_Project.md`)), and Saheeh International, which the app ships, is not an open text. | Outside the USA the rule is often the author's life plus 70 years. By that rule Pickthall and Yusuf Ali are free, Shakir only from 2030 (not checked per country). Yusuf Ali's later revised editions are not covered, only the original. Gutenberg's text was re-proofed against paper copies, so it is a different file from Tanzil's and a new source under the [text boundary](../../Decisions/quran_Text_Boundary.md). The wording is old English. |
| The voice | An open-weight model anyone can run | Kokoro v1.0 | Its model card says Apache-2.0 weights and training only on "permissive/non-copyrighted" audio. `kokoro-onnx` is MIT. The weights already sit in the TTS repo cache. Its docs measured about 4 s on the GPU and about 30 s on the CPU for 33 s of speech, so a whole translation is hours, not weeks. 20 American and 8 British English voices. | The training-data statement is the card's own claim, we cannot check it. It includes synthetic audio from closed TTS models. Quality against HeyGen is untested. |
| HeyGen free listing | Not usable for the full run | none | 50 free requests per day on this key and `expiration_date: 2026-11-30`, so about 1,500 requests at most against 6,236 ayahs per voice. HeyGen's [terms](https://www.heygen.com/terms) give the user the output rights and ask for an AI disclosure, but only in the section for paid-plan users. OpenRouter's [terms](https://openrouter.ai/terms) say output ownership follows each model's own Model Terms, and none were found for this listing. | The 8 clips of `en.sahih` stay as a quality reference. They are not published. |

## What this means

- **Free is not the same as open.** An open licence lets anyone use the audio commercially. That is only ours to give when the text is public domain or openly licensed. The Tanzil route (non-commercial) stays possible for a free-only release, but it is not what the owner chose.
- **Always say it is an AI voice,** whatever the model. It is a reading aid, not a reciter.
- **A pipeline others can rerun.** With open weights and public-domain text, anyone can regenerate or extend the audio. That needs the pinned text file and its checksum recorded, as for every asset.
- **Old English is a real cost.** Pickthall and Yusuf Ali read differently from a modern translation. Listening will show whether that is fine.

## Decisions for the owner (parked with the project on 2026-10-29)

1. Which translation first: Pickthall (free in both the USA and the life-plus-70 countries) or Yusuf Ali.
2. The text source: Project Gutenberg 16955, a new source beside Tanzil. For a private listening test the Tanzil copy is enough.
3. Which licence the audio and the code get (for example CC0 for the audio, MIT for the code).
