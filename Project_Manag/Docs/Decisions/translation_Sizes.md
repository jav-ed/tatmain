# Additional translation sizes

R7 gives each additional translation a size of its own in the existing Text size page and reading sheet. The shared Translation size remains the primary translation's size. The existing translation order and maximum of three sources are unchanged. Only styling and preferences change; every passage still comes from its original imported source.

## Choice and persistence

- Additional translations initially say **Same as translation size**. Their effective value follows the shared control until the reader uses their own minus/plus buttons. **Use translation size** removes that source's override.
- Sizes belong to stable source IDs, not positions. Reordering or temporarily removing a source preserves its choice. A source promoted to primary uses the shared size; its override applies again when it is additional. Hidden sources do not gain rows in Text size.
- The existing 13–28 sp bounds apply. Language-specific font scaling and line height still apply afterwards; Urdu retains its Nastaliq. Pinch zoom scales the visible custom sizes together with the existing Arabic/shared controls, within their bounds. Hidden overrides stay as chosen.
- `core/settings/translation` owns the model, store and ordered live choices. The versioned `additional_translation_sizes_v1` key shares the existing DataStore. An absent key explicitly migrates older installations to inheritance, and an empty value means no overrides. The saved rows contain only source ID and size; malformed rows, duplicate IDs, nonfinite or out-of-range values stop loading with a descriptive error.
- Choices load before Ready. UI updates are immediate; one conflated persistence channel writes sequentially so an earlier slow write cannot replace the final choice. General reading-setting saves leave this key alone. No initial empty map is automatically written over saved data.

## Structure and visual direction

The original Text size screen was captured and rated **8/10 on 2026-10-26**. Its preview, shared size rows and spacing controls stay in place; additional source rows extend the page below them using the same typography and steppers. Source names have a full line, leaving room for large device text. No redesign or new visual assets were warranted.

Before R7, `feature/settings/reading/controls` held 13 direct files. Five typography controls moved together into `controls/typography`: Arabic styles, fonts, Latin font choice, line spacing and text sizes. The new additional-size control lives beside them. The direct parent now has eight files; persistence has its separate shared owner. Refac moved the five files in one 36-second batch; all five were identical apart from packages/imports before the functional extension. The preceding checkpoint is `7a079f4`.
