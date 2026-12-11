# Calendar: special days

The days that matter, as a source gives them. **The source is Wikipedia's page on Islamic holidays**, read on 2026-10-11 (the dates and the notes on who observes a day are its words, nothing is added from memory). It is a neutral list, not a scholarly ruling; the owner decides which days the app shows by default and which source stands behind the longer texts ([to decide](../../Live_Working/Owner_Checks/to_Decide.md)). The Hijri dates below are the ones the page gives.

| Day | Hijri date | Note from the source |
| --- | --- | --- |
| Islamic New Year | 1 Muharram | |
| Tasu'a | 9 Muharram | Primarily Shia |
| Ashura | 10 Muharram | |
| Arba'een | 20 or 21 Safar (40 days after Ashura) | Primarily Shia |
| Eid-e-Shuja' (Eid-e-Zahra) | 9 Rabi' al-Awwal | Primarily Twelver Shia |
| Mawlid an-Nabi | 12 Rabi' al-Awwal | Not observed by Wahhabis, Deobandis or Ahl-i-Hadith (the source's words) |
| Laylat al-Raghaib | 2 Rajab | |
| Laylat al-Mi'raj (Isra and Mi'raj) | 26 or 27 Rajab | The date is disputed |
| Laylat al-Bara'at (Mid-Sha'ban) | 15 Sha'ban | |
| Ramadan begins | 1 Ramadan | Month of fasting from dawn to sunset |
| Laylat al-Qadr | 21, 23, 25, 27 or 29 Ramadan | Most often 23 for Shia and 27 for Sunni (the source's words) |
| Jumu'atul-Wida | The last Friday of Ramadan | |
| Eid al-Fitr | 1 Shawwal | |
| Day of Arafah | 9 Dhul Hijjah | |
| Eid al-Adha | 10 Dhul Hijjah | |
| Hajj | 8 to 13 Dhul Hijjah | |
| Eid al-Ghadir, Eid al-Mubahalah, birthdays of persons, and the regional days (Chaand Raat, Akhiri Chahar Shambah) | as the source gives them | Shia only or regional |

**Not on that page, so not written in the app yet:** the days of Tashreeq, the recurring days of fasting (the white days, Mondays and Thursdays, six days of Shawwal, the day before Ashura), and the first ten days of Dhul Hijjah. They need a scholarly source the owner chooses (C10 in the [features](features.md)), never written from memory, as the Quran text is never typed from memory.

## In the code

`core/calendar/SpecialDays.kt` holds the table above as data, with the source's notes as written. **A date that sources give in more than one way is kept as all of them** (Arba'een on the 20th and the 21st, Laylat al-Mi'raj on the 26th and the 27th, Laylat al-Qadr on the five odd nights), so the app never states one as if the other did not exist. The last Friday of Ramadan is the last Friday that the reader's own count and adjustment put inside the month. The day texts (short and long) are not written yet: the source gives only names, dates and notes, and a text needs a source the owner chooses.

## What the app shows

**Built 2026-10-11.** For each day: its name, when it falls in the Hijri year **as the sources give it** (one date, several, a stretch or the last Friday of a month), the Gregorian dates in the reader's count and adjustment, the **source's note word for word** where it names who observes the day, the time left, and a **short text** with a **longer one behind "Read more"**. The short text says the date follows the reader's count; the longer one says that communities that begin a month by sighting the moon can keep the day a day earlier or later, that the sources give more than one date where they do, and where the reader's own adjustment is. A day that the source says is observed mainly by one community carries that note, so the reader sees who it is for and is not told it is for everyone.

**Not shown, on purpose:** **what each day means.** The source gives names, dates and notes only, and a text of meaning (what happened, what is recommended) needs a source the owner chooses, never written from memory (the same boundary as the Quran text: our own claims about religion need a named source). Until then the page says only what it knows. Which days are shown by default, whether the days of one community can be switched off in the settings, and the wording of the notes are the owner's choices ([to decide](../../Live_Working/Owner_Checks/to_Decide.md)); today all days of the list are shown.
