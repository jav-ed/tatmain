# The notes and collections sheets of the reader (N11, 2026-10-22)

*The two sheets in which the reader writes over the All surahs page: the notes on an ayah and the collections an ayah is put in. The versions drawn, the direction and what to know when building ([Navigation N11](linker_Navigation.md)).*

## Versions drawn

Both sheets in three versions each, in the real palettes, light and Night (the Arabic behind the dim layer as bars, the words are ours).

| Notes | What it is | Verdict |
| --- | --- | --- |
| A. Before | A word and a bin at the right of every note, the one field at the foot for a new note and a changed one | Sound and plain. The actions float at the far edge (a word and a symbol, not alike), the question ("Delete this note?") crowds the line between "Change" and its own two answers, and a change costs the words typed for a new note: pressing "Change" puts the old words into the one field and throws away what was typed there. |
| B. Calm list | "Change" and "Delete" as words on the margin under the note, the question in their place, the notes with hairlines between them, the composer under a gold label "Write another note"; a change still happens in the field at the foot, and the note being changed has an accent bar and no words under it | Calmer, and one rule for the words. But the words of the note stand twice, and the field at the foot is still two things. |
| C. In place | As B, but the note itself turns into its field where it stood, with "Cancel" and "Save changes" under it; the other notes show only their words and the field for a new note waits out of sight | Nothing stands twice, nothing is lost, one thing at a time. A little more to build (two drafts). |

| Collections | What it is | Verdict |
| --- | --- | --- |
| A. Before | A filled check box at the start, no hairlines, the field and "Create" always at the foot | Sound and complete. The hard fill is the loudest thing on the sheet, where every other chosen row of the app is told by the accent and a ring or a tick at its end (`ChoiceRow`); the foot (a boxed field and a filled button) is the heaviest part for something done once in a while, and out of reach at the end of the scroll with many collections. |
| B. Mark at the end | The grammar of `ChoiceRow`: name in semibold (in the accent while the ayah is in it), the count under it, a square mark at the end that fills and takes a tick, hairlines between the rows; "New collection" at the end opens the field | A chosen state as everywhere else, a square so that a choice among many does not look like a choice of one, a light foot. The field is one tap further. |
| C. Tick list | Rows as in B, but no mark for a collection the ayah is not in and only a tick for one it is in; the field always there as a line with "Create" as a word | The quietest. A row that is not chosen shows no sign that it can be tapped, and a field of another kind than the rest of the app. |

**Direction: C for the notes, B for the collections.** The rules that came out of it: **a thing done to one entry of a list is a word on the margin under it, never a symbol at the far edge; a change happens where the thing stood; a question takes the place of the words it is asked about, and the answer that keeps things as they are comes first, under the thumb that asked**; and **a mark for a choice among many is the mark of a single choice with square corners.**

## Gotchas

- **A column that spaces its children adds its gap to every hairline.** The sheet keeps `Spacing.s` between its children, so hairlines that are children of their own put every row of collections 8 dp from its line on both sides: about 17 dp taller per row than the same row on a page. The rows and their hairlines are one inner list, as the rows of a single choice are on a page.
- **A question that opens under the thumb that asked it.** With the two words on the margin, the "Delete" of the question would stand where the tapped "Delete" had been, so a double tap could take the note away without the question being read. "Keep" comes first, "Delete" a tap of its own further along; the bin at the far edge of the shared `RemoveWithConfirm` has the same safety by its place (its "Keep" ends up at the edge). At a large text size the question gives way to the two buttons and does not push them off the sheet.
- **A field takes a focus request through its modifier.** The shared `WritingField` puts the modifier on the text field itself, so `Modifier.focusRequester` reaches it without a change to the shared part.
- **`RemoveWithConfirm` keeps its question inside itself,** so a sheet that wants to take "Change" away while the question is asked cannot know that it is asked. The notes sheet asks itself (a dozen lines) and the pages with a bin keep the shared part.
- **A row that is `toggleable` merges its texts:** a screen reader hears the name, the count and "checked" as one thing, and its name for the collection is the name as the reader typed it, without the glue that is only in what is drawn.
- **The glue of a name and the glue of a sentence do not add up.** `NameText` keeps a hyphen whole and `NoWidowText` keeps the last word company, but each sets its own semantics, so a name that is a phrase (a collection) needs the two together: `NameText(noWidow = true)` joins them.
