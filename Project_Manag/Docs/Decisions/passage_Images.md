# Passage images

P9 passage images are built in the shared app/Android, 2026-10-26, after checkpoint `500ce56` (the previous app checkpoint was `0b62b39`). The existing card now handles a selected run inside one surah. No new content source, dependency, permission or download was added. The [central personal-space backlog](../Descr/Features/Open/personal_Space.md) keeps only unfinished features; native proof stays on the [phone checklist](../../Live_Working/Owner_Checks/on_The_Phone.md). The [Quran text boundary](quran_Text_Boundary.md) applies to every imported line.

## Contracts

- Preserve the existing single-ayah card and its four looks. The 375 × 667 baseline is 8/10: clear type, generous spacing and a faithful preview. This is a functional extension, with no visual redesign.
- The range bar keeps its layout. Share offers text or one image where the platform supports both; a platform with one capability offers only that action.
- An image keeps each imported ayah intact, in reading order, with its own reference. The selected primary translation is optional and credited. The complete passage reference and source credits remain on the card.
- A card uses the existing 1080-pixel width, density 3 and minimum height 1350, independent of system text size. A maximum of 20 ayat bounds composition work. The complete card is measured before placement; above 8192 pixels high it is never drawn or exported. This bounds one RGBA bitmap to about 34 MiB, not total process memory: the layer, bitmap, PNG encoder and platform can need additional buffers. Nothing is clipped, shortened or substituted to fit.
- An oversized selection says why and shows available recovery actions. A single ayah is never told to choose fewer ayat; a platform without text sharing is never told to share text. Leaving the translation off can make a card fit. A refused preview keeps the range when closed.
- The card's passage, look and translation choice belong to saved reader-sheet state. Version 2 explicitly migrates a version-1 card from its old actions reference; all version-2 fields are required. The range saver also keeps the original anchor when the end was chosen backwards. Source strings and image buffers never enter saved state.
- Every ayah has the expected reference, nonempty exact source text and the same optional translation identity/credit. Contradictory payloads fail descriptively without logging imported lines. A selected translation still loading has an explicit waiting state; it is not silently omitted from an image.
- Each content/look change must record a frame before export is enabled. The actual bitmap must match the measured dimensions. Controls give way to the existing loading banner while the image reaches the platform, preventing changes during capture. The range ends after successful handoff, not when the format chooser opens.
- Android retains the existing background PNG write, private cache, single-file grant and FileProvider contract. A range filename includes both ends, such as `tatmain-2-34-35.png`. A single ayah keeps its old filename.

## Structure

The existing owner is `feature/reader/share/`. Before this change it has five direct files: CardWords, CardLook, LookChoices, ShareCard and ShareCardSheet. Keep those responsibilities and extract preview measurement from the growing sheet:

```text
feature/reader/
├── ReaderSheetState.kt       saved passage and card choices
├── ReaderSheets.kt           wiring, no source transformation
└── share/
    ├── CardWords.kt          exact imported lines, references and limits
    ├── CardLook.kt           existing palette choices
    ├── LookChoices.kt        existing controls
    ├── ShareCard.kt          complete card rendering
    ├── CardPreview.kt        bounded measurement and scaled preview
    ├── ShareCardSheet.kt     image choices and export
    └── PassageShareSheet.kt  range's text/image action choice
```

Regression source mirrors `reader/share`; reusable headless walkthroughs belong to the app skill's `Code/Preview/Flows/Passage_Images/`, with one shared post-selection flow for forward/backward/tablet scenarios. `check.py` runs chosen cases sequentially, captures actual return codes and stops on failure. `OffscreenSharing` owns the desktop capture/check/write adapter, with no payload logging. The offscreen folder has ten small peer adapter/runner files; no further move is justified for this change. These are semantic extractions and new files, with no whole-file move for Refac. The shared reader remains independent of platform storage and other features.

## Remaining native proof

The headless renderer does not prove Android graphics memory, receiving-app behavior, native saved-state encoding, rotation or background/process restoration. Those checks remain on the phone checklist, including a shrunk build and a near-limit export on modest hardware. No emulator or real desktop input was used. iOS image sharing still needs a Mac and its platform adapter.
