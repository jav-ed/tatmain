# The calendar pages (N11, 2026-10-22, the month page new 2026-12-24)

*The calendar: the month page, the days that matter and the converter (the settings page was done with [the choice controls](choice_Controls.md)). The versions drawn, the direction and what to know when building ([Navigation N11](linker_Navigation.md)), on the 24 dp margin of [the page frame](page_Frame.md).*

## The month page: the moon and the days until Ramadan (2026-12-24)

The page before was a grid with a panel under it: complete, and with nothing on it that belongs to the Islamic calendar alone. The owner asked for much more, and for one thing above all: **how many days are left until Ramadan has to be there whenever the page opens**.

| Version | What it is | Verdict |
| --- | --- | --- |
| A. Moon of the day | A night sky with the selected day beside its moon, the month under it | Taken as the first view: a Hijri month is the moon's, so the picture says what the page is |
| B. A moon for every day | The moon of each night in the grid instead of a mark | Beautiful, but the figures get smaller and the grid taller. A choice in Calendar settings, off by default |
| C. The year as an arc | The way to the next Ramadan and Eid on an arc with the number of days | Taken as the second view, with a change: every day counted to has the whole arc for itself, so nothing is crowded where Ramadan and Eid al-Fitr are close |
| D. The month on one card | The old page with better type | Calm, but still only a grid |
| One view with the moon riding the arc | A and C drawn into each other | The moon gets small and covers the very stretch to Ramadan it should show |
| A line of the year under the grid | One view, the days left at the foot | The most asked question would be the last thing on the page |

**Direction: A and C as two views with a swipe (the owner's idea), and the days until Ramadan said in words on the first one too**, so they never wait behind the swipe. The names under the arc switch the day by a tap: a second swipe inside the first would not be found.

Two rules of 2026-10-22 stay: **the choices behind a set of pages are the symbol of the top bar** (the prayer times page had it, now the calendar pages have it too), and **a way to the whole of a list is a link at the end of the list**, not a row of its own.

## Gotchas

- **A weekday and a date do not fit one title at 360 dp** once a month has a long name; they are two things, a label and a title, and the label has room for "Today".
- **A state that is a choice is a ring** also in a grid: the filled cell is kept for today, which is a fact and not a choice.
- **The light of the moon is cut where a pager ends.** The room of the bar and of the status bar belongs inside the pages of the sky, not above the pager.
- **A star beside a word reads as a full stop**, so there is none where the words stand (`NightSky.kt`).
- **The Home prepares this page before it is opened**, so only a page that has a place on the screen may claim the system bars; every claim is its own and is taken back alone (`core/design/theme/SystemBars.kt`).
- **A pager takes every sideways drag, also where it has no page to show**, so the swipe back to the Home died on the first view. The sky has a finger of its own that leaves that way alone (`FaceSwipe.kt`); on the grid the months keep both ways.
- **The Arabic month name stands beside the number**, where a long one can take a second line without making the sky taller. An Arabic word must never be broken: at large text it has a line of its own.
- **Three navigation buttons drawn over a list make both unreadable**: the page ends above them.
