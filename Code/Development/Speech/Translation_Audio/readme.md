# Translation audio

Reads one surah of a held translation and speaks each ayah. `translation.py` checks the file against the manifest and reads the text exactly as imported, `run_folder.py` gives every run a new folder below `Local_Data/Speech/Translation_Audio/`.
`speak.py` uses OpenRouter's free HeyGen Voice Turbo (needs the key from `Code/Secrets/openrouter.toml` through `fnox exec`), `kokoro_speak.py` uses Kokoro locally through the TTS repository's generator (no key). Both are an offline preview unless `--execute` is given.
The [workflow, commands, results and open questions](../../../../Project_Manag/Docs/Investigation/Tts/translation_Audio.md) and the [licences](../../../../Project_Manag/Docs/Investigation/Tts/licences.md) own the rest.
