# Decision: notes on a selected range

**P4, implemented 2026-10-26 after checkpoint `f73cb0a`.** Notes already store a `SavedPassage`; this connects the selected range to that existing storage and editor. The Quran and translations are not changed, copied into the note or generated.

## Ownership and behavior

```text
feature/reader/actions/bars/RangeBar.kt       # the additional Note action, existing visual language
feature/reader/ReaderScreen.kt          # hands the chosen passage to the sheet
feature/reader/sheets/ReaderSheetState.kt      # saved sheet target/visibility, including the notes passage
feature/reader/sheets/ReaderSheets.kt          # connects the stored passage to the editor and callbacks
feature/reader/notes/NoteSheet.kt        # existing editor, scope title and original note ranges
core/model/SavedPassage.kt              # range overlap, alongside contains/covers
```

No storage schema, new package, source-file move or generic editor framework is needed. The existing state class is extracted from the rendering file into `ReaderSheetState.kt` as its saved-state contract grows; its name and package stay the same. The existing reader/range bar is **8/10** and stays. The editor keeps the same layout and writing actions.

- A selected range stays within one surah. Note opens for its exact first/last ayah, then ends range selection. Single-ayah notes use the same route.
- Existing notes that overlap the selection remain accessible. A note with a different scope shows its actual ayah/range before its body, including while editing. Saving an edit changes its words, not its scope.
- A fresh draft belongs to the sheet's full passage. A saveable-state holder isolates each passage by its complete string ID, and keeps a closed sheet's draft while its reader entry is retained; changing the target cannot apply it to another range. New and existing-note drafts remain independent while editing, as before.
- The editor previously used temporary composition memory. On 2026-10-26 its target/open state and both writing/editing drafts were changed to explicit Compose saved state. The sheet snapshot uses only primitive metadata, has a version and rejects malformed fields; imported text and the repository stay outside it. Native restoration still needs its phone check.
- Normal-size controls retain the incumbent layout. At large text sizes the extra action must remain readable and meet the existing touch-target minimum; it must not squeeze labels off the bar.
- Only the reader's own note is stored. Existing range storage, searchable notes and backup formats remain their owners' contracts.
