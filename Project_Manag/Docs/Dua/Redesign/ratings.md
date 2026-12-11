# Duas redesign: facts and ratings

*Why the direction is a mix: the shape of the data, the gap of each page, and the options of each page with their scores. The result in words is in [the pages as chosen](pages.md).*

## The facts that decide

Counted on 2026-11-06 in the held list of Quran.com (`Duas/duas.json`, format version 2). Recount with `uv run Code/Development/Duas/dua_facts.py` whenever a list is imported again, and correct the page where a number moved.

| Fact | Number | What it decides |
| --- | --- | --- |
| Topics, duas, places, ayat | 9, 101, 467, 820 | nine entries fit the first page, but 101 duas need a search |
| Duas with several passages | 89 of 101 (median 4, most 22, 11 have more than 8) | the page of a dua is a list of passages, not one text: it is lazy, tells where the reader is and lets the reader jump |
| Duas with one passage | 12 of 101 | the same page with one card, never a second design |
| Size of a dua | median 6 ayat, most 35 | a row says its size ("7 passages · 11 ayat"), a title cannot |
| A place | 310 of 467 are one ayah, the longest is 18 ayat (26:142-159) | a card is as tall as its passage and a very tall card is normal |
| Places shared | 139 different places stand 467 times, the most shared (59:10) is in 17 duas | listening and sharing belong to the passage, not to the page |
| Duas in a topic | 4 to 28: five topics have more than 8, four have up to 8 | a search above 8; a topic of 4 would look empty, so its emblem rests under the list |
| Length of a title | median 28 characters, longest 63, 19 are over 40 | rows and tiles wrap a title, nothing may assume one line |
| The words of the titles | 45 begin "Duas for", 38 say "Quran", 7 say "Verses", 1 promises a transliteration the app does not have | [a decision of the owner](blocks_And_Decisions.md#decisions) |

## Where each page falls short

| Page | Today | The gap |
| --- | --- | --- |
| The first page | nine rows of name and count, one caption | no search, nothing of today, nine equal rows that say nothing of what is inside |
| A topic | rows of title and place | a row of a long dua says "15 passages" and nothing of how long, 28 rows have no search, a short topic is four rows and an empty page |
| One dua | one white card with every passage, two arrows in the head | all passages are composed at once (22 on a phone), no sense of where one is in a long dua, nothing to listen to, share or save, and it looks like none of the rest of the app |
| The home slide | the same nine rows as the first page | repeats the first page inside a slide that exists for a glance |
| The line on the page of all features | "Duas", the hand-and-heart icon, the figure 101 | nothing: it says what it holds |
| A build with no duas file | a hard stop with its reason | by design (no soft fallbacks); only a choice saved in one of our own builds reaches it, so no page is drawn for it |

## How the options are rated

Four criteria, a score of 1 to 5 for each, total out of 30. The scores are the agent's judgment, written down so the owner can overturn any of them; a difference of two points is taste, not proof.

- **Fit** (counts twice): dignified, joyful and calm as [DESIGN.md](../../../../DESIGN.md) asks, a high-end feel, warmth where the reader explores and focus where the reader reads, nothing generic.
- **Data** (counts twice): works for what the 101 duas really are, from the facts above.
- **Robust:** holds at large text, narrow and wide windows, the mirrored layout, long titles and long lists.
- **Cost:** 5 is cheap and safe to build, 1 is large or risky.

The total is Fit × 2 + Data × 2 + Robust + Cost.

## Options per page

### The first page

| Option | Fit | Data | Robust | Cost | Total | Verdict |
| --- | --- | --- | --- | --- | --- | --- |
| A. Rows with Lucide icons: search, today's dua, one row per topic | 3 | 3 | 5 | 5 | 22 | calm and safe, but it is today's page with icons: nine equal rows with a generic icon each, for names that are the provider's |
| **B. Tiles in two columns with emblems**, rows at large text | 5 | 4 | 4 | 3 | **25** | the base: nine entries get the room of a screen and a half and carry the emblems |
| C. One flat list of all 101 duas, topics as chips | 2 | 2 | 3 | 3 | 14 | dropped: 101 rows are a database, and the nine topics (the provider's curation) hide behind chips |

**The mix:** B, with the search of C (names only) and the rows of A for large text.

### A topic

| Option | Fit | Data | Robust | Cost | Total | Verdict |
| --- | --- | --- | --- | --- | --- | --- |
| **A. Rows with context:** emblem header, a size on every row, search above 8 | 4 | 5 | 5 | 4 | **27** | the base: it works for 4 duas and for 28 |
| B. A card for each dua, the size as chips | 3 | 3 | 3 | 3 | 18 | dropped: 28 cards of prophets with wrapped titles and chips inside are heavy and slow to scan |
| C. Rows as today (title and place) | 2 | 3 | 5 | 5 | 20 | the incumbent: honest, and blind to length |

**The mix:** A, plus the emblem resting where a short list ends (the facts: four topics have up to 8 duas).

### One dua

| Option | Fit | Data | Robust | Cost | Total | Verdict |
| --- | --- | --- | --- | --- | --- | --- |
| **A. A card for each passage, a position pill** | 5 | 5 | 4 | 3 | **27** | the base: 89 of 101 duas are lists of passages, each with its own actions |
| B. One passage at a time, swipe or tap | 4 | 2 | 3 | 2 | 17 | dropped: 15 passages become 15 pages and no whole, and a sideways swipe fights the slides of the home and a long text |
| C. Continuous reading, a banner for each surah | 3 | 3 | 4 | 4 | 20 | dropped as a mode: a passage has no place for its actions and a long page has no landmarks |

**The mix:** A. From C it keeps the surah leading each card; from B it keeps the jump, as the sheet of the pill.

### The actions of a passage

| Option | Fit | Data | Robust | Cost | Total | Verdict |
| --- | --- | --- | --- | --- | --- | --- |
| **A. Three visible actions** under the card: Listen, Share, Open in the reader | 4 | 5 | 4 | 4 | **26** | the card says what it can do, and a thumb reaches all three |
| B. One menu behind a dots icon | 3 | 3 | 5 | 4 | 21 | hides the point of the page behind a tap |
| C. Only "Open in the reader" (today) | 2 | 2 | 5 | 5 | 18 | nothing to do with a passage but leave |

### The emblems

| Option | Fit | Data | Robust | Cost | Total | Verdict |
| --- | --- | --- | --- | --- | --- | --- |
| A. A Lucide glyph in the medallion | 3 | 4 | 5 | 5 | 24 | right for controls, generic for a topic |
| **B. An emblem drawn by us for each topic** | 5 | 4 | 4 | 3 | **25** | the first page is a place to explore, where the app is warm and expressive, and the app already has a family of drawn marks |
| C. No emblem, type only | 3 | 3 | 5 | 5 | 22 | calm, but then nothing tells the nine topics apart at a glance |

B wins narrowly. The emblem sits in a slot (the medallion), so Lucide glyphs in the same place are a one-line change if the owner prefers them.

### The home slide

Judged by reasoning and not drawn; Z-D13 draws it first.

| Option | Fit | Data | Robust | Cost | Total | Verdict |
| --- | --- | --- | --- | --- | --- | --- |
| A. As today: the nine rows again | 2 | 3 | 4 | 5 | 19 | repeats the first page where a glance is all there is time for |
| **B. Compact:** today's dua and a strip of the nine emblems | 4 | 4 | 4 | 4 | **24** | one thing to read and nine ways in |
| C. Today's dua only | 4 | 2 | 5 | 5 | 22 | no way to browse from the slide |

## Dropped by the rules, not by a score

- **A clipped line of the Arabic in a row** (the opening of the first passage) would shorten the words of Ar-Rahman on the screen: the [Quran text boundary](../../Decisions/quran_Text_Boundary.md) forbids it. Rows carry our own words only; a card shows a passage whole.
- **A dua of the day that we choose by hand** is a curation we do not write. The day's dua is a plain rotation through the list.
- **A new ornament.** The deep card keeps the lattice and the thin gold frame that the app already has; the Islamic touch as ornament stays an open decision ([PRODUCT.md](../../../../PRODUCT.md)).
- **The eight-pointed star** in any emblem: it is overused in the app.

## What this changes in the earlier verdicts

[The pages](../screens.md) chose rows over tiles and no icon for each topic, because the topics are the provider's names, so a picture for each would be a guess, and tiles break at large text. Three things changed the answer. The emblems are ours and never claim to be the provider's meaning: each topic keeps its name in words, and the emblem only tells the nine apart at a glance. At a large text size the tiles are rows, so nothing breaks. And the app keeps its layout left to right on a phone, so a grid has no mirrored order to get wrong. The other verdicts of that page stand: one page for a dua with its passages under each other, the Arabic and the translations from the reader through a slot, the data from the build's file. The surface with a hairline (verdict B there) is replaced by a card for each passage, and the two arrows of the head move to the foot as "Previous dua" and "Next dua".
