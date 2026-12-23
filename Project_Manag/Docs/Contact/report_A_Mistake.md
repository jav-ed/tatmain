# Report a mistake in an ayah

*How a person who hears or reads something wrong tells us, in three touches and without typing (owner, 2026-12-23: "if they are finding any issues, they should have a very easy time to reach out to us"). The general way to write to us is [Contact us](contact_Plan.md).*

## What the reader meets

1. **"Something wrong here?"** stands where a mistake is noticed: last in the actions of a held ayah, and under the languages on the page "What you hear" of the player.
2. **"What is wrong?"** offers five reasons in plain words: words are missing, it says something else than the text, the sound is not good, a mistake in the written text, something else. In the player the page keeps the ayah that was heard when it was opened, and arrows lead to the ayah before and after it, because a mistake is often noticed when it is over.
3. **The reader's own email app opens with the letter written:** the reason, the ayah, the reciter, the translation that is read aloud, the written translations with their version, and the version of the app. They can add something and press send.

Where no email app opens, the letter and our address can be copied. An ayah we already know to be missing in a reading says so on the page, so nobody writes in vain ([ayat a reading lacks](../Spoken_Translations/voices.md#ayat-a-reading-lacks)).

## Why this way

| Option | Why not, or why |
| --- | --- |
| Only the page "Contact us", easier to find | The person has to describe the place, and most will not |
| **A letter from the ayah, already written** | Chosen: we know the exact place and can answer |
| One touch sends it directly | Needs a server of ours and sends data out of the app, against the promise that nothing about the reader leaves; nor could we answer |
| A public list on GitHub | Needs an account |

- **Nothing asks for it.** No window, no reminder: the row waits where it is needed.
- **The letter holds no word of the Quran or of a translation,** only the place, and nothing about the reader or the phone. The [Privacy page](../../../shared/src/commonMain/kotlin/com/example/quran/feature/settings/about/PrivacyScreen.kt) says what is in it.

## In the code

`core/contact/report`: `Report.kt` (the reasons, the place, the facts and the letter), `ReportContent.kt` (the sheet over the reader and the page of the player). It lies in `core` because the reader and the player both open it, and features do not import each other. `ReportFlowTest` walks both ways.

## When a letter arrives

A mistake in a recording goes into the record of the voice (Quran_Resources, `Code/Sound/Voice_Gaps/`), then `lists.py` runs. A mistake in a text is told to its source and never corrected by us ([text boundary](../Decisions/quran_Text_Boundary.md)).
