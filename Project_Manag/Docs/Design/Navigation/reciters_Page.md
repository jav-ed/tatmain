# The reciters pages (N11, 2026-10-22)

*The list of voices and the page of one reciter. The pack rows of the surahs on that page are drawn by [the downloads pages](downloads_Pages.md). The versions drawn, the direction and what to know when building ([Navigation N11](linker_Navigation.md)).*

## Versions drawn

The list and the page in three versions each, light and Night, with the real palettes (the faces are stand-ins; the words are ours).

| Version | What it is | Verdict |
| --- | --- | --- |
| List A. Before | Name of 28 sp, 44 dp rings with a gold outline, three lines a row | Sound and complete. The voice of now has the size of the page title, a name breaks after its hyphen, nine loud rings, and the same line ("Ayah by ayah") on eight of the nine rows. |
| List B. Calm rows | The quiet ring of the All surahs page, names that stay whole, two lines a row, the voice of now as a row with its name at 22 sp | Quiet, one rule for the whole app. The voice of now is still only a larger row. |
| List C. Deep card | The rows of B, and the voice of now on the one deep card of the page | A place to look first, as the Quran has on the menu and the goal has on its page. **Chosen.** |
| Page A. Before | A centred hero, a green slab, a wall of fine print | Complete. A whole screen (a 144 dp face, a name of 28 sp, the hearing, a full width slab, six grey lines) before the first surah. |
| Page B. Compact | The face beside the name, the hearing under it, the button, the facts as two paragraphs | The surahs begin on the first screen. Still a plain block. |
| Page C. Deep hero | The voice on the deep card of its page, with the hearing and the choice inside it | The page is about this voice, so it is the one deep thing of the page. The hearing and "Use this reciter" are in the same place as on the list's card. **Chosen**, with the facts of B under it. |

**Direction: C for both, with the rows of B.** The rules that came out of it: **a person or a thing that is the subject of a page stands on its deep card** (the voice of now on the list, the voice of a page on its page); **the play ring of a row is the quiet ring of the All surahs page everywhere**; **a line that is the same on every row is said once, on the page of the thing, not down the list.**

## Gotchas

- **A name of 24 characters needs about 196 dp at 16 sp** ("Mahmoud Khalil Al-Husary" in Figtree). With a face of 48, gaps of 12 and the quiet ring the name has 203 dp at 360 and stays on one line. At 320 it wraps between its words, never at the hyphen.
- **Figtree has no no-break hyphen** (U+2011; Newsreader has U+2010 only), so the no-break hyphen of `NoWidowText` is drawn by another font. A word joiner (U+2060) after the hyphen is invisible, takes no room and is honoured by the line breakers of Android and the desktop; `NameText` uses it. The text a test sees stays the name as it was made.
- **Compose does not deliver touches outside the bounds of the parent.** A layout that reports a smaller size than its target (for a ring level with the label: zero height) takes the touch area away. The corner ring is placed with padding in a box, and `pullEnd` takes only the 7 dp of room round the ring, which the ring does not use.
- **A top-level `val` computed from two others must come after them:** Kotlin sets them in the order they are written.
