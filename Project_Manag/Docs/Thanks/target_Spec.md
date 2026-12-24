# Thanks: how it should be

*Written on 2026-10-11 from the gaps of [Current state](current_State.md), before the code was changed. It follows [PRODUCT.md](../../../PRODUCT.md) (calm, dignified, high-end, Arabic and right to left first) and [DESIGN.md](../../../DESIGN.md). The words follow [Thanks and du'a](../Brand/thanks_And_Dua.md) and the [natural voice](../Brand/natural_Voice.md). The tasks are on the [linker](linker_Thanks.md).*

## The idea in one line

**Thanks leads, the facts follow, the law waits behind a tap.** A reader who opens the page should feel they were looked after by people, and only then, if they ask, read what the licences say.

## The three places and what each is for

| Place | Its job | The reader's question |
| --- | --- | --- |
| **The sheet after a download** | The moment of gratitude. Short, warm, one thing to read. | "Whose work did I just take?" |
| **The thanks page** | The people first, then the complete, honest record behind them. | "Who made what is in this app?" |
| **The reciter page** | The answer for one voice, near the face. | "Whose voice is this, and whose photograph?" |

Each answers its own question at the top. None of them makes the reader look for it.

## The thanks page

### People first (owner, 2026-12-24)

The first page is **Thanks**: the people who made a whole work available, before the reciters and before any kind of thing. It has little text, because it works like a good file tree: the names carry the page, and each opens what stands behind it.

1. **The thanks on the evening sky**, over our painted olive tree: "JazakAllahu khairan" large, "to the people who made this work available." small under it (one sentence and one heading for a screen reader), and the du'a on the paper where the picture ends. Once is enough, because everyone listed is an Islamic institution.
2. **The givers**, one row each: the name in the large serif and a few words on what they gave, set apart by room and not by lines. Their order is typed in `core/credits/tree/Givers.kt`, beginning with Tanzil. A provider with the du'a that has no row there stops the page.
3. After some room: one quiet row for the reciters (three small faces, the default voice first, never a voice that is not offered), and one for **Sources and licences**.
4. **The meadow** under the same tree, which ends the page.

A **giver's page** stands under the leaves of the tree: the name, the thanks and what they gave, each thing in one sentence with its translators and its address. The terms, versions and notices stand whole under Sources and licences. A long list (the reciters, readings in many languages) is a row that opens its kind. **A credit with a condition is never shown in part:** the permission for the Indo-Pak letters of QuranWBW asks for every name, so a row opens the whole of it, and QUD's licence asks for its own words, so its credit stands there whole.

### The olive tree (owner, 2026-12-24)

We rest in the shade of a tree others planted: the picture says what the page is for, so the page needs few words. A plain list of rows was built first and looked like a settings page beside the home.

- **One painting, in the app.** It is our own landscape "Olive tree" of the home, bundled by `Code/Development/Design/Home_Landscapes/thanks_art.py` (about 137 KB, agreed by the owner), so the page is whole without a connection.
- **One place for the drawing:** `feature/settings/about/credits/olive/`. `OliveTree.kt` draws the crown, the meadow, the veil behind the words and the fade into the paper of the theme; `OlivePage.kt` is the page around it. On dark paper the same evening is later and darker.
- **Words on the sky** keep 4.5 to 1 or more, through the veil. The tree mirrors where lines run from right to left, so the words keep the open sky, and it grows with the page up to a limit on a wide window.
- **"Back" stays in reach:** light on the sky, then on a plain bar with the title once the picture has gone. The words on the sky fade out before they reach it. The tree lags a little behind the scrolling, and not at all where the reader removed animations.
- **The navigation bar stays readable:** the rows end on a strip of paper with a soft edge behind it, which gives way when the meadow comes, so the meadow still reaches the edge of the screen.

| Look weighed | Why not, or why |
| --- | --- |
| An olive branch drawn beside the names | Charming, but its leaves crowd the words |
| Only lettering, each name as large as it can stand | Strong, but it shouts, and a long name is small beside a short one |
| The names inside the painting | Hard to read over the leaves |
| **The painting opens and closes the page** | The words have the sky, the names have the paper. **Chosen** |

**Sources and licences** is the complete record by kind, eight of them. It opens with the plain "Thank you to everyone whose work is in this app.", which also reaches people and companies, and ends with what the name Tatmain means.

| Order weighed | Why not, or why |
| --- | --- |
| By kind of thing (the page until 2026-12-24) | The people disappear behind words such as "Fonts", and the page opened with our own name |
| By part of the reader's day (read, listen, pray) | A giver such as the Islamic Network stands there two or three times, so more text |
| The faces of the reciters | Strong to look at, but the ones who made the whole work available disappear behind them |
| **By giver** | Each name once, with a few words. **Chosen** |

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
- **The line to everyone** opens Sources and licences and is a plain "Thank you to everyone whose work is in this app.", because it also reaches people and companies, and the du'a is only for Islamic institutions.
- **No status of ours** on a page for the reader. "For development only until we have asked" is a fact of the project, not of the reader, and it lives in the register (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`) where the release gate is. The page says the plain fact: "This site states no terms for its recordings."
- **No claim a licence does not give.** Nothing is added to what the sources say.

### The pictures

A credit is shown **with the photograph it is for**: a 64 dp portrait (the same one as the list uses) and next to it the reciter's name, "Photograph by X", the plain thank you, and two links: the licence (its name, opening the licence text) and "Picture page" (opening the file on Wikimedia Commons). A picture in the public domain has no licence link, only the words. The two links stand in one line and go under each other where the room is too narrow (a phone of 320 dp, or a large display size). The percent codes of the address are never shown. The author's name is its own text, so an Arabic name needs no tricks to sit right.

## The reciter page

At the **top**, in the details under the face and above the 114 surahs: where the voice comes from (the same sentence as the sheet says, with the extra source for Muaiqly's four ayat) and, when there is a picture, "Photograph by X, licence." The end of the list says nothing more.

### What keeps the text short

- **A source is thanked once on a page**, with the first thing it gave there. The same sentence never stands over every block.
- **A page opens on what its row promised.** "The reciters" begins with the reciters; the source of the ayah times stands under them, and the translations read aloud are a kind of their own.
- **A name is never broken in the middle.** On a narrow phone the names on the thanks page are a little smaller, so the longest still stands on one line at the largest text.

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
