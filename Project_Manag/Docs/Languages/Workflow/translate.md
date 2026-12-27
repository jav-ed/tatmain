# Translate

*The steps from an English sentence to a checked translation. They are the same for a person and for an agent.*

1. **Read the rules.** First [every language](../Rules/every_Language.md), then the page of the language in `Per_Language/`. Its word list wins over any other word for the same thing.
2. **See what is missing.** `./gradlew :shared:generateWords` writes `shared/build/reports/words/missing.txt`: how many sentences each language has, and every key it lacks. Beside it stands a page per language (`de.md`) with English and the translation next to each other.
3. **Take one subject at a time,** for example `prayer/times.json`. Read the whole English file and its notes, and look at the screen. A sentence alone is easily misunderstood.
4. **Write the same file in the folder of the language,** with the same keys in the same order. Say what the sentence means the way a native speaker would say it. Keep every name in braces, and move it to where the language wants it.
5. **Leave out what you are not sure of.** The app shows English there, and the report keeps it on the list. A guess looks finished and nobody finds it.
6. **Build.** An unknown key, a wrong name in braces or a missing plural form stops the build and names the sentence.
7. **Look at the screens** in that language, at normal and at large text size: is anything cut, and does it sound right in its place?
8. **Have it read** by someone who speaks the language. The side-by-side page from step 2 is made for that. Put each correction into the word file, and the rule behind it on the language page under "Learned".

When a new word for a recurring thing is chosen, it goes into the word list of the language page in the same change.

## Many sentences at once

For a new language, or after a change that brought many new sentences:

```bash
uv run Code/Development/Languages/translate.py sheet tr            # everything Turkish lacks; add prayer or prayer/times for a part
uv run Code/Development/Languages/translate.py fill tr             # brings the filled lines into the word files
uv run Code/Development/Languages/translate.py count
```

The sheet is `Scratch/Languages/<tag>.sheet`: the key, the note for the translator, the English, and an empty line to fill. A line left empty stays missing and shows English. A wrong key or name in braces is named, and then nothing is written. A counted sentence needs all its forms.

## What waits for the owner

Sentences that hold a dua ("May Allah ...", "JazakAllahu khairan") are not translated into Urdu by an agent: the wording comes from the owner. `missing.txt` lists them, and they show in English until then.
