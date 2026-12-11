# Short duas: decisions and blocks

*What the owner decides, each with the agent's recommendation, and the building blocks if the answer is yes. The options behind each are on the other pages of this folder. On 2026-11-06 the owner answered "go ahead, you decide", so every recommendation below is taken. Two things stay the owner's own word: a row is never final before the owner has read it, and nothing reaches a public build before a screen exists and the owner has seen it. Z-S1 and Z-S2 are built. What is left for the owner is in [to decide](../../../Live_Working/Owner_Checks/to_Decide.md) and [to look at](../../../Live_Working/Owner_Checks/to_Look_At.md).*

## Decisions

| Nr | Question | Options | Recommendation |
| --- | --- | --- | --- |
| 1 | **Do we write a small choice of our own?** The plan says a list of duas is a curation we do not write ourselves (2026-10-30), a rule made for the big lists | (a) Yes, small: the choice, titles, order and plain words are ours, the wording is the hadith's and pasted by the owner. (b) No, wait for a licensed Sunnah list (Z-D6) | (a). A few phrases every Muslim knows, each with a named worth in Bukhari or Muslim; no database of anyone's is copied, so no letter is needed. The plan keeps its sentence for the big lists. |
| 2 | **The first set** | A (5), B (10), C (11), D (with the count after the prayer): [candidates](candidates.md#how-large-the-first-set-is) | B. Rows the owner has not checked stay drafts. |
| 3 | **Who supplies the Arabic** | S1 the owner pastes, S2 a dataset, S4 none: [the wording](marking_Ours.md#the-wording) | S1 now, S2 later as a second pair of eyes. |
| 4 | **File, model, parser** | a second tracked file with its own parser, and a required `origin` on every `Dua`: [marking ours](marking_Ours.md) | Both. |
| 5 | **Does the section go into a public build before the Quran Foundation answers?** Today no public build holds a duas section | (a) Yes, with checked rows only and one credits line. (b) No, the same gate as the Quran.com list | (a), because nothing in it is a provider's. It means the line "Duas" shows in a public build with only these, and today's dua draws from them. Say so if you prefer (b). |
| 6 | **Name and way in** | "Short duas", "Dhikr", "Words to say", "Powerful duas"; a card, a tenth tile, a home slide: [screens](screens_And_Experience.md) | "Short duas", as a card above the nine tiles. |
| 7 | **The counter** | a tap pad, a round button, none; targets only where a hadith names one; the screen kept on | The tap pad, targets from hadith only, no streak, the screen kept on while in use. |
| 8 | **A standing rule in `AGENTS.md`**, so every fresh agent sees it | yes or no; the text below | Yes. |
| 9 | **The wording beside the Quran** | X1, X2, X3: [screens](screens_And_Experience.md#the-wording-and-the-quran-telling-them-apart) | X2 now, X3 after pictures. |
| 10 | **Who reads the words of ours** | the owner reads every line of ours before a row is `checked` | Yes: nothing of ours reaches a reader unread. |

Decision 8 is rule 12 of [AGENTS.md](../../../../AGENTS.md), written on 2026-11-06.

## Building blocks

One block at a time, each shown by pictures and checked before the next, if the answer to decision 1 is yes. "Z-S" stands for the short duas; the first page, Z-D9, belongs to [the redesign](../Redesign/blocks_And_Decisions.md#building-blocks).

| Id | Block | Needs | Proof owed | Tests worth writing |
| --- | --- | --- | --- | --- |
| Z-S1 | **Built 2026-11-06. The model and the reader:** `Origin`, `origin` on every `Dua`, `virtue` and the optional `count`, `OwnDuasParser` (two blocks) with `OwnDuaRules` and the release gate, made-up rows only. The data file and its loading are wired with the screens (Z-S4) | decisions 1 to 5 | every target compiles; the hard stops name the row | three tests of ours and one of the join ([the code page](code_And_File_Tree.md#tests-worth-writing)), green |
| Z-S2 | **Built 2026-11-06. The marking:** the `ours` folder with its header lines and pointer readme, `ours_check.py`, `ours_import.py` with the paste sheet and its template, `ours_file.py` (the shared rules), the register, rule 13 of `AGENTS.md` | Z-S1, decision 8 | the check green, then red on each planted mistake with the right sentence; `layers.py` | `ours_selftest.py`, five checks of the scripts |
| Z-S3 | **One phrase and the counter** | Z-S1, decisions 7 and 9 | the pictures and the filmstrip listed under [proof owed](screens_And_Experience.md#proof-owed-before-the-owner-is-told-it-is-done); an emulator walk | the counter's rules as one pure function |
| Z-S4 | **The list and the card on the first page** (the check that every topic has an emblem, `requireTopicEmblems`, stays on the provider's list: the category of ours is shown by the card, not as a tile, so it needs no emblem) | Z-S3, Z-D9 | the same pictures for the list and the card; the search by Latin name | the search by Latin name |
| Z-S5 | **The duas of the Quran by reference:** a card that opens `everyday-duas` and `powerful-duas` | Z-S4, the provider's list in the build | one picture; the card absent where the list is | none |
| Z-S6 | **The count after the prayer** (33, 33 and 34, or the form the owner picks) | Z-S3, the hadith numbers | the filmstrip of the hand-over from one phrase to the next | the sequence |

## What the owner does

1. Said "you decide" (2026-11-06), so decisions 1 to 10 follow the recommendations; any of them can still be changed.
2. Opens the hadith numbers of [candidates](candidates.md) on sunnah.com or in a printed edition (the links stand in the sheet).
3. Pastes the Arabic of each phrase into the paste sheet `Scratch/Handoff/short_duas_wording.txt`, which holds the Latin names, the numbers, our lines and an empty line under each `arabic:` (eight phrases are ready; the blessings on the Prophet and JazakAllahu khairan wait for the owner's word), and reads the lines of ours. Then an agent imports the sheet and, on the owner's word, marks each row checked.

## Not in this direction

Long supplications and the morning and evening sets (Z-D6, with the letters), dua audio (D7), a notice for the dua of the day (D8), a search inside the words of the duas, and any other language for our plain words. The gate of the Quran.com list does not change: [the plan](../plan.md).
