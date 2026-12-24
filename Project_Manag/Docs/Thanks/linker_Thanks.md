# Thanks: how the app says thank you

The app carries other people's work and says so, plainly and with thanks. This folder is the home of **how the thank-you view should be** (owner, 2026-10-11: a special folder for it, he expects the screenshots to show "huge gaps", the agent optimizes first and the owner gives input after). Live Working only links here, the facts and the tasks live in this folder.

**Where the app thanks today** (found in the code on 2026-10-11):

- the **sheet after a download** (`InstallWords`, `PackPhases` with the phase `PackJustInstalled`, `WholeSheet`): the provider, what was taken, the thanks line, and the du'a only for an Islamic institution;
- the **thanks page** ("Thanks", `ThanksScreen`): the people who made the work available, a page for each, and every source with its licence behind "Sources and licences";
- the **reciter's page**: a source line under the voice, with the extra source where one pack came from elsewhere (EveryAyah);
- the **Privacy page** says where data goes (the downloads).

**The rule for the words** is not here: it is [Thanks and du'a](../Brand/thanks_And_Dua.md) (du'a only to an Islamic institution, a plain "Thank you" to everyone else, who is who). This folder is about how all of that **looks and behaves**.

- [Provider and asset inventory](credit_Inventory.md): SD7 structure, source ownership, internal Latin-font licensing and reusable metadata without device choices or Quran text.
- [The credits as a tree](credits_Tree.md): the levels behind the thanks page: the givers, the kinds, one page per reciter and photograph (options, the tree, the checks). Open it before touching the shape of the credits pages.

## State on 2026-10-11 (evening)

The analysis and the first optimization are done, in code and tested:

- [Current state](current_State.md): what the three views were, with 12 + 5 + 3 gaps found (the credits page was the weakest: a wall of grey, 19 of 32 on the heuristics).
- [Target spec](target_Spec.md): how they should be, and what each gap became.
- **Done in code:** the credits page is grouped by what was taken (five groups) with a block per source that leads with the thanks, the long licences behind a tap with their words unchanged, a row per picture with its portrait and two links, 44 dp links with an arrow, headings for a screen reader, the translators in the face of their own translation; the sheet says the thanks right after the alhamdulillah and names the provider in the ask; the reciter page says whose voice and whose photograph at the top. Tests hold the order, the du'a rule for the new lines and the unwrapped licence words.
- **Pictures** for the owner are in `Scratch/Screenshots/thanks/` (`n_*`, ignored by git) and listed in [Owner checks, to look at](../../Live_Working/Owner_Checks/to_Look_At.md).
- **Redrawn 2026-10-22 (N11):** the credits page opens on a deep card (the Arabic word of the name, the name, the thanks to everyone), the sources are named by serif entries and the groups stand further apart; the privacy page opens with its answer on a deep card and lists what is kept. Versions, measures and what was learned: [The credits and privacy pages](../Design/Navigation/credits_Privacy_Page.md).

## Tasks of this folder

- [x] **Take the missing screenshots** (credits Light, Dark and wide; the ask and the finished sheet; the reciter page).
- [x] **Analyse** with the impeccable skill (`critique`, the craft floor) and write [current_State.md](current_State.md). Method labelled degraded: one context, no sub-agents (owner rule).
- [x] **Write [target_Spec.md](target_Spec.md)**, then optimize the three views in code with tests.
- [x] **Shoot again** and put the paths into [Owner checks, to look at](../../Live_Working/Owner_Checks/to_Look_At.md).
- [ ] **The owner's input** on the improved view, then the next round (his questions are in [to decide](../../Live_Working/Owner_Checks/to_Decide.md): the translator by name, the line to everyone, the du'a for the King Fahd complex, the release gate of MP3Quran.net and EveryAyah).
- [ ] **C11: what is on this phone.** The credits page lists what the app can use, not what the reader downloaded. A later round could mark the translations and voices that are here and thank by what the reader holds.
- [x] **Star audit** (S5), done 2026-10-12: the picture of every download and of the finished reading day is now the six-petal rosette (`ProgressRosette`), the surah header of the reader is the deep green card and the rows of the All surahs page use the gold ring. The star stays where it carries meaning: the number of an ayah in the reader.
- [ ] **Add the new providers** as they arrive (Batoul Apps for the prayer times code, KACST for the calendar data, the adhan voices): each one is a row of the register (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`), a `DataProvider` or a font entry with its flag answered, a section on the credits page and a test line in `CreditsThanksFlowTest`.
- [x] **The credits as a tree** (owner, 2026-10-30): hub, lists and one page per item, built, drawn, tested and walked on the emulator the same day, in four blocks ([credits_Tree.md](credits_Tree.md)). Left: the owner's look on the phone and two questions (the name of the page, a source block above the recitations list), both in the owner pages.
- [ ] **Look at it on the phone** when the phone connection comes back: the glue characters (no-break space and U+2011) on real Android fonts, the 44 dp links, the arrow icon.
