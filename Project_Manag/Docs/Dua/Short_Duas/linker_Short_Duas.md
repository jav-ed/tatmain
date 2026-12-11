# Short duas of ours: the options

*On 2026-11-06 the owner asked which duas are the most powerful, said the simpler the better (Alhamdulillah, Astaghfirullah, Subhanallah and their like) and asked for options for a section of them. Because they would be the app's own idea and not a provider's list, they are to be handled so that whoever works on them later can tell at once what is ours and what comes from somewhere else. The owner asked for the technical side (data, comments in the source, the file tree, our documentation) and for the side of the screens and the reader. Options were written first. The owner then said "go ahead, you decide" (2026-11-06), so the recommendations of [decisions and blocks](decisions.md) are taken and the first two blocks are built: the model and the marking. The screens are not.*

**What the section would be.** About ten very short words of remembrance and asking, each with how it is said, a plain meaning, the hadith that names its worth and a counter for saying it again and again. A reader with little schooling can open one, see how it is said and count. It is a small first step toward the duas of the Sunnah (Z-D6 of [the plan](../plan.md)), made by ourselves, so it does not wait for the letters to providers.

**What "ours" means, in one line.** Ours are the choice of the phrases, their titles and order, the plain words around them and the page that works with them. The Arabic of a phrase is the wording the named hadith gives: an agent never types it, the owner pastes it from the hadith and checks it. A dua from the Quran is a reference to its place, as everywhere in the app. [How we tell the three apart](marking_Ours.md).

**The direction, as a mix** (each part is weighed on its own page; the owner decides):

- **Which:** a first set of ten phrases that a hadith of Sahih al-Bukhari or Sahih Muslim names a worth for, growing only as the owner checks each wording ([candidates](candidates.md)).
- **How we know it is ours:** a file of its own in the repository (not in the provider's list), a required `origin` on every dua, a folder named `ours` in the code with `ORIGIN: ours` as the first line of each file, a register page, and a check script that fails with a sentence when ours and a provider's are mixed ([marking ours](marking_Ours.md), [code and file tree](code_And_File_Tree.md)).
- **The screens:** a card on the first page of the duas, a calm list, one page per phrase with a very large counter and the hadith that names its worth, no streaks and no scores ([screens and experience](screens_And_Experience.md)).

**The rule this touches.** [The plan](../plan.md) says a list of duas is a curation we do not write ourselves (2026-10-30). That rule was made for the large lists (the 101 duas of Quran.com, the Sunnah of Hisn al-Muslim), whose choice belongs to a provider or a scholar. The owner then asked for a small choice of our own and let the agent decide (2026-11-06). The answer is yes, small: the choice, titles, order and plain words are ours and the wording is the hadith's, pasted by the owner (decision 1 of [the decisions](decisions.md)). The plan keeps its sentence for the big lists.

**Where it meets the rest of the section.** The first page of the duas (Z-D9) carries the card. Saving a dua with the heart (Z-D14) works for these too, because they are duas with ids that never change. The nine emblems and the movement of the redesign are reused. The public gate of the Quran.com list does not bind these, since nothing in them is a provider's (decision 5).

## Pages of this folder

- [Which short duas](candidates.md): what "powerful" can honestly mean (four kinds of worth, no ranking, no invented number), the five tests a phrase must pass, the ten candidates with the hadith that names each (found on sunnah.com on 2026-11-06, still to be checked by the owner), the duas of the Quran by reference, what is left out and why, and four sizes of the first set.
- [How we tell ours from a provider's](marking_Ours.md): three kinds of content and who may change each, the options for the data (a second tracked file), for the model (a required `origin`), the shape of a row (two blocks: ours and the wording), draft and checked, the register, the check script with the sentences it prints, where the Arabic comes from, and two guards.
- [Code, comments and the file tree](code_And_File_Tree.md): the folder named `ours` in the layers of the app, the tree, the comments to write (the first line of each file, the type, the join of the two files, the release gate), the tests worth writing with their benefit, and the existing files that change.
- [Screens and experience](screens_And_Experience.md): what a reader must manage on the first try, the way in, the list, the page of saying a phrase with its counter (options, rules, what it must never become), the wording beside the Quran, our words for the owner to read, the states and the proof owed.
- [Decisions and blocks](decisions.md): ten decisions with the agent's recommendation (taken on 2026-11-06), the standing rule that became rule 13 of `AGENTS.md`, the building blocks Z-S1 to Z-S6 with the state of each, and what the owner does.
- [The register](register.md): one row for each dua of ours with the hadith its wording comes from and the state of the owner's check; written by the script and never by hand.

## The scripts

In `Code/Development/Duas/`, run with `uv run`; each answers `--help`.

- `ours_check.py`: every check of the marking and of the data. `--list` prints every place of ours, `--release` refuses drafts, `--write-register` writes the register page.
- `ours_import.py`: `--new-sheet` makes the paste sheet in `Scratch/Handoff/`; a plain run moves the wording the owner pasted into the data as drafts, byte for byte (`--dry-run` first); `--approve ID --owner-said "…"` marks a row checked on the owner's word.
- `ours_selftest.py`: proves the import and the checks on made-up rows. `ours_file.py` (the shared rules) and `ours_sheet_template.txt` (the blocks of the sheet) are not run by themselves.

State on 2026-11-06: the model, the reader and the marking are built and checked (Z-S1, Z-S2); the paste sheet waits for the owner's Arabic; no screen of ours exists yet (Z-S3 onward); the hadith numbers were found by search and are still to be checked by the owner. Connected: [the plan](../plan.md), [sources](../sources.md), [the redesign](../Redesign/linker_Redesign.md), [Quran text boundary](../../Decisions/quran_Text_Boundary.md), [honoring the words of Ar-Rahman](../../Brand/honoring_The_Quran.md), [voice](../../Brand/voice.md), [file tree plan](../../../Live_Working/file_Tree_Plan.md), [owner checks](../../../Live_Working/Owner_Checks/linker_Owner_Checks.md).
