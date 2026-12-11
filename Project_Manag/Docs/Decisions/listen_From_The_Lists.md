# Decision: listening from the lists of the All surahs page (A8, N3)

**Status (2026-10-21):** the agent's choice after weighing the options below, owner may overrule. The page and juz can be played since the same day ([Playing a page or a juz](play_Spans.md)), but only from the sheet of a held ayah, and a surah needed the reader first. The common wishes (the surah of Friday, the juz of the day in Ramadan) deserve one tap from the list where they are found. The owner asked for ergonomics to come first.

## The options

| Option | For | Against |
| --- | --- | --- |
| **L1. A quiet play button at the end of every row (chosen)** | the pattern of every music app, one tap, the same on every list (surah, juz, hizb quarter, page, ruku, manzil), the row itself still opens the reader | the end of the row is already used by the Arabic name and the count, so the button takes width |
| L2. The number ring plays | no extra width | nothing says it plays, and the ring is the way the eye finds a place |
| L3. A long press on a row listens | no new element | the long press of a surah row already opens its facts, and a hidden gesture was the problem on the ayah |
| L4. A "listen mode" switch on the page, a tap on a row then plays | one switch for all rows | a mode, which the reader must remember to leave |
| L5. Only the surah rows get a button | fewer icons | the juz of the day is the second common wish |

**Chosen mix:** L1 on every list, drawn small and in the quiet colour so that a hundred and fourteen of them do not shout, with a target of 48 dp. A surah row plays the surah like the top button of the reader does (what is chosen for after a surah applies), the other lists play the entry as a span of parts, like a page or a juz.

## What it does and what is open

- A tap on the button starts the recitation in the voice chosen in the settings and the player bar appears; the reader is not opened. Audio that is not on the phone says so in the bar, as everywhere.
- The row that plays now shows pause in the accent colour (and play in the accent colour while it is paused), and its button pauses and resumes instead of restarting; every other button starts its row. Which row plays is told by what the player holds (a surah that plays whole or from an ayah on, or the title of the page, juz or run that plays); the logic is in `entries/ListenFromLists.kt` because it joins the list and the player. A screen reader hears "Pause Al-Baqara", "Resume Al-Baqara" or "Listen to Al-Baqara". A mark on the row itself is not built.
- Look, changed 2026-10-21 (N11 of the navigation design): the button is a thin ring with the play triangle in it (`RingMark`, the same ring as the steppers), quiet beside the gold ring of the number at the other end of the row, and the ring and the glyph take the accent on the row that plays or is paused. The place of revelation left the surah row (it is on the surah card of the reader and on the facts page), so the translations of the names no longer wrap, and the juz, hizb, page and ruku rows say where they begin and end in one line ("3:93 – 4:23").
- Width: the first drawing (a 44 dp button and the row's full gap) made the details wrap on a 360 dp phone ("The Opening · Meccan" broke into two lines, a juz row grew to four). The button is now 40 dp wide and sits 10 dp closer to the Arabic name; only the longest English names still wrap, as before. Pictured offscreen at 360 dp (the surah list, the juz list, and a juz played from it); not seen on a phone.
