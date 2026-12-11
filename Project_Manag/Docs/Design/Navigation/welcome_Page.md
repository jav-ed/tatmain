# The welcome page (N11, 2026-10-22)

*The page of the first start (route `welcome`, feature SD5 of [Settings and downloads](../../Descr/Features/Settings_And_Downloads/linker_Settings_And_Downloads.md)), the first thing a reader ever sees of the app. The look and why: the versions drawn, the direction and its rules ([Navigation N11](linker_Navigation.md)).*

## Versions drawn

Four versions with the real palettes, light and Night (the Arabic as bars and never typed, the deep card drawn flat).

| Version | What it is | Verdict |
| --- | --- | --- |
| A. Before | Gold Bismillah and serif greeting on the paper, the grey paragraph, the picker, the reciter with its fine print, the button at the end of the scrolled column, the wish under it | Sound and complete. No first impression (a column of eight things at nearly one weight, it looks like a form), the action far down (625 dp on a page of 720 dp, under the fold on a phone of 320 x 640 dp), the wish a caption under the button. |
| B. Paper, bar pinned | The same paper: Bismillah and greeting without a card, the wish under the greeting, the reciter as a plain row, "Start reading" in a bar at the foot | Calm and cheap, and it fixes the reach of the action and the fine print. The page opens on loose type and a form. |
| C. Deep card, bar pinned | B, with the Bismillah, the greeting and the wish on the one deep card of the page and the choices on the paper under it | The first thing is the Bismillah on the deep colour the home and the other pages use for the one thing they say; one card, one action, the choices quiet. **Direction: C.** |
| D. Two rows | C, but both choices as rows that open a page of their own ("Translation: English", "Reciter") | The shortest page, and no list that can grow. But the picker is the one control the settings and this page share, and a row takes the choice off the page: a reader who only wants "English" goes to another page and back. Left. |

**Direction: C.** The deep card is what the goal card, the verdict of the privacy page and the thanks of the credits page already are: the one thing a page says, in the deepest colour. The first page of the app speaks the language of the rest, and what the reader does stands quiet on the paper under it. The rules that came out of it: **the first thing a reader sees of a page is the one thing it says, on its deep card, and what the reader can do stands quiet under it**, **the one action of a page that can grow is pinned in a bar and never stands at the end of the scroll**, **a line of the Quran that must fit steps down in size and is never wrapped (the text is not touched)**, **the fine print of a thing belongs to the page of that thing and not to the page where the reader meets it for the first time** (the source, the bit rate and the style of a reciter are on the reciter's page and in the settings).

## Gotchas

- **The Bismillah does not fit the card on a phone of 320 dp at a fixed size.** With the 16 dp at the sides the card has 240 dp inside for a line of about 245 dp, so the last word stands alone on a second line. `TextAutoSize` (in Compose foundation 1.12.1, no opt-in needed) steps the line down a little at 320 dp and keeps it on one line (card 222 dp); at 360 dp it keeps its 34 sp. The size is measured at each step, so another Arabic font of the settings fits as well.

## The book and the greeting (owner, 2026-11-03)

- The card says the Bismillah and "Assalamu alaikum" with the wish "May Allah put baraka in your reading." There is no "Welcome.": the greeting is the welcome.
- The Quran of the Rishta Web book (`QuranBook`, [the Quran mark and book](../quran_Mark.md)) opens under the card, the one thing on the page that moves. The Bismillah is seen first and the book begins a beat later.
- The book takes about 170 dp, so on a phone of 360 by 780 dp the second choice (the reciter) is below the fold; "Start reading" stays in its bar. With the system setting "remove animations" on, the book is shown open at once; Battery saver does not change it.
