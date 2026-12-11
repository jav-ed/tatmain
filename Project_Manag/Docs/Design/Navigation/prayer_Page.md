# The top of the prayer times page

*Decided 2026-11-02. The owner could not tell how to choose and hear an adhan voice from the page, and said its top was crowded. Three directions were drawn next to the call sheet (drawn in the page's own colors, Olive and Dark, with the gaps in dp). The owner leaned to the deep card and left the mix to the agent. Built in `feature/prayer/times`; the sheet it opens is in `feature/prayer/call/voices`.*

## What was wrong

Measured on a picture of the owner's phone, in dp and approximate.

- The date was a bordered pill as heavy as a button, louder than the one thing the page says, and it pushed the time down by about 85 dp. "My place" looked tappable and was not; the real door to the place is the sliders icon in the bar.
- Every block sat 16 dp from the next, so nothing was grouped. Inside the next prayer the gaps were about 18 dp from the name to the figure, 34 from the figure to the time left and 56 from the time left to the arc, because the figure's line box leaves room under its digits and the arc's drawing has empty board above its apex. The name, the time and the time left read as three things.
- The call row was under the six times, below the first screen, and its "Off" did not say that voices live behind it. From the page to a voice took a scroll, the call page, the switch of a prayer and its sound line.

## Compared

| Option | Composition | For | Against |
| --- | --- | --- | --- |
| A: quiet order | Place and date as two quiet lines, 24 dp of air before the hero, a door row under it, the state in words under a prayer | Smallest change; keeps every row and the date door | Arc shortened and a row added to a tight first screen; two doors to the call |
| B: bells on rows | Place and date in the top bar, a bell on every prayer that opens its call | The familiar pattern, one tap per prayer | Five 48 dp targets beside the times; a bell with a slash on every prayer that is off is an icon without a word; the date door drops to the foot |
| C: deep card | One deep card with the next prayer, the arc and the door | Strongest first view; it is the rule of the [welcome page](welcome_Page.md): the first thing a reader sees of a page is the one thing it says, on its deep card, and what the reader can do stands quiet under it | The card takes about a third of the first screen |

## Chosen: C as the base, with A's quiet top

- **The card** is now a window on the hour (owner's pick of 2026-12-11, [Themes](../Themes/linker_Themes.md)): the sky and land of the home's picture as they stand now (`SceneBand`), with the small label "Next prayer", the name, the time and the time left in the ink of that sky, and the day as one flat line under them (`DayLine`: midnight to midnight, a tick for each of the six times and a dot for now), in place of the arc and the deep card of option C. The door stands under the window on the paper. Where the home's picture has no sky the calm dunes stand in.
- **The quiet top, from A.** The place is one small line over the card. The date is the heading of the list of the day (the weekday and date of the calendar the reader put first, the other calendar and the name of the count under it, a chevron) and opens the calendar, so the calendar door stays. Where the reader's count has no Hijri date it is one plain line.
- **The door** says what a tap does and what is chosen: a speaker, "Sound for Maghrib", what is chosen under it and one word at the end of that line, **Hear and choose** where nothing is chosen (the voices open for listening first) and Change where something is (the word stands beside the state and not beside the title, which broke in two on a phone of 360 dp). The state is Off, or "Needs your phone's permission" where the phone holds the call back, or the quiet notice, or the voice's name (or that it is not on this phone where its recording is gone). The whole row is the target. It is for the next prayer, which is always one of the five (sunrise is never next). The line of the call to prayer stays under the times for all prayers.
- **The sheet** is the adhan voices sheet ([the record](adhan_Voices_Sheet.md): hear every voice with its length and a player, then use one for this prayer in one press or for several in a second step), with **Off** and **Quiet notice** first, so the door can switch a call off too. A call chosen in it while the phone shows no notices asks for them at that moment, in the phone's own question, as the switch of the call page does. The page and the call page open the sheet through one holder (`SoundSheets`).
- **On a day of Ramadan** the card of the fast stands above the window; it is a plain card, as everything is that is not the next prayer.
- **Large text.** From 1.3 the word of the door goes under its lines, because on the end it left the title a third of the row and "Maghrib" broke inside its letters.
- **The figure of the time** ends at its baseline (`Modifier.endAtBaseline`) instead of at the empty room the font keeps under its digits. The arc is on the home overview and the page without a place; `DayArc(cropTop)` is what leaves out the empty top of its board.

## Left out, and why

- **B's bells.** Five targets beside the times, and an icon that says nothing when the prayer is off (a row says its state in words, see the [design system](../../Architecture/design_System.md), and an icon always has a word, the bar of the `mobile-app-quality` skill).
- **A caption under each prayer.** The name column is about 96 dp wide on a phone of 360 dp, so only "Quiet notice" or "Adhan" would fit and never the voice, and on a Friday the Dhuhr row already carries "in place of Dhuhr". The card's door shows the next prayer's call and the call row names every prayer that is on.
- **A door for every prayer on this page.** The door is for what comes next; the call page and its sound lines are the way to the others.

## Where the code is

`times/NextPrayerCard.kt` (the window, the door row), `times/DayLine.kt`, `times/NextPrayerHero.kt` (the face of the next prayer, shared with the home overview), `times/PrayerTimesScreen.kt`, `times/SunArc.kt`; `core/design/scene/window/SceneBand.kt`; `call/CallPageWords.kt` (`soundDoor`, the words), `call/SoundDoor.kt`, `call/voices/SoundSheets.kt`, `call/voices/VoicesSheet.kt`; `core/design/layout/BaselineEnd.kt`. The walkthroughs are `Prayer_Page/*.txt` in the app-skills `Code/Preview/Flows/`, and `SoundDoorWordsTest` holds the order of the door's states.

## Still to look at

The real phone with the real fonts, and the wording "Sound for Maghrib" against "Call at Maghrib" (the sheet says "Sound for Maghrib" as its label over Off and Quiet notice). Row captions can come back if readers ask for them.

On a Friday, while the noon prayer is next, the card says Jumu'ah and the door says "Sound for Dhuhr". The choice is the call for Dhuhr on every day of the week, which is how the call page names it, so a door that said Jumu'ah would suggest a choice for Fridays only; the notice of that call does say Jumu'ah on a Friday.
