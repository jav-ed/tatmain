# Short duas: how we tell ours from a provider's

*The owner's wish (2026-11-06): what is our own idea must be recognisable as ours by whoever works on it later, so that nobody takes it for a provider's data, overwrites it with a refresh or "fixes" what it holds. This page weighs how, for the data, the model, the checks and the documentation. The code and its comments are on [code and file tree](code_And_File_Tree.md). On 2026-11-06 the owner said "you decide", so the recommended option of each part is the one built: the file, the model, the reader of ours, the marking and the scripts (Z-S1 and Z-S2 of [decisions](decisions.md)). The screens come later.*

## Three kinds of content, and who may change each

| Kind | In this section | Comes from | Who may change it |
| --- | --- | --- | --- |
| **Ours** | which phrases, their titles and order, the plain meaning, the line on a phrase's worth, the page and its counter | the app's maker | an agent may propose; the owner reads every word, since a claim about the religion is never a guess |
| **The wording** | the Arabic of a phrase, as the named hadith gives it | a named hadith (collection and number), pasted by the owner | only the owner, by pasting again; an agent never types, retypes, trims or "fixes" it |
| **The Quran** | a dua of the Quran, where one is listed | a reference (surah and ayat); the Arabic and the translation are read from the reader's verified Quran text | nobody ([Quran text boundary](../../Decisions/quran_Text_Boundary.md)) |
| *A provider's, for contrast* | the 101 duas of Quran.com: ids, titles, nine topics, order | the file imported into Quran_Resources | the importer, on a refresh; ours never goes into it |

## Where the difference must show

Seven moments, and each gets a signal that cannot be missed:

| Moment | Signal |
| --- | --- |
| An agent starts a session | a standing rule in `AGENTS.md` (decision 8 of [decisions](decisions.md)) |
| Someone lists the folders | a folder named `ours` in the code, with a pointer `readme.md` in it |
| Someone opens a source file | its first line is `ORIGIN: ours`, and a comment says whose idea it is and who may change what |
| Someone opens the data | `"origin": "ours"` and a `notice` at the top of the file; two blocks in each row, `ours` and `wording` |
| Someone searches | `rg 'ORIGIN: ours'` and `rg '"origin": "ours"'` list every place; `ours_check.py --list` lists them with the rows |
| Someone is about to commit | `ours_check.py` fails with a sentence when ours and a provider's are mixed, or when a wording changed |
| Someone reads the docs | the register in this folder and this folder's linker |

## The data: where the rows of ours live

| Option | What | Verdict |
| --- | --- | --- |
| A. Rows in the provider's file with an `origin` field | one file for all duas | Dropped. The file is held outside git and rewritten by the importer on a refresh, so our rows would be overwritten or lost. The parser reads a fixed set of fields and stops on an unknown one. The difference would hide in a field. |
| **B. A second file in the repository, tracked** | `shared/src/commonMain/composeResources/files/dua/short_duas.json`, small, with its own parser and its own role | **Recommended.** A change to ours is a diff in git. A refresh of the provider's list cannot touch it. The precedent is the table of place names: ours, tracked, with a script ([place names](../../Decisions/place_Names.md)). |
| C. Rows written in Kotlin | constants in a source file | Dropped. The plan's rule is data, not code ([plan](../plan.md)), and Arabic in a source file is where a retype hides. |
| D. A file in Quran_Resources, held like the provider's | | Dropped. Git there tracks only docs, scripts and lists, so ours would not be diffable where the work is done. |
| E. A separate Gradle module | a hard wall | Dropped. A module for a handful of files; the folder name and the check do the same job. |

**Built: B.** The file does not exist until the first wording is pasted and imported, because a row cannot be in it without its wording. **Size.** About ten rows: a few KB. Bundled in the app, so there is no download and no hosting.

## The model: where "ours" sits in the code

Today `Dua` has two kinds, `FromQuran` and `FromSunnah`, and they say where the **text** comes from. Whose **choice** a dua is, is a second axis the model does not hold yet.

| Option | What | Verdict |
| --- | --- | --- |
| K1. A third kind `Dua.Short` | its own fields; every `when (dua)` must handle it | Possible, but hearts, search, today's dua, categories and emblems all take a `Dua`, and a short dua is a Sunnah dua with a count: a second shape for the same thing. |
| **K2. A required `origin` on every `Dua`**, `FromSunnah` reused | `enum class Origin { Provider, Ours }`, no default (as `DataProvider.islamicInstitution` has none); `FromSunnah` gets an optional `virtue` (the worth, which Hisn al-Muslim rows have too) and `count` becomes optional (null = the hadith names no number) | **Recommended.** The compiler forces whoever builds a dua to say whose it is. The provider's parser stamps `Provider`, ours stamps `Ours`. A later provider list of the Sunnah has the same shape and differs only in `origin`. |
| K3. A wrapper `Provenanced<T>` around anything | | Dropped: every use site unwraps it. |
| K4. A type outside the catalog (`ShortDua`) with its own screens | | Dropped: it would not take part in hearts, search, today's dua or the page of all features without a copy of each. |

**Built: K2** (`core/dua/Origin.kt`, no default; the provider's parser stamps `Provider`, the reader of ours stamps `Ours`). `origin` says whose choice the **dua** is. The finer truth (the Arabic is the hadith's, the meaning is ours) is in the two blocks of the file and in [the table above](#three-kinds-of-content-and-who-may-change-each).

## The shape of a row

One file, one role, and a reader of its own: `OwnDuasParser` reads only a file that says `"origin": "ours"`. The provider's file has another form and its own reader, and each stops with a sentence about the other. The reader is strict like the provider's: an unknown field stops the load. `ours_file.py` holds the same rules for the scripts. This shows the shape only; every string is a placeholder, and no real wording stands in our documentation.

```json
{
  "version": 1,
  "origin": "ours",
  "notice": "Our own choice and words. The wording of each row is the phrase as the hadith named in the row gives it, pasted by the owner; an agent never types or changes it. Numbers are those of sunnah.com. Rules: Project_Manag/Docs/Dua/Short_Duas/marking_Ours.md",
  "category": { "id": "short", "title": "Short duas" },
  "duas": [
    {
      "id": "…",
      "status": "draft",
      "ours": { "title": "…", "meaning": "…", "virtue": "…", "count": 33 },
      "wording": {
        "arabic": "…",
        "from": { "collection": "…", "number": "…" },
        "supplied_by": "owner"
      }
    }
  ]
}
```

`virtue`, `count` and `grading` are left out where there is none; a count of none means the hadith names no number, and the app invents none. A checked row has two more fields in `wording`: `checked_on` and `checked_sha256`.

Two blocks and not flat fields, because a diff then shows which kind of thing changed, and the rule is one sentence: an agent edits `ours`; `wording` changes only through the owner's paste. Ids are lower case words joined by dashes (the shape `requireDuaId` already enforces) and never change after a reader has saved a dua, since hearts and backups key on them.

## Draft, checked, and what reaches a public build

Every row has a `status`: `draft` (a proposal, with the wording pasted or not) or `checked` (the owner read the wording and the lines of ours; `checked_on` holds the date). A row cannot be in the file without its wording: the import writes a row only when the owner has pasted it, and a block still waiting stays in the paste sheet.

- A debug or test build shows drafts, each marked "Draft", so nobody takes one for settled.
- **A public build holds only checked rows, and the build stops otherwise.** The release step runs `ours_check.py --release`, which fails with the row named. The reader in the app stops too, as a second line (`Drafts.Refused` of `OwnDuasParser`, which the build chooses when the section is wired in Z-S4): a hard stop and never a quiet skip, because skipping would hide a wording the owner has not read.

Whether a public build carries the section before the Quran Foundation answers is decision 5 of [decisions](decisions.md).

## The register

A page in this folder, [`register.md`](register.md), written by `ours_check.py --write-register` from the file and never by hand, so it cannot drift. One row per dua: the id, the phrase, the status, the hadith the wording comes from, the date it was checked. The script fails when the register and the file differ. It is the page to open to answer "what do we hold of our own, and what has the owner read?".

## The check script

`Code/Development/Duas/ours_check.py`, run with `uv run`, beside `dua_facts.py` (AGENTS.md rule 6: repeated work becomes a script). Each failure is a sentence that names the file, the row and the way out. The checks:

1. The file parses, says `"origin": "ours"`, has a version the script knows and no unknown field, and each row holds the rules of [the row](#the-shape-of-a-row): both blocks, a title, a plain meaning, the hadith with collection and number, `supplied_by` equal to `owner`, and a wording that is a clean paste (no space or invisible mark at its ends, no Latin letter, Arabic letters in it).
2. A `checked` row has the date of the check and the fingerprint, and the fingerprint is the SHA-256 of the wording in the file ([guard](#two-guards-for-the-wording)); a `draft` row has neither.
3. No id is in both our file and the provider's (when the held file is at hand; if it is not, the script says it skipped this), the provider's file carries no `origin` key, and the category ids differ.
4. Each Kotlin file in a folder named `ours` begins with `ORIGIN: ours`, no Kotlin file outside such a folder has the marker, and each such folder of the main code has its `readme.md`.
5. The register equals the file.
6. With `--release`: no draft row.
7. No Arabic characters in this folder's pages, in the `ours` code, tests and readmes, or in the `ours_*` scripts.

`ours_selftest.py` proves the import and the checks on made-up rows: the wording is stored exactly as pasted, a paste with a space or a Latin letter is refused, a changed wording of a checked row sends it back to a draft, and a wording changed by hand after the check is found. Run it after any change to `ours_file.py` or `ours_import.py`.

`--list` prints every place of ours (the rows, the folders, the files) in one answer, for a fresh agent. The style of the sentences, as everywhere in the app (a hard stop with the reason and the way out), with placeholders:

- `Row "…" in short_duas.json is still a draft, and a public build holds only checked rows. The owner reads its wording and its lines, then marks it: ours_import.py --approve …`
- `Kotlin file …/ours/….kt does not begin with "ORIGIN: ours". Files in a folder named ours are ours: add the marker, or move the file out if it is not.`
- `The id "…" is in the provider's duas file and in ours. Ids are the keys of routes and of saved duas: rename ours, never the provider's.`

## The wording

Where the Arabic of a phrase comes from.

| Way | What | Verdict |
| --- | --- | --- |
| **S1. The owner pastes** | the owner copies the Arabic of each phrase from its hadith (sunnah.com or a printed edition) into a paste sheet; `ours_import.py` writes each string into its row byte for byte and touches nothing else; the owner then marks the row `checked` | **Recommended.** About ten short strings; no licence question, since no database of anyone's is copied; the words are the owner's checked words. |
| S2. Import by id from a dataset | the Morning and Evening database (MIT for the Arabic, the source and the count) or Hisn al-Muslim | Later, as a second pair of eyes: the script compares the owner's paste with the dataset and lists differences, and nothing is copied from it. Its English and its transliteration need clearance and the Hisn letter is unsent ([sources](../sources.md)). |
| S3. By reference | only for the Quran | Used for the duas of the Quran. |
| S4. Latin names only, no Arabic | | Dropped: a dua without its words is not a dua. |

**Built: S1.** `ours_import.py --new-sheet` makes the paste sheet `Scratch/Handoff/short_duas_wording.txt` from the template `Code/Development/Duas/ours_sheet_template.txt` (never over an existing sheet). Each block holds our lines (title, plain meaning, the line on the worth, the count, the hadith and its link) and an empty line under `arabic:`. The owner pastes one line there, as the hadith gives the phrase and nothing else. `ours_import.py` then writes the rows as drafts, byte for byte (`--dry-run` first shows what would change), and a block left empty waits. A space at the ends, an invisible mark, a Latin letter or a second line in a paste is refused with the block named, and never cleaned. When the owner has read a row, an agent marks it with `--approve ID --owner-said "…"`, which needs the owner's own words and stores the date and the SHA-256 of the wording. If a later import brings a different line for a row that was checked, the row goes back to a draft and the report says so in capitals.

Numbers follow sunnah.com, which adds a letter to some (2137a); the notice of the file says so once.

## Two guards for the wording

Both are built (2026-11-06) and small.

- **A fingerprint of the checked wording.** When the owner marks a row `checked`, `ours_import.py --approve` stores a SHA-256 of its Arabic string in the row (`wording.checked_sha256`). `ours_check.py` recomputes it, and a wording that changed afterwards fails with "changed after the owner's check". It catches a retype and a tool that normalises the text. The hash policy allows it, because we make this file ourselves (hash policy (Quran_Resources, `Project_Manag/Docs/Decisions/hash_Policy.md`)).
- **No Arabic letters outside the data file.** The script scans our documentation, the `ours` code folders and their tests for Arabic-script characters and lists the file and line. It turns the rule that Arabic wording is not typed into code, tests or docs ([AGENTS.md](../../../../AGENTS.md) rule 1 for the Quran, kept here in the same spirit) from a promise into a check. The scan covers this folder's pages, the `ours` code with its tests and readmes, and the `ours_*` scripts, where no Arabic is expected.

## What the reader sees of all this

Not a badge "ours": a reader does not need the maker's bookkeeping. They see the source line on each page (collection and number) and, in the credits, one line saying that the choice and the plain words are the app maker's and the wording is from the named hadith. The thanks follow the rule that a du'a goes only to an Islamic institution ([thanks and du'a](../../Brand/thanks_And_Dua.md)); a hadith collection that is only named, not imported, needs no thanks line of its own.
