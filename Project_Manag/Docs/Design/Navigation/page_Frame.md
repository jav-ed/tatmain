# The page frame and the pages of your own (N11, 2026-10-22)

*The frame that every plain page stands in, and the four pages of the reader's own things (saved ayat, notes, collections, the reading goal). The versions drawn, the direction and the reasons ([Navigation N11](linker_Navigation.md)).*

## Versions drawn

The same two pages (saved ayat, settings) in three frames, light and Night, with the left edges marked. The words of each verdict are ours.

| Version | What it is | Verdict |
| --- | --- | --- |
| A. Before | 16 dp at the sides (`PageScaffold`, `LazyPageScaffold`), rows of the saved ayat at 40 dp | Sound and plain. Three left edges: the glyph of the back arrow stands 26 dp from the edge, the content 16 dp, and the All surahs page, the main menu and the overviews of the home 24 dp (`Spacing.pageSide`). A double margin too: a row of the saved ayat carries the 24 dp margin itself, so that its press wash reaches the edges, and the list added 16 dp on top. |
| B. One edge | 24 dp at the sides, like the All surahs page and the menu. The title hangs beside the arrow as before | The arrow, the numerals, the labels, the lines and the hint share one left edge, and the star ends at the right margin. The title and the names of a settings row begin together (about 62 dp). Cheapest, no new rule to carry. |
| C. Large title | The arrow on a line of its own, the title under it at 24 dp, content at 24 dp | The strongest edge and the most room for a long title, but 36 dp more on every page, and it needs a rule for what happens to the title when the page scrolls. Not worth it for what it adds over B. |

**Direction: B.** The margin is `Spacing.pageSide` for both frames.

## Gotchas

- **The arrows are not pulled into the margin.** An offset of 16 dp would put their glyphs on the margin, but Compose gives a touch to a child only when it is inside the bounds of its parent, so the outer part of the arrows could be dead. `StepHeader` keeps the arrows inside the content and the name clear of them; the star's room is given back by the row's padding for the same reason.
- **`LucideIcon` is 20 dp by default,** not 24: a 44 dp symbol button has 12 dp round its glyph.
