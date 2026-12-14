# Removing a note, a saved ayah or a place of a collection (2026-12-11)

*How a row of the reader's own things is taken away: nothing on the row, a slide of the finger or a hold, and a question for a note. Read it before adding a list of things the reader gathered or wrote.*

## What it is

The three lists that hold what the reader gathered or wrote (Notes, Saved ayat, the page of one collection) carry only content: the place in gold and the words, no bin, star or cross at the end of a row. A row is taken away in two ways:

- **A slide of the finger** toward the start of the line moves the row aside and uncovers one word at its end, "Delete" for a note and "Remove" for a place. A tap on the row while it is aside puts it back.
- **A hold** opens the note deletion dialog or a small sheet for a saved place.

What follows depends on what the row is. **A note holds the reader's own words, so it always asks:** a hold opens the question at once ("Delete this note?", Delete and Keep), and a tap on the uncovered word opens the same dialog. **A place the reader gathered (a saved ayah, a place of a collection) asks nothing:** a tap on the uncovered "Remove" takes it out, and the sheet of a hold is the place, "Remove" and "Close". Both gestures are deliberate and a place is saved again with one hold. A place of a collection stays saved where it is saved.

A screen reader gets the same word as an action of the row ("Delete the note on Al-Baqara · ayah 34"), so nothing depends on a gesture, and a desktop, which has no slide, uses the hold.

## Why this and not the others

| Option | Verdict |
| --- | --- |
| The bin, star or cross at the end of every row (before) | As strong as the words of the note: a list of three notes showed three bins. The page was its controls. |
| A slide only, as in mail apps | Hidden from many readers and absent on a desktop. Taken together with the hold. |
| A hold only | Always found by a screen reader, but a reader who knows the slide expects it. |
| A small menu that floats at the finger (a dropdown) | The app draws no floating menus and a sheet is how every other hold is answered, so the hold answers in the same way. |
| **A slide and a hold; a question only for a note (taken)** | The rows are bare, one component serves all three lists, and the question stands where the reader's own words are at risk (an earlier draft asked for the places too and put a menu sheet before the question: two sheets for one act). |

No red: the app has no danger colour, the word is in ink like every other word of the page.

## Where it is

`RemovableRow` owns the slide and the equivalent accessibility action. Each row supplies a `RemoveAsk`. The rows carry their own margins so the slide reaches the edge.

- `RemovalHost` wraps Notes and the collection page. A question opens the Compose Unstyled dialog with Keep first. Back, Escape and a tap outside cancel. The question and subject scroll together with both actions if space is tight.
- `RemoveSheet` offers Remove and Close for a place that can be saved again. Its drag behavior stays with `SheetHost`.
- `RemoveWithConfirm` asks inline for a saved prayer place or a reading goal. The notes editor also asks inline when an individual note is open. They share `RemovalQuestion` with the dialog.

The tests are `NoteFlowTest` (hold and slide), `CollectionFlowTest`, `RangeFlowTest` and `AppFlowTest`.
