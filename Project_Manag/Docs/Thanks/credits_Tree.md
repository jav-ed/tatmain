# Thanks: the credits as a tree

**Owner, 2026-10-30:** the thank-you page should be organised like the file tree of the code: a hub with the kinds of things the app carries, a list inside a kind, and one page per item with who made it and what the licence asks. "I love organization, a systematic approach." The words of the thanks stay where they are ([Thanks and du'a](../Brand/thanks_And_Dua.md)). This page owns the **shape**: the tree, its checks and the order of the work.

Drawn first, with the real palettes, fonts and Lucide icons, in Light and Night (hub, the list of recitations, one reciter, the reciters that have photographs). Draw them again with `uv run Reference/tree_layouts.py [LAYOUT] [light|dark]` (needs chromium and ImageMagick). The numbers in the drawings are for the look only.

## Options

| | Option | For | Against |
| --- | --- | --- | --- |
| A | One long page, as today, with a section for each kind | Nothing new to build | 100 reciters would sit on one page; the owner's order and his list-then-open idea are lost |
| **B** | **Hybrid depth: a hub, a list only where the kind is a list of people, one page per reciter** | Every kind is one tap from the hub; the long list (100 reciters) has search and a page each; a kind with two or four sources is not made deeper than it is | Two shapes of a kind page (blocks, list) to keep consistent |
| C | Full depth everywhere (every kind: list, then one page per source) | One shape for all | Prayer times would be a list of two with a page each: taps for nothing |
| D | A second view, "Who made it" (by provider) | One place for everything one provider gave | A second tree to keep right; wanted later for the website, not for the first build |

**Chosen: B** (owner: "sounds good", 2026-10-30). D came on 2026-12-24 as the first page, from the same data.

## The tree

```text
Thanks                            the givers, a row each (since 2026-12-24)
├─ Tanzil, MP3Quran.net ...       one page per giver: the thanks, what they gave
├─ The reciters                   the kind "Recitations" below
└─ Sources and licences           every source, by eight kinds:
├─ Quran text                     blocks on its own page: the Arabic text, the translations and their translators
├─ Recitations                    a list of the reciters with search ─> one reciter
├─ Translations read aloud        blocks, one per language
├─ Photographs                    the reciters that have photographs ─> one reciter
│                                 (one reciter ─> one photograph: the credit page that exists today)
├─ Adhan voices                   blocks
├─ Fonts                          blocks
├─ Prayer times                   blocks
└─ Software and icons             blocks
```

**One reciter** is one page and two paths lead to it (Recitations and Photographs). It has a block "The voice" (the source, the thanks the install sheet says for that voice, what the source asks, a link) and a block "The photograph" (each photograph with its photographer and licence, a row to the photograph's own credit page; without a photograph it says so and that the app shows a mark).

## What holds

1. **Depth follows length.** A list of people gets a list and a page each. A kind with a handful of sources shows its blocks on one page.
2. **Facts are typed once.** The voice comes from `AudioSource` and `Reciter`, the photographs from the imported `PictureCredit` list, everything else from `CreditInventory`. The tree is built from them. A count on the hub is counted, never typed.
3. **A missing credit is a hard error** (no soft fallback). Every reciter appears once; every photograph belongs to a reciter of the app; every provider of the inventory is thanked somewhere in the tree; every kind has something in it; ids are unique; an inventory section with no place in the tree stops the build of the tree. The checks run when the tree is built, so a broken catalogue fails in the first test and on the page, never as a blank spot.
4. **The thanks are the install sheet's.** A voice is thanked with the sentence of its pack (the source and the reciter, the du'a only when the source is an Islamic institution). The flag stays on `DataProvider`; the tree never decides it.
5. **Back goes up one level, everywhere.** Each level is a route with ids only (`Credits`, `CreditGiverPage(giver)`, `CreditSourcesPage`, `CreditCategoryPage(category)`, `CreditReciterPage(reciter)`, `PhotoCreditPage(reciter, file)`), so Back, rotation and a killed app keep the place. Start routes for the proofs: `credits`, `credits:sources`, `credits:giver:<provider id>`, `credits:<category>`, `credits:reciter:<id>`, `credits:photo:<id>:<file>`.
6. **No Quran text on these pages**, only where it comes from (the name card with its word of the app's name is the one existing exception and keeps its rule).
7. **Honest about gaps.** The photographs list says how many reciters show a mark instead ("93 more reciters show a mark instead of a photograph"); more photographs arrive through the hand-off (Quran_Resources, `Project_Manag/Docs/Internal/Categories/Reciter_Pictures/linker_Reciter_Pictures.md`), reviewed one by one.

## Building blocks and tasks

Each block is built, looked at and tested before the next one (owner: options and building blocks).

- [x] **1. The tree model**, built 2026-10-30 in `core/credits/tree/`: `CreditTree` (`create(inventory, pictures, reciters)`, `category(id)`, `reciter(id)`), `CreditCategory` with its parts (`Blocks` or `ReciterList`), `ReciterCredit` (the voices, the photographs, the line under a name). The checks of rule 3 run in `create`. `CreditTreeTest` (4 tests, all pass): the real catalogue makes a whole tree (seven kinds in the hub's order, every reciter once, every photograph under its reciter, Muaiqly has the second source), and one test each breaks a check on purpose (a photograph of an unknown reciter, a reciter id twice, a provider no page thanks). What it needed in the old code: the EveryAyah gap became `RecitationGap` in `TextCredits.kt` (the inventory and the tree read the same entry), `requireUnique` and a shared `plural` (`core/model/words/Plural.kt`, the third copy of the same line) were made shareable.
- [x] **2. The pages**, built 2026-10-30 in `feature/settings/about/credits/` (the source block and what it uses in `credits/source/`; the privacy files stay in `about/`): the hub (`CreditsScreen`: the deep card, a row with its Lucide icon for each kind, what the name means), the kind page (`CreditCategoryScreen`: the intro, a search from 12 reciters on, blocks or the list of reciters), one reciter (`CreditReciterScreen`: the face, "The voice", "The photographs") and the credit of one photograph, which stays as it was. Routes and start routes are in `Routes.kt` and `StartRoute.kt`; Back goes up one level everywhere. The old photograph list page (`CreditPicturesScreen`) is gone, its rows are on the page of each reciter. New small parts: `PageSectionHead` (the head of a section for a lazy list), `PhotographFace` (a photograph's square, with a quiet picture icon where the file is not on the phone), `Plural.kt`.
- [x] **3. The kinds are filled**, by data and not by hand: Quran text, Recitations (the list of all 100 reciters, the sources named in the intro and thanked on each reciter's page), Photographs (the reciters that have one, "93 more reciters show a mark instead of a photograph"), Adhan voices, Fonts, Prayer times, Software and icons. Drawn in light and Night: the hub, every kind, the reciter (with photographs and a second source, and with a mark) and the credit of one photograph. The recitations summary on the hub reads "100 reciters, and where the recordings come from" (it said "the sources that share them" first, which a reader has to stop and parse).
- [x] **4. Proof and words**, 2026-10-30, except the phone: the pictures in light, Night, 2x text and right-to-left (the hub, the list of 100 reciters, the reciter); the emulator walked with the thumb (hub, kind, search and its empty answer, reciter, a photograph's credit, Back up one level each time and the typed search still there, rotation, a killed app brought back on the same page with the search kept, no network); 26 scoped tests (`CreditTreeTest`, `CreditsThanksFlowTest`, `AboutNameFlowTest`, `LicenceTextTest`, `StartRouteTest`, four credits flows of `AppFlowTest`); `words_kept.py` on `about/` lost nine texts, all of the old hub (its loading line and the row "Browse photographs") and the deleted photograph list page, no source, licence or thanks text, and the new words are plain (checked against the [natural voice](../Brand/natural_Voice.md)). Fixed on the way: the caption under a reciter is the sources only (the recitation style is on the reciter's page), the caption enum has its own name (`ReciterCaption`, the other `ReciterLine` is a composable of the reciters page), the loading page of a photograph's credit now waits like every other page (the Bismillah banner). **On the owner's phone** (SM-S926B, Android 17, the dark theme, a debug build, walked 2026-10-30 at 19:20 after the owner unlocked it): the hub, the list, the search, the reciter with four real photographs, a photograph's credit and Back one level at a time all behaved; the Photographs list shows all seven faces there (the two optional ones are downloaded on that phone). Scrolling the list of 100 rows eight times by swipe: 353 frames, 13 janky (3.7 %), median 9 ms, 95th percentile 21 ms, 99th 61 ms. That is a debug build on a fast phone, not the release measurement on a mid-range phone that the quality bar asks for. Not tried on the phone: turning it, the largest text size and no network (they change the phone's system settings, which only the owner does; the emulator did all three). **Left: the owner's own look** ([on the phone](../../Live_Working/Owner_Checks/on_The_Phone.md)).
- [x] **"Who made it"** (option D) is the first page since 2026-12-24, from the same data (`tree/Givers.kt`); the look and the reason: [Target spec](target_Spec.md#the-thanks-page).
- [ ] **Later:** a public thanks page for the website (`CreditInventory.metadataJson()` already carries schema 2).

## Open

- **Where the sources of the recitations are thanked.** The drawing has no block for the source above the list, because the list should start at once. The source is thanked on each reciter's page with the sentence of the install sheet (the source and the reciter together), and the list's first line names the sources. If the owner wants a block per source above the list, it is one more part in the kind page, nothing else changes.

## Where it connects

- [Linker of this folder](linker_Thanks.md), [Provider and asset inventory](credit_Inventory.md) (the data the tree is built from), [Target spec](target_Spec.md) (the anatomy of a source block).
- [Thanks and du'a](../Brand/thanks_And_Dua.md): who gets a du'a. Reciter pictures (Quran_Resources, `Project_Manag/Docs/Internal/Categories/Reciter_Pictures/linker_Reciter_Pictures.md`): the photographs and the hand-off for finding more.
