# Thanks: how it should be

*Written on 2026-10-11 from the gaps of [Current state](current_State.md), before the code was changed. It follows [PRODUCT.md](../../../PRODUCT.md) (calm, dignified, high-end, Arabic and right to left first) and [DESIGN.md](../../../DESIGN.md). The words follow [Thanks and du'a](../Brand/thanks_And_Dua.md) and the [natural voice](../Brand/natural_Voice.md). The tasks are on the [linker](linker_Thanks.md).*

## The idea in one line

**Thanks leads, the facts follow, the law waits behind a tap.** A reader who opens the page should feel they were looked after by people, and only then, if they ask, read what the licences say.

## The three places and what each is for

| Place | Its job | The reader's question |
| --- | --- | --- |
| **The sheet after a download** | The moment of gratitude. Short, warm, one thing to read. | "Whose work did I just take?" |
| **The credits page** | The complete, honest record. Grouped by what was taken, one block per source. | "Who made what is in this app?" |
| **The reciter page** | The answer for one voice, near the face. | "Whose voice is this, and whose photograph?" |

Each answers its own question at the top. None of them makes the reader look for it.

## The credits page

### Order and groups

**Since 2026-10-30 the page is a tree** ([the plan](credits_Tree.md)): what is written here about the deep card is the **hub**, the groups below are the seven **kinds** that open from it (each on its own page, a list of reciters where the kind is a list of people), and the anatomy of a source block is unchanged.

The page title, then **the deep card of the page** (changed 2026-10-22, [the record](../Design/Navigation/credits_Privacy_Page.md)): the Arabic word of the name as imported, the name, and the one line of thanks to everyone in the serif of the entries; under it what the name means and "Read the ayah". Then **seven groups by what was taken**: the Quran text, the recitations, the pictures of the reciters, the pictures of the home, the fonts, the prayer times (the calculation and the list of cities) and the software. Each group has a hairline above it and a heading in the gold label style (`PageSection`), which a screen reader hears as a heading. Blocks inside a group are set apart by room (32 dp), not by lines, and a group has 48 dp above its hairline, so the page reads as groups of people and not as rules.

### One source block (the anatomy)

In this order, always:

1. **Who**: the name of the source, an entry in the serif (22 sp, so the sources can be found by running an eye down the page), a heading for a screen reader, with no word alone on its last line and no break after a hyphen (`NameText` with `noWidow = true`, which was `CreditText` until 2026-10-22).
2. **Thank you**: the thanks sentence in the **size of the text** (body), in the main color, set without a widow (`NoWidowText`: the last two words stay together and "Ar-Rahman" is never split at its hyphen; Compose on the desktop does not balance lines, so the glue is in the drawn text and the text a screen reader hears is the plain sentence), so the du'a never ends with a word alone. It is the point of the page, so it is never fine print.
3. **What was taken**, and by whom made: caption lines, secondary color. Plain facts only.
4. **The terms**: the short line always shown (caption). The long text (a licence in full, the fine print) sits behind "Read more" with its own label ("Read the terms", "Read the licenses"), so the taps can be told apart and the long text never pushes the thanks away. A licence text is shown **with the same words and only the line breaks the screen decides** (`unwrapParagraphs`).
5. **A list** if the block needs one (the translators with their language), set in the face of the translation (Nastaliq for Urdu).
6. **Where**: a link. At least 44 dp tall, the accent color, underlined, with the arrow that says it leaves the app. The address shows without `https://`.

### The words

- **The thanks** comes from `thanksWords` and nowhere else. An Islamic institution gets the du'a, everyone else a plain "Thank you, X." A person is thanked plainly. The King Fahd Glorious Quran Printing Complex (an Islamic institution by the owner's table, but not a provider yet) is said with the flag set in the code and a comment that points at the table.
- **The line to everyone** at the top is a plain "Thank you to everyone whose work is in this app.", because it also reaches people and companies, and the du'a is only for Islamic institutions. (The page said "JazakAllahu khairan to everyone" before, which was the du'a words for everyone. The owner decides if he wants it back, see [to decide](../../Live_Working/Owner_Checks/to_Decide.md).)
- **No status of ours** on a page for the reader. "For development only until we have asked" is a fact of the project, not of the reader, and it lives in the register (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`) where the release gate is. The page says the plain fact: "This site states no terms for its recordings."
- **No claim a licence does not give.** Nothing is added to what the sources say.

### The pictures

A credit is shown **with the photograph it is for**: a 64 dp portrait (the same one as the list uses) and next to it the reciter's name, "Photograph by X", the plain thank you, and two links: the licence (its name, opening the licence text) and "Picture page" (opening the file on Wikimedia Commons). A picture in the public domain has no licence link, only the words. The two links stand in one line and go under each other where the room is too narrow (a phone of 320 dp, or a large display size). The percent codes of the address are never shown. The author's name is its own text, so an Arabic name needs no tricks to sit right.

## The reciter page

At the **top**, in the details under the face and above the 114 surahs: where the voice comes from (the same sentence as the sheet says, with the extra source for Muaiqly's four ayat) and, when there is a picture, "Photograph by X, licence." The end of the list says nothing more.

## The sheet

- **Ask** (before the download): the size and **whose work it is**: "986 KB from Tanzil (tanzil.net), made by Sherif Ahmeti." (not only an address), also set without a widow.
- **Just installed**: the alhamdulillah in gold, **then the thanks** (body, no widow), then the source line (caption), then the buttons. The thanks follows the alhamdulillah at once.
- **Installed (later)**: the same order, so the sheet does not change its mind between the two visits.
- **The translator** is not thanked by name here. This is the owner's question ([to decide](../../Live_Working/Owner_Checks/to_Decide.md)); the sheet names the translator in the facts line as before.

## Accessibility and the craft floor

- Group headings and block names are headings for a screen reader.
- Every link and the "Read more" rows are at least 44 dp tall (the minimum of the app).
- Text sizes and colors are the tokens of the theme; nothing on these pages picks its own. Light, Dark and the wide window hold (the reading column stays 640 dp).
- Icons from Lucide only (the arrow of a link is Lucide's external-link).
- The motion is the existing one: the slide and the turning arrow of "Read more", nothing new, and it follows the reduced-motion setting of the app.

## What it must never look like

- A wall of grey: every block the same weight, the thanks the quietest thing in it.
- A legal notice: the licence text before the thanks, or in full by default.
- A logo wall: a provider's own mark is never used; there is none to ask for.
- Cheering: the thanks is calm. No confetti, no stars for a credit (the star is overused already).
- A du'a for a company. The test that holds the rule is `InstallWordsTest` and the credits tests.

## What each gap became

| Gap | Decision | Where |
| --- | --- | --- |
| C1, C8 | Groups with headings, blocks set apart by room (since 2026-10-30 each kind of the tree is a page of its own) | `CreditCategoryScreen.kt`, `source/SourceBlock.kt` (`CreditGroup`) |
| C2 | The thanks is the second line of a block, in the body size | `source/SourceBlock.kt` |
| C3 | Licences behind "Read the licenses", words unchanged, lines unwrapped | `BuiltWithCredits.kt`, `source/LicenceText.kt` |
| C4 | The status words are gone from the page, the fact stays | `Reciter.kt` (`AudioSource.credit`), `CreditReciterScreen.kt` |
| C5, C12 | A row per picture with its portrait and two links | `PictureCredits.kt` |
| C6 | The author's name is its own text | `PictureCredits.kt` |
| C7 | The translator's name in the face of its translation | `source/TranslatorList.kt` |
| C9 | Links 44 dp tall with the arrow | `source/LinkText.kt` |
| C10 | Headings for a screen reader | `source/SourceBlock.kt`, `PageSection.kt` |
| C11 | Not done: the page lists what the app can use, not what is on this phone. Written as a later task | [linker](linker_Thanks.md) |
| S1, S2 | Thanks before the source, no widow and no split Ar-Rahman | `PackPhases.kt`, `NoWidowText.kt` |
| S3 | The owner's question, not changed | [to decide](../../Live_Working/Owner_Checks/to_Decide.md) |
| S4 | The ask names the provider | `InstallWords.kt` (`askWords`) |
| S5 | Left to the star audit | [feature queue](../../Live_Working/feature_Queue.md) |
| R1, R2, R3 | Source and photograph credit in the details at the top | `ReciterScreen.kt` (`Facts`) |
