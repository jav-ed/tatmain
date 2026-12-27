# Languages of the interface

*The app's own words (titles, buttons, messages) in several languages. English is written first and is the source. German and Urdu are the first two translations, more follow. A sentence that is not translated yet is shown in English. The Quran, its translations and the wording of the duas are not part of this: see the [Quran text boundary](../Decisions/quran_Text_Boundary.md).*

Every sentence lives in a word file, never in the Kotlin code. There is one folder per language, and inside each the same files by subject:

```text
shared/src/commonMain/words/
├── languages.json      the one list of languages
├── en/                 the source
│   ├── shared/         words that several screens use: names of pages, buttons
│   ├── home.json
│   ├── phone.json      what the phone shows of us without starting the app
│   └── settings/
├── de/                 the same files as en/
└── ur/                 the same files as en/
```

The build turns the files into Kotlin, checks every translation against English and stops with a sentence that names the fault. The languages are part of the app, not downloaded. Why it is built this way, and the options dropped: [Languages of the interface](../Decisions/interface_Languages.md).

## How the app chooses

- **On the first open** the welcome asks for the language, before anything else. The language of the phone is selected where we have it. A translation of the Quran in that language is selected with it, if one is on the phone already; German and Urdu are.
- **Later** it is changed in Settings, in the second row, which has a globe so it is found in a language one cannot read. "Like the phone" follows the phone, but only into a complete language.
- **Notices and widgets** are made without the app being open, so Android keeps the name of the language in a small file and speaks it at the start of the process (`SpokenLanguage.kt`).
- **The translations of the Quran** stay a choice of their own. The list offers the language of the app first.
- **Readers from before their language was there** (owner, 2026-12-27): the app follows their phone into its language after an update, and their translation stays. While they read, a card offers the translation in that language that is already on the phone, once. Once it stood there long enough to be read, it does not come back after the next start, answered or not. Nothing is offered to a reader who chose the language of the app by hand, or who reads the Arabic alone (`OfferedTranslation.kt`). To see it in a picture, give the offscreen host `phoneLanguage: de`.

## Doing something

- [Add or change a sentence](Workflow/add_A_Sentence.md): which file it goes into, how to name it, names in braces, counted sentences, notes for the translator, and how the code says it. Read it before writing any text a reader sees.
- [Translate](Workflow/translate.md): the steps from the English sentence to a checked translation, many sentences at once with a sheet, what waits for the owner, and where a correction goes. Read it before writing or changing a sentence in another language.
- [Move texts out of the code](Workflow/move_A_Page.md): for a page that was written with its English in the code. How to find such texts and move them.
- [Add a language](Workflow/add_A_Language.md): the row in the list, the plural rule, the font, right to left, the language page, and when a language counts as complete.

- **Look at the pages in every language.** One command draws the main pages in German and Urdu, about a minute: `uv run Code/Development/Preview/pages_parallel.py Code/Development/Preview/Pages/languages.toml Scratch/Screenshots/languages after`. Look for cut words, English left over, and lines in the wrong order in Urdu. A new language is one more block of pages in [the list](../../../Code/Development/Preview/Pages/languages.toml). The computer picks its own Arabic letters, so the letters themselves are judged on a phone.

## Knowing the rules

- [Rules for every language](Rules/every_Language.md): how a translation sounds, the Muslim words, what is never translated, and the marks and digits.
- [German](Per_Language/german.md): how we address the reader, the word list, and what we learned.
- [Urdu](Per_Language/urdu.md): how we address the reader, the word list, the Muslim words in Urdu script, right to left, and what we learned.

A language page is where knowledge grows. When someone who speaks the language corrects us, the rule behind the correction goes there, so the next translation starts with it.
