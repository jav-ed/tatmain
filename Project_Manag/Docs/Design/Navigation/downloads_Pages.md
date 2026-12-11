# The downloads pages (N11, 2026-10-22)

*The downloads: the list of one kind (translations), the sheet of one pack, the sheet of all the surahs of a reciter and the row (`PackRow`) that the page of a reciter shares with them. The hub is the [downloads center](downloads_Center.md). The versions drawn, the direction and what to know when building ([Navigation N11](linker_Navigation.md)). Every state of these pages is scripted for the offscreen driver in [`pages_downloads.toml`](../../../../.agents/skills/app-skills/Code/Preview/pages_downloads.toml).*

## Versions drawn

The list of a kind (done, working, two to get, one with a name in Amharic) and the question of the sheet, in three versions each, light and Night, with the real palettes (the Arabic as bars, never typed; the words are ours).

| Version | What it is | Verdict |
| --- | --- | --- |
| Row A. Before | A glyph in front of the name, the word at the end with 12 dp of room | Sound and complete. The state is said twice (a glyph of 22 dp in front, the word at the end), the name stands 64 dp from the edge where every label of the page begins at 24 dp, and the word ends 12 dp inside the margin. |
| Row B. Words only | Nothing in front of the name, the line says the state, the word ends on the margin, a tick at the end of what is here, a thin line of progress | One affordance in one place, the names stand on the margin with the labels. **Chosen.** |
| Row C. Rings | The quiet ring of the All surahs page's rows at the end, a download arrow in it, a pause while it works, a tick when it is here | One rule for the whole app, but a ring with an arrow is a symbol the reader has to learn, where "Get" is a word. **Taken without the ring for the surahs of a reciter (owner asked, 2026-12-01):** there "Get" stood 114 times and, beside a surah that can also be streamed, did not say that it stays on the phone. The Lucide download arrow ends the row, a screen reader hears "Download" and the name, and the row of all surahs says "Download all". The other lists keep the word. |
| Sheet A. Before | The empty rosette always, the question left-aligned under it | Complete. A quarter of the sheet (a box of 168 dp) for nothing to show, and left-aligned words in a sheet whose other words are centred. |
| Sheet B. Calm | No scene in the question, everything left, the scene later | Short and quiet, but the sheet has centred words from the second step on, so the first one stands out. |
| Sheet C. Centred | A small rosette (64 dp) above a centred title and words | Same rule in every step. Still a scene for a question. |

**Direction: row B, and for the sheet the centred words of C without the scene of C.** The rosette opens above the content when the work begins (the first step that has something to show) and stays for the rest of the story. The rules that came out of it: **a row says its state in words and not in a glyph in front of the name**, **a word that does something ends the row on the margin and a fact is a tick at its end**, **a question has no scene, the scene comes with the work**, and **a line that the group already says is not said again on every row** (under the label "German" a row does not say "German" again). **The sheets of the downloads are one frame:** the sheet of all the surahs of a reciter draws no frame, question or promise of the check of its own.

## Gotchas

- **Compose does not deliver touches outside the bounds of the parent**, so the room around the action word could not be taken away on the side of the margin: the word ends on the margin and its room is on the side of the name.
- **An offscreen layer is as large as the node it sits on and cuts what the node draws beyond it.** The face of the Quran draws its marks beyond the line of 52 sp, so the light of the banner cut them. The layer has 16 dp above and below, and the layout gives them back.
- **A caption under a figure needs the widow rule too:** it is set with `NoWidowText` like the others.
