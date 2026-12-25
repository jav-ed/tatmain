# Languages of the interface

**Owner decision, 2026-12-25: the app's own words are shown in several languages, first German and Urdu, later perhaps twenty. What is not translated is shown in English.** How to work with it: [Languages](../Languages/linker_Languages.md).

## Where the words lie: one folder per language, then by subject

`words/de/prayer/times.json`. The subjects have the names of the app's features (owner, 2026-12-25). A new language is one new folder, a translator sees a whole language in one place, and every file stays short. The cost: comparing with English means opening two files. The build covers it: it checks keys, names in braces and plural forms, and writes a page per language with both versions side by side, which is what the options below did better.

Dropped:

- **One file per language:** about 1,800 sentences in one file.
- **Subject first, then language:** a new language touches every folder, and each folder holds up to twenty files.
- **Beside the code of each feature:** the translations of one language lie scattered over dozens of code folders.
- **All languages under each sentence,** as `jav_web` does with five: with twenty languages about 36,000 lines.

## In the app, not from our server

All words of one language are about 113 KB, 39 KB compressed (measured 2026-12-25 on the English literals, an upper bound). Twenty languages add about 0.8 MB. From a server each version of the app would need its own set, old sets would have to stay online, and the first screen would be English without a connection. That is not worth 0.8 MB. The server stays for what is large: translations, recitations, pictures.

What is given up: a wrong word is mended with an update of the app, not at once.

## Falling back to English

Our rule is hard errors and no silent defaults. Here the owner wants the fallback, so it is made visible instead: the build lists every missing sentence, and a language marked complete stops the build when one is missing.

## Word files and a generator, not Compose string resources

Compose reads a string only inside a screen or in a suspending call. About half of our texts are made outside screens, for notices, widgets and summaries. So the build writes plain Kotlin from the files: a missing key or a wrong argument is a compile error, and English is there from the first frame.

Dropped: `strings.xml` of Compose for that reason, and translations as Kotlin classes, because a translator should not have to write code.
