# Decision: Quran Text Boundary

**Rule (owner, 2026-10-08):** the Quran itself must never be changed, whatsoever. Changing it would be the worst thing a human could do. The rule has no exceptions and no "small fix" cases, and it outranks every other task, deadline, convenience and tool.

**What counts as changing it:**

- editing, retyping or "correcting" any part of it
- normalizing it: Unicode normalization forms, adding or stripping diacritics and recitation marks, swapping letter variants
- reformatting it: line endings, whitespace, trimming, wrapping, case
- re-encoding, shortening, reordering, merging or splitting ayat
- paraphrasing, summarizing or machine-translating it, or generating or completing it from memory
- passing it through a formatter, linter, minifier, search-and-replace or refactoring tool

A translation is someone's published work. It is shown exactly as published, and we never edit it either.

**A translation in which we know of mistakes (owner, 2026-12-24).** In some published translations an ayah shows the words of another one, or a part is missing. A wrong translation of the words of Ar-Rahman is a serious matter. We offer such a text all the same when far more in it is sound and beneficial, and we hope that Ar-Rahman accepts this from us. We do not correct it ourselves: the words belong to the translator, and in a language we do not speak we could make new mistakes. Instead, the app shows a notice at the ayah and lists the known mistakes, the reader can tell us of more, and what we find is inshallah reported to the publisher. The dropped options: leaving the whole text out, which also takes away what is sound in it, and correcting it ourselves. The list and how a mistake is reported: Quran_Resources (`Project_Manag/Docs/External/Written_Translations/reporting.md`).

**What is allowed:** importing the text unchanged from the verified source chosen for it, displaying it exactly as imported, referring to it by surah and ayah number, and our own words around it (titles, labels, notices) in the [natural voice](../Brand/natural_Voice.md).

**For agents and contributors:** never type Quran text from memory into code, tests, fixtures, docs, commit messages, screenshots or examples. Use a surah and ayah reference or the import instead. If a task seems to require changing the text, stop and ask the owner.

**Safeguards.** The owner's direction (2026-10-08): once we have the assets, the Arabic text and the translations are tracked in git, and we inshallah ensure that not one word ever changes. They are tracked files, never ignored files, so every byte has a history. The mechanisms below are our proposal for the "ensure" part and still need the owner's confirmation.

**Built so far (2026-10-08).** The assets we hold are kept outside git for now (the owner chose to keep them and not push). The first safeguard exists: a manifest with the SHA-256, size, source URL and retrieval time of each file (Quran_Resources, `Manifest/assets_manifest.json`, tracked in git), read-only files, a fetch script that never overwrites, and `verify_assets.py` (Quran_Resources, `Code/`), which fails if any byte differs, a file is missing, writable or unknown. How it works and how to add files: The local copy (Quran_Resources, `Project_Manag/Docs/Descr/inventory.md`). Not built yet: the git hook, the CI run, `CODEOWNERS`, `.gitattributes`, and the display test.

The rest of the proposal, which would inshallah be built when the first text goes into the app:

- Pin the source (name, version, URL, license) and commit a manifest with the SHA-256 checksum of every asset file (done, see above). A test and a git hook (for example with `hk`, which is installed on `javPc`) fail if a single byte differs from the manifest, and CI runs the same check.
- Changing the manifest or any asset file needs the owner's explicit approval. Once the repo is shared, a `CODEOWNERS` entry on those paths enforces it.
- Mark the asset files in `.gitattributes` so git never converts their line endings or applies text filters.
- No formatter, linter or refactoring tool touches the asset folder.
- Test that what the app displays equals the imported source, byte for byte.
- The `.gitignore` never lists the asset folder or its file types.

**Still open:** which verified source to use (research is written, Tanzil is suggested, see Arabic text (Quran_Resources, `Project_Manag/Docs/Internal/Categories/arabic_Text.md`)) and under which license. See [Open issues](../../Live_Working/open_Issues.md).
