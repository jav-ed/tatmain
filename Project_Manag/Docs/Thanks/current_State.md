# Thanks: how it looks today, and the gaps

*Looked at on 2026-10-11 with the offscreen driver (412 x 892 at density 2, Light and Dark, and 960 x 720 wide) and the code of the three views. Method: ⚠️ DEGRADED: single-context. The impeccable `critique` command wants two isolated sub-agents; the owner's standing rule is no sub-agents unless he asks, so one agent did both the design review and the checks, and the web detector was not run (it reads web markup, these screens are Compose). The lens is [PRODUCT.md](../../../PRODUCT.md) (high-end, calm, dignified, Arabic and right to left first), [DESIGN.md](../../../DESIGN.md) and the craft floor of the skill. The target is in [Target spec](target_Spec.md), the tasks are on the [linker](linker_Thanks.md).*

Pictures (ignored by git, in `Scratch/Screenshots/thanks/`): `t3_get0.png` (ask), `s_Light_1_start.png`, `s_Light_2_middle.png`, `s_Light_3_done.png` and the `s_Dark_*` set (the sheet), `r_Light_0_top.png` and `r_Light_1.png` (reciter page), `c0_top.png`, `c1.png`, `c2.png`, `c3.png`, `c_Light_tall.png`, `c_Dark_0.png`, `c_Wide_0.png` (credits).

## The three views and what they do today

| View | Code | What it shows |
| --- | --- | --- |
| **The sheet of a pack** | `PackSheet.kt` (`PackAsk`, `PackJustInstalled`, `PackInstalled` are in `PackPhases.kt` since N11, 2026-10-22) | Before: the size, where it comes from, the terms in one line with "Read more", "Get it". After: the eight-pointed star filled, **"Alhamdulillah, it is installed."** in gold, a grey line with where the data comes from, the thanks (and du'a for an Islamic institution) in body size, then "Read with it" and "Done". |
| **The credits page** | `CreditsScreen.kt`, `InfoSection.kt` | "Sources and credits": the name of the app with its ayah, one line of thanks to everyone, then 14 blocks (Arabic text, Translations, three recitation sources, four ayat from EveryAyah, pictures, software libraries, Lucide icons, three fonts), each a divider, a semibold title and grey caption lines, with a link at the end. |
| **The reciter page** | `ReciterScreen.kt` line 92 | The picture or mark, the name, a short recitation, the details (recitation, 64 kbps, "the ayah that is recited is marked as it is heard") and **114 rows of surahs**; after the last row one grey line: where the voice comes from (and the four EveryAyah ayat for Muaiqly). |

## What is good (keep it)

- **The moment after the download is right in spirit**: one gold line of alhamdulillah, the thanks in the reader's eye before the buttons, the star that fills before the words come in. The words follow the [rule of the du'a](../Brand/thanks_And_Dua.md) and a test holds it.
- **One function says the words** (`thanksWords`), so the sheet and the credits page can never disagree.
- **The credits are honest and complete for what is Quranic**: each source has its licence in plain words, its address, its thanks. No claim is made that a licence has not given.
- **Dark and Light both hold** (the gold, the green and the paper keep their contrast), and the page keeps to the reading column on a wide window.

## The gaps

Ordered by what a reader feels. IDs are used by the tasks and the spec. **Priority** is the critique's: P1 reader hurt or misled, P2 clear loss of the high-end feel, P3 polish.

### Credits page (the biggest gap)

| ID | Gap | Why it matters | P |
| --- | --- | --- | --- |
| C1 | **A wall of grey text.** 14 blocks of the same weight: a semibold title the size of the body and caption lines in secondary grey. No block leads, the eye finds nothing. | The page exists to thank. Today it reads like a legal notice, not like gratitude. High-end is hierarchy. | P1 |
| C2 | **The thanks is the least visible thing in its block.** The "JazakAllahu khairan, Tanzil. May Ar-Rahman accept..." line is caption grey, indistinguishable from "License: ...". | The one sentence the owner cares most about is styled as fine print. The sheet shows it in body size, the page should too. | P1 |
| C3 | **Licence full texts inline, with hard line breaks.** The ISC and MIT texts of Lucide run 70 lines, wrapped by the source at 80 characters and again by the screen, so every line breaks twice (`c2.png`); one paragraph is in capitals. | Ragged, hard to read, and it pushes everything below it away. | P1 |
| C4 | **Internal status leaks into a reader's page.** "This site states no terms yet, so the recitation is for development only until we have asked" (MP3Quran.net, EveryAyah). | It speaks in our project's words to the reader and reads as if the app were unfinished. The status belongs in the register (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`), the page says the plain fact. | P1 |
| C5 | **The pictures block is a text dump.** Five reciters, each a sentence with name, licence, an address with `%27` percent codes and the thanks, and none is tappable but the last. The pictures themselves, which we hold, are not shown. | The credit for a photograph is shown **without the photograph**. The addresses cannot be opened or read. | P2 |
| C6 | **Names in Arabic script sit inside English lines** ("photograph by أحمد زين, CC BY-SA 3.0", "Thank you, آيات."). Checked on the screenshot: the comma and the full stop land on the right side, because the line starts with a Latin letter. | It works by the luck of the first letter. A line that begins with an Arabic name, or a name next to a number, would break. A name is better as an element of its own than as a piece of a long sentence. | P3 |
| C7 | **The Urdu translator's name is drawn with the wrong font** (`c0_top.png`: "Urdu · جالندهری" shows a stray stroke). The line uses the Latin face, the Nastaliq font is not applied. | A visible defect in a Muslim app on the page that names the translators. | P2 |
| C8 | **No structure to jump or scan.** Every block begins with a hairline, nothing says what group it is in (Quran text, voices, pictures, fonts, software). | A reader who wants "who made the voice I am listening to" scrolls past the Arabic text, the translations and the licences. | P2 |
| C9 | **Links are tiny.** The address is a caption-size underlined text, the touch area is the text height (about 18 dp, the app keeps 44 dp for everything else it makes tappable). | Hard to hit on a phone; the page's only actions. | P2 |
| C10 | **Titles are not headings for a screen reader.** `InfoSection` draws the title as plain text. | Accessibility floor of PRODUCT.md. | P2 |
| C11 | **The page does not know what is on the phone.** It lists the translations of the app but nothing says "and these you downloaded, from Tanzil" or the voices you downloaded. | The thanks should follow what the reader actually has. | P3 |
| C12 | The text for the author line, the licence and the address is **one concatenated string** (`"$name: photograph by $author, $licence, $page. Thank you, $author."`). | Cannot be laid out, cannot be tested piece by piece, and the long address wraps mid word. | P3 |

### The sheet after a download

| ID | Gap | Why it matters | P |
| --- | --- | --- | --- |
| S1 | **An orphan in the du'a.** "JazakAllahu khairan, Tanzil. May Ar-Rahman accept from them and reward them in this life and the **next.**" breaks to a third line with one word (`s_Light_3_done.png`). | The most important sentence of the app ends with a dangling word. | P2 |
| S2 | **The order is explain, then thank.** The grey line "These files come from tanzil.net, where Tanzil shares the Quran text and the translations. Made by Sherif Ahmeti." sits between the alhamdulillah and the thanks. | The thanks should follow the alhamdulillah at once, and the facts should follow it. | P2 |
| S3 | **The translator is credited only in grey fine print.** Tanzil's licence asks to credit the translator, and the sheet names him in the small line only. | A question for the owner, not a change we make alone: whether the translator is thanked by name here (the rule says a person is thanked plainly, the pack for a recitation thanks the reciter, a translation does not thank the translator). | P2 |
| S4 | **Before the download the provider is an address.** "986 KB from tanzil.net, made by Sherif Ahmeti." names no provider; the name Tanzil first appears after the download. | The reader should know **whose** work they are about to take. | P3 |
| S5 | **The same eight-pointed star** is the picture of every download. The owner called it overused (2026-10-11). | Not a thanks problem alone, the star audit owns it ([star audit task](../../Live_Working/feature_Queue.md)). Noted here because the thank-you moment is where it is most repeated. | P3 |

### The reciter page

| ID | Gap | Why it matters | P |
| --- | --- | --- | --- |
| R1 | **The source of the voice is at the very end of a 114 row list.** Nobody scrolls there, so the page that plays a recitation never says whose it is. | The reader asked "whose voice" and the page hides it below 114 rows. | P1 |
| R2 | **The photograph has no credit near it.** The licence of the picture (CC BY-SA, CC BY) asks for the author to be named; the name is on the credits page only. | A credit that cannot be found from the picture is thin; the licences ask for a reasonable way. | P2 |
| R3 | For Muaiqly the line about the four EveryAyah ayat has the same hidden place. | Same as R1. | P2 |

## Design specificity

The sheet is **authored for this product** (the Bismillah, the star, alhamdulillah, the du'a). The credits page is **interchangeable**: a list of grey paragraphs under hairlines could be any app's open source screen. The gap between the two is the finding. The page that thanks the people whose work the app carries should be the most careful page of the app, and it is the least designed.

## Heuristics (the three views together)

| # | Heuristic | Score | Key issue |
| --- | --- | --- | --- |
| 1 | Visibility of system status | 3 | The sheet is excellent while it runs; the credits do not say what is on the phone (C11) |
| 2 | Match with the real world | 3 | Plain words, the natural voice; the internal status words of C4 are the one slip |
| 3 | User control and freedom | 3 | Sheet closes, page goes back; nothing to jump within the page (C8) |
| 4 | Consistency and standards | 2 | The sheet shows the thanks in body size, the page in caption grey (C2); two places, two weights |
| 5 | Error prevention | 3 | Nothing to prevent here, the du'a rule is a test |
| 6 | Recognition rather than recall | 2 | The source of a voice must be recalled and found at the end of a list (R1) |
| 7 | Flexibility and efficiency | n/a | a reading page |
| 8 | Aesthetic and minimalist design | 1 | The wall of text, the 70 line licences, the unbroken URLs (C1, C3, C5) |
| 9 | Error recovery | n/a | no errors here |
| 10 | Help and documentation | 2 | The licences are there but cannot be read; the long licence text should be one tap away, not in the way |
| | **Total** | **19/32** | Acceptable, with one view (the credits page) well below the standard of the rest |

## What to ask the owner (after the optimization)

Written in [Owner checks, to look at](../../Live_Working/Owner_Checks/to_Look_At.md) when the improved version is ready. The open questions: thank the translator by name in the sheet (S3), whether a provider gets a small mark of ours on the credits page (never its own logo), and whether the credits page should lead with a short "who we thank" list before the details.
