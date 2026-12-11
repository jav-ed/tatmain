# The calendar pages (N11, 2026-10-22)

*The calendar: the month page, the days that matter and the converter (the settings page was done with [the choice controls](choice_Controls.md)). The versions drawn, the direction and what to know when building ([Navigation N11](linker_Navigation.md)), on the 24 dp margin of [the page frame](page_Frame.md).*

## Versions drawn

The month page with a day that matters chosen, in three versions with the real palettes (the Arabic month name as bars, never typed; the words are ours).

| Version | What it is | Verdict |
| --- | --- | --- |
| A. Before | The date as one title with its weekday, a hard outline for the chosen day, the name of the day at 28 sp, three rows at the foot | Sound and complete. The weekday and the date are one title of 20 sp that breaks before its year with a long month name, the name of a day that matters (28 sp) is larger than its date, the chosen day has the heaviest frame in the app (a beige wash and a hard 2 dp outline in the accent), and the foot is three rows of one weight, two of them not on the same level (one continues the list of coming days, one is a setting). |
| B. Calm | The weekday as a small gold label (and "Today" at its end when another day is chosen) over the date as an entry of 22 sp, a thin ring for the chosen day, the name of the day as an entry in the accent, the settings as the symbol of the top bar, the whole year as a link under the coming days | The date always fits, the sizes say what is more important, one row is left at the foot. Cheap to build, no new part. |
| C. Day card | The chosen day on a deep card under the grid: the date large in white serif, the name of the day in gold, the text in the card's quiet ink | A strong anchor, and the card is the same green as today's cell. But the grid is the subject of the page and a deep card under it would take that from it; the card is also long where several days fall on one date, and the text behind "Read more" would need the colours of a deep card. The deep cards of the app are for the one thing a page is about. |

**Direction: B.** The rule that came out of it: **the choices behind a set of pages are the symbol of the top bar** (the prayer times page had it, now the calendar pages have it too), and **a way to the whole of a list is a link at the end of the list**, not a row of its own.

## Gotchas

- **A weekday and a date do not fit one title at 360 dp** once a month has a long name; they are two things, a label and a title, and the label has room for "Today".
- **A state that is a choice is a ring** also in a grid: the filled cell is kept for today, which is a fact and not a choice.
