# Downloads: the asset center, how the reader sees what exists

*The owner (2026-10-10): the assets are getting very large, so one list is not enough. A place, or several views, where the reader sees what is available, what is downloaded and in which state. This page lists the shapes that fit, rated, and the views we build.*

## The name

The reader sees the word **Downloads** (the word every phone owner knows, and it is what SD4 already calls the page). In the code and docs the concept is the asset center (`feature/downloads/`). If the owner prefers "Asset center" on screen it is one string.

## What the reader has to answer

1. What is on my phone, and how much room does it take? 2. What can I get, grouped the way I think (a language, a reciter, a kind)? 3. What is running, waiting, stopped or broken right now? 4. Where does this come from, who made it, and may I use it that way?

## The options for the shape

| # | Shape | For | Against | Verdict |
| --- | --- | --- | --- | --- |
| 1 | One long list of every pack | simple | thousands of rows (114 surahs times every reciter, 115 translations), no way to see a state | Drop |
| 2 | Tabs by state (Available, Downloaded, Running) | the states are clear | a pack moves between tabs while the reader looks at it, and a reader thinks in kinds, not in states | Drop |
| 3 | **A hub with a card per kind, a list per kind with filter chips for the states, a queue strip on top, and a detail sheet per pack** | matches how people look for things; the counts and the room are on the hub; states are a filter inside a kind, so a pack stays where it is while it changes | more screens, so the parts must be reusable | **Chosen** |
| 4 | Only inline download buttons in the pickers | smallest | no overview, no storage view, nowhere to see what failed | Needed as well (SD3) but not enough alone |

## The views

```
Downloads (hub)
 ├─ the room used: one bar, one colour per kind, the numbers count up when it opens
 ├─ running now: a strip per job (title, stage in words, ring), tap to open it; Pause all
 ├─ needs attention: failed, changed at the source, waiting to continue (with a Continue button)
 ├─ cards per kind: Translations 4 of 115 · 5 MB, Reciters 2 of 3 · 2.1 GB, Adhan voices, Pictures ...
 │    └─ list of that kind: search, filter chips (All, On this phone, Not yet, Running, Needs attention),
 │       grouped (translations by language, audio by reciter then surah), a row per pack
 │         └─ detail sheet: where it comes from, who gave it, the licence (short, long on a tap), the thanks and du'a,
 │            files and size, the stages as a small timeline, actions (Get, Pause, Continue, Delete, Check the files again)
 └─ settings of downloads: Wi-Fi only, ask before large packs, what to do on launch with a waiting queue, delete all
```

Entry points: the menu row "Downloads", the Get button in the translation and reciter pickers (opens the install sheet for that one pack, see [Install experience](install_Experience.md)), the player when a surah of the chosen reciter is not on the phone, the first-run page (SD5), and the banner at the top of the home screen when something waits to continue.

## The row, one reusable piece

`PackRow`: the name, one line of words under it (the size and the maker, or what is going on), one action word at the end and, while something runs, a thin line of progress. Since N11 (2026-10-22) nothing stands in front of the name: a glyph there and the word "Get" at the end said the same thing a hundred and fourteen times on the page of a reciter, and a pack that is here ends its row with a tick. The line and the word fade into each other with the shared motion (below) when the state changes. It is the same row in the manager, the pickers and the player prompt, so a reader learns it once.

## The states and their words

| State | Mark | Action | Words (natural voice) |
| --- | --- | --- | --- |
| Not yet | outline | Get | "0.9 MB from Tanzil" |
| Waiting | clock | Cancel | "Waiting for its turn" |
| Fetching | ring with the bytes | Pause | "Downloading, 0.4 of 0.9 MB" |
| Checking | ring turning | none | "Checking that every byte is as the provider published it" |
| Processing | ring and steps | none | "Building the search index, step 4 of 9" |
| Ready | filled star | Delete | "On your phone" |
| Paused | pause | Continue | "Paused, 0.4 of 0.9 MB kept" |
| Failed | still star, no red | Try again | the reason in plain words, with a du'a for ease |
| Changed at the source | still star | none | "The provider's file is not the one this app knows, so nothing was installed" |

*The Mark column is the plan of 2026-10-10. What is built (N11, 2026-10-22): a row has no mark in front of its name, the state shows in its words, its action word and the progress line, and a pack that is here gets a tick at the end; the rosette of the sheet shows the running states. The record is [the Downloads pages](../../Design/Navigation/downloads_Pages.md).*

## What is built from what

The shared parts live in the design layer so the prayer times, the calendar and the adhan screens use them too: `LoadingBanner`, `ProgressRosette`, `PackRow`, `ExplainedText` (a short text and a longer one hidden until asked, used for licences and, later, for the calculation methods of the prayer times), `SizeText`, `ProviderThanks`. The screens in `feature/downloads/` only arrange them.
