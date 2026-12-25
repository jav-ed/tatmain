# The player sheet

*Owner, 2026-11-02: "in here we might need 3 tabs, i dont know. you tell me", and the feature that was asked for: "you have a integrated view where you see the current ayah, the ayah before and the next one. do you think its hard to get that?", with the way out made easy: "it should be very easy to go directly to the current ayah and also go back to the selection of all surahs", and "feel free to first draw widgets to get a proper feeling". The agent drew the versions, chose and built; the owner's word on the look is open ([to look at](../../../Live_Working/Owner_Checks/to_Look_At.md), [to decide](../../../Live_Working/Owner_Checks/to_Decide.md)).*

The ayah view is not hard to get: the text, the script, the translations and the saved ayat are already in the app state, and the reader's own pieces draw them. What took care was the layer rule (a feature never imports another), solved by handing the view to the sheet as a slot, the way the face of the reciter is handed in.

## What was wrong

The sheet of 2026-10-21 had two pages, "Playing" and "Options", and was looked at against [DESIGN.md](../../../../DESIGN.md) and the bar of the `mobile-app-quality` skill:

- **It showed no ayah.** The sheet covers most of the reader, so the listener saw a remote control and the name of a surah and none of the words: the one thing the app is for was missing from the place where the recitation is held.
- **Two jobs on one page.** The transport (steps, seek bar) and the ways out (the reader, the surahs around, the reciter, stopping) shared the first page. On a phone of 780 dp the page ended below the edge, and its last row was the one destructive action, "Stop and close the player", where a thumb that scrolls to the next surah lands.
- **The commonest controls had the weight of the rarest.** Seven figures in a row (−10, −5, −1, the button, +1, +5, +10): the step by one is used all the time and the step by ten rarely, yet both were a small plain figure of one size, and nothing said what they count.
- **No way to the list of surahs,** and the way to the reader at the ayah that plays was one of five rows that look alike: three of them had the same icon, and two led to the same surah ("Next surah" and "Next Meccan surah" in the picture of Yaseen).
- **The reciter stood alone** between that group and the stop button, with no group of its own.

## The versions drawn (the tabs, until 2026-12-11)

| Part | Version | Verdict |
| --- | --- | --- |
| The pages | A. Two pages as before, the view added to the first | The first page would hold the view, the transport, the seek bar and five rows: one long scroll of unrelated things |
| | **B. Three pages: Current ayah, Go to, Options** | **Chosen.** One job each, and the owner's own proposal ("current ayah, navigation, options") |
| | C. Four pages, the reciter on its own | A page for one row. The reciter stays one row of Options and opens the page of the reciters |
| The ayah view | **A. The reader's own mark: the ayah that is recited has the soft wash and the accent bar, the ones around it are a size smaller in the quieter ink** | **Chosen.** What the listener learned in the reader reads here, in every theme, and the Arabic stays dark on paper |
| | B. The ayah that is recited on a deep card | A second reading look for the Arabic (light on dark) next to the reader's, and the words of Ar-Rahman are not a card of a different material |
| | C. Centred lines that fade out above and below | The Arabic runs from the right and the translations from the left, and the reader sets both at the start: centring is a third alignment, and a fade dims text that has to stay readable |
| The foot | **A. The seek bar and the three buttons under every page** | **Chosen.** Pausing, stepping and seeking from wherever the listener is; a change on Options (the speed, the reciter) is heard at once with the pause under the thumb |
| | B. The transport only on the first page | A listener who goes to Options to slow the recitation cannot pause it there |
| A recording played whole | A. One sentence on the first page and the foot as it was | Dropped. It tells the listener that something is missing and not what to do, and the two step buttons stay dimmed for as long as it plays |
| | **B. A page that says why, with the reciter and the surah named, and two ways on: the reader and the page of the reciters; the foot is the round button alone** | **Chosen.** The app still never guesses where an ayah begins. The listener learns that it is this recording, not the app, and has two things to do, and nothing in the foot is dead |
| | C. A bar of time and a skip by seconds | Built with B (2026-12-13). The clock runs only while the controls are visible. A seek keeps a paused recording paused. |
| The two places | A. Two rows among the others of "Go to" | They are what a listener goes to most and the page had no way to the list at all |
| | B. One block at the top: the deep card "Show in the reader" with the row "All surahs" joined under it | Chosen first, as the pair at the top of the main menu; the owner found the two did not weigh the same (2026-12-04) |
| | C. One deep card split into two equal halves, each a door with its sign, name and line; the halves stack at large text | Built 2026-12-04; the owner found the two halves still weighed the same on the phone (2026-12-05) |
| | **D. The reader is the one deep card; "All surahs" is the first quiet row of "Other surahs"** | **Chosen** (owner, 2026-12-05: "Reader clearly stronger"). The deep card holds "Show in the reader", its line and the arrow in a gold circle, with the gold line of the recitation along its foot (`ReaderDoor.kt`); the quiet row with the Quran mark leads the group of the previous and the next surah, where a listener looks for another surah (since 2026-12-11 the row is [Go to a surah](surah_Sheet.md), with All surahs at its foot) |
| The second tab | **"Go to"** | **Chosen.** It is the app's own verb ("Go to ayah 34" in the banner, the group the rows were in) and it is the shortest word on a row of three tabs. The owner's word "Navigation" is kept out because it names the part of the app and not what a listener does; it is one string, `Pages` in `PlayerSheet.kt` |

## One face, two doors (2026-12-11)

*The tabs are gone. Owner's craft pass: the player reads as a high-end product, the controls bare, the words of the Quran whole on the first screen. Drawn as "B tight" and then fixed in three details; the boards are in `Scratch/Design/Doc_References/Craft/` (`board_player_pick_*`, `board_pf_*`).*

| Part | Version | Verdict |
| --- | --- | --- |
| The pages | A. Three tabs (Current ayah, Go to, Options) | Dropped. The tabs took a row of the sheet and the first screen showed controls but not the ayah |
| | B. A tall face and a bar of three small sheets | Dropped. Three more places to open for what a listener does rarely |
| | **C. One face with two doors, "Go to" and "Options", that open a page each** | **Chosen** (manager, 2026-12-11). The face holds what is done most: the hour's band with the surah and where it is, the reciter's face on the band's rule, the seek bar, the transport, then the ayah, whole, with its translations |
| The corner badge | A. None | The calm choice, but the swipe is then the only visible way out |
| | **B. The way down: a chevron in a rule-ringed circle, "Close the player", 48 dp** | **Chosen.** A job for the corner and a visible exit; Back and the pull close it as well |
| | C. Save this ayah | A second action beside the held-ayah sheet, competing with the title |
| The doors | **A. A word on a fine rule with an arrow at its end** | **Chosen.** The arrow carries the door where the rule is faint (at night); the family of the approved buttons |
| | B. Without arrows | Reads as headings |
| | C. One rule and a hairline between | Calm, but ambiguous |
| The slider | **A. A gold notch where the recitation is while a finger holds another ayah** | **Chosen.** The lens above the finger already names the ayah held; the notch adds the place that plays. 1.5 times the track above and below it, gone when the finger lets go (`keepsPlace` on `SeekBar`) |
| | B. A hollow thumb left behind | The runner-up |
| | C. A bubble with a line | Crowds the transport |
| After the controls scroll away | **One pinned line**: a fine rule that fills with how far through the surah, the name, the ayah and the pause | **Chosen.** Also under every page a door opens, so the recitation can be paused from there (`PinnedLine`) |

- **The face** (`PlayerFace.kt`) is one scroll: the head, a line of note when there is one, the transport, the doors, the ayah. The pinned line comes when the pause is half out of sight. While the pinned line is up (the listener reads below the controls) the view follows the recitation: the next ayah comes to the top of the room. At the top nothing moves, the ayah fades over in its place. The ayah before is no longer drawn: the controls come first and the ayah follows.
- **The head** (`PlayerHead.kt`). With the home's picture on (the default) the words stand on its hour, the band ends at one fine rule, and the reciter's face (a photograph or its mark, 88 dp) stands on that rule, half on the band, with the name beside it in the serif, both one door to the page of the reciters ("Change the reciter", a target of 48 dp, a small arrow beside the name; the manager, 2026-12-11: changing the reciter was too far away; the row in Options stays); a name of more than three lines is cut with an ellipsis and the screen reader still has all of it. With the picture off it is the same head on paper. A recording played whole says "Whole surah" under the name. The reason and two ways on (the reader, another reciter) take the place of the ayah. When the engine reports a duration, the sheet shows elapsed and total time, a time bar and steps of ten seconds. With no known duration the listener can still pause. No ayah position is inferred.
- **The pages of the doors** (`SubPage.kt`): the arrow back and the name of the page in the serif, then the page ([GoToPage], [OptionsPage]), the pinned line under it. Back returns to the face from a page and closes the sheet from the face; Back in the list of surahs ("Go to a surah") returns to the face (`App.kt`; not provable in a flow test, the desktop test scene does not deliver Back: phone check); a screen reader's "Close" does the same.
- **The transport** (`Transport.kt`, `GlyphButton`): bare solid glyphs of one weight (previous and next are filled triangles with a bar, the pause is the heavy Lucide pause), a pressed disc of the ink and a target of 48 dp or more (the pause 64 dp). The step buttons carry their words under the glyph.
- **At large text and mirrored:** from 1.3 times the text the doors stand one under the other; the head's words keep the room of the badge, the face's rule and the track fill run from the reading side, and the steps and arrows turn round.


## The parts before the face (B, A, A, B)

- **The ayah view.** The ayah that is recited followed by the one after it (the face has no ayah before it since 2026-12-11), in the script and the translations the reader chose, laid out as the reader lays it out (Arabic only, translation only, or stacked; side by side stacks, as in the reader on a narrow screen). The ayah that is recited has the reader's wash and accent bar; the one after is 0.8 of the Arabic size and 0.85 of the translations, in the quieter ink. The last ayah has none after it. When the recitation goes on, the view fades over to the next ayah (at once when less motion is asked for, and while a finger drags the seek bar). While the finger drags the bar, the view and the line under the surah's name show the ayah under the finger and the recitation moves only when the finger lets go. A long ayah is never cut. A line that the edge of the room cuts through fades out (`scrollFade`), so a face that goes on reads as one that goes on. A recording played whole that cannot say which ayah it is at (a surah in one file whose times are missing or do not fit the file) has a body of its own, `WholeSurahPage`: "No ayah is shown for this recording" (the owner read the first wording, "plays whole", as a bug, 2026-11-04: say what the listener misses, in the listener's words), why in one sentence (the app does not know where each ayah begins in it, and it never guesses), and two rows, "Show in the reader" (the surah from its first ayah) and "Choose another reciter" (a voice recorded ayah by ayah can be followed).
- **Go to.** The reader first, as one deep card ("Show in the reader" with "Al-Baqara · ayah 34" and an arrow in a gold circle) with the gold line of the recitation along its foot; then "Skip ayat" (−10, −5, +5, +10 in one row) and "Other surahs": the row that opens [Go to a surah](surah_Sheet.md) with the Quran mark (the next of each place of revelation, any surah and All surahs are there since 2026-12-11), then the previous and the next surah, each with its number and name. A step that has no surah (the ends of the Quran) is left out.
- **Options.** The reciter first (one row that opens the page of the reciters), then the choices as they were, in their order (speed, repeating each ayah, a range, a page or a juz, what happens when the surah ends, the sleep timer), and "Stop and close the player" last, where a thumb that scrolls is not on its way to anything else.
- **The controls.** The seek bar, which over a long surah has a ruler (a finger on it brings the ayah in large figures with the ayat around it, and going up steers finer: [the ayah scrubber](ayah_Scrubber.md)), then "Previous ayah", the pause or play (64 dp) and "Next ayah", each step with its words under the glyph. A recitation that is a range, a page or a juz has no seek bar (its few ayat are moved through with the buttons). A recording played whole has neither the bar nor the two steps: the pause stands alone in the middle.
- **Height.** The face can use up to 86 % of the free height, capped at 780 dp. Its band reaches both edges. In the reader, when the recording follows the ayat, the face ends just below Go to and Options. The other pages can use the full allowance.

## Opening the player (2026-12-13)

On Home, tap the portrait or the words to open the reader where the recitation is playing. Tap again in the reader to see playback controls, Go to and Options. The reading page already shows the ayat. Elsewhere the bar opens the fuller sheet with its reading view. For a recording without ayah times, the reader opens at the start of the surah and the sheet explains why.

Swipe up anywhere on the bar for the menu, including over Play or Pause. The first movement past touch slop chooses the direction. An upward drag of 32 dp opens the menu on release. A sideways seek can still move up for fine control. A tap on Play or Pause only changes playback. Pulling up the sheet to open the reader is available only outside the reader.

## From the sheet to the full reader (2026-12-03)

*Owner: the first page shows about three ayat, and the whole reader at the ayah that plays is "often what you want"; a double tap or an icon. Then, on the first pictures: pulling the sheet up by its top could open the full reader, so the close and the expand buttons are not needed, and their corner could hold the way to all surahs; no button for the next surah ("All surahs" leads there).*

| Version | Verdict |
| --- | --- |
| A. An expand button beside the cross | Built first, then dropped for C: two small icons in the corner, and the pull already says "bigger" |
| B. Two taps on the ayat | **Kept.** Where the eye already is; only the double tap is listened for, so a tap, a scroll and a hold stay the page's |
| **C. The sheet pulled up by its top opens the full reader** | **Chosen**, the owner's idea. The sheet rises with the finger, its paper reaching down to the edge, and opens the reader past 96 dp or on an upward flick, otherwise it sinks back. Only a drag on the header, the tabs or the foot lifts it, never a scroll of the ayat, so reading to the end of the page opens nothing |
| D. A swipe up anywhere on the sheet | Fights the scroll of the ayat |

- **The corner holds the way down** (2026-12-11; "All surahs" with the Quran mark stood there from 2026-12-04, now it is the first quiet row of "Other surahs" on "Go to"). The sheet closes by that button, by a pull down, a tap on the dim layer and Back, and a screen reader has "Close" and "Open in the reader" as actions of the sheet (`SheetHost`: `dismiss` and a custom action). Back is taken by the sheet itself (`NavigationBackHandler` in `PlayerSheet`), so it does not leave the screen under it.
- **Where the code is.** The pull is `SheetPull` (an offset below zero, only with `onPullUp`) and `SheetHost(onPullUp = label to action)`, so any sheet with a larger place behind it can have it; the player passes it in `App.kt` (`readerPlace()` in `PlayerLayer.kt` is the one rule for the place: the recited ayah, or the first of the surah for a recording played whole). `SheetPullTest` holds the rise, the opening and the sinking back.

## A scene in the player (2026-12-05)

*Owner, 2026-12-04: the backgrounds of the home, the adhan screen and the player could be one central place of pictures ("Yes, central scenes"). The scenes are one library since then (`core/scene`, `core/design/scene`, [Backdrop layers](../Home/backdrop_Layers.md)); this is where the player would use them. The boards are in `Scratch/Design/Doc_References/Player_Background/`. The agent drew and chose, and the owner said build it.*

| Version | Verdict |
| --- | --- |
| A. Paper, as it is | The baseline: calm, but the player has none of the hour the home and the adhan screen have |
| B. The head of the sheet stands on a band of the scene, the page under it paper | **Taken, made slimmer.** The surah and the reciter stand in the hour and every ayah stays dark on paper. At 190 dp the band took the room of the ayah view, and the marks sat on squares of paper |
| C. The whole sheet is the scene, the ayah that is recited on a card of paper | Dropped. The card covers the land, so the scene hardly shows, and the neighbours and the foot leave the reader's paper |
| D. The page of a recording played whole opens a framed window onto the scene above its words | Taken, dropped 2026-12-11: the band of the face is its scene for every recording, so the body has no second window |
| E. The strip above the sheet shows the sky instead of the dimmed page | Dropped. A strip with the tip of a minaret, and the reader under the sheet is no longer seen |

**The direction, built: B made slimmer** (and D, until the face of 2026-12-11, where the band ends at one fine rule instead of a step into the paper and the reciter's face stands on it, see "One face, two doors"). The head is 40 dp taller than on paper: the scene of the home's picture at this hour stands behind the surah, the ayah and the reciter, its horizon at the foot of the band, and its land ends in a short step of 10 dp into the paper of the page, with no haze over the picture (2026-12-11). The two marks sit on small discs of the sheet's paper. The ink of the head is chosen for the sky behind its lines (`SceneInk.chooseOver`), dark by day and light at night, with a veil only where neither ink reads. The page of a recording played whole holds the same scene as a framed window above its words, and its head stays on paper, so the scene is not shown twice. The scene is the home's own (a drawn place included, through `HomeSettings.drawableWith`), stands still in the player and is drawn only for a picture with a sky; the paper pictures and the patterns leave the plain head. The switch "The home's picture" in Options (on by default, `ReadingSettings.playerScene`) gives the paper back. The scene is not mirrored, so the subject of a picture may stand behind the reciter's mark; the ink and the discs keep the head readable over it. Not decided yet: whether the head shrinks at large text sizes, and whether the scene moves with the hour while the sheet is open.

## Rules that came out of it

One line in the [design system](../../Architecture/design_System.md) under Pages and rows: a control surface that has something to show shows it, the controls used most stay under every page, and the two places a listener goes to most are one block.

## What to know when building

- **The layers.** The ayah view is drawn in `entries/player/PlayerAyahLens.kt` and handed to the sheet as a slot (`AyahLens`), the way `reciterMark` is. `feature/player/sheet/` never imports the reader. The precedent is `entries/dua/DuaPassageText.kt`.
- **One place decides what the reader shows.** `ShownTranslations` (`feature/reader/ayah/translation/`) holds which translations, in which size, with which names; the reader's list and the view both ask it, so the view can never show a translation the reader does not. `TranslationLines` was taken out of the row of an ayah for the same reason, and `ArabicAyahText` gained `style` and `color` for the quieter ayat.
- **The wash and the bar** of the ayah that is recited are copied from `AyahRow` (about ten lines, `Modifier.reciting` in the view, with a comment saying so). When a third place needs them they go to `core/design`.
- **The view's role words** are state descriptions: "Reciting now" and "After the ayah that is recited". A test counts them and never touches the words of the Quran.
- **Large text and right to left.** The two steps of the controls share the room the pause leaves (`weight`), so their words wrap between words and never inside one; a jump row puts its place under its name from 1.3 times the text (`isLargeText`), so "Reciter" does not break; the values of a choice on the page of Options scroll sideways at twice the text and the chosen one is brought into view, and mirrored the gold line stands under the chosen name, not under the one at the same place from the left ([choice controls](choice_Controls.md)). Mirrored, the whole sheet turns round, the steps of the controls too, so `skip-back` and `skip-forward` (and their filled forms) are among the icons that turn round (`MIRRORED_ICONS` in `LucideIcon.kt`) and "Previous ayah" stands on the side where the reading begins.
- **The names for a screen reader and a test:** "Previous ayah" and "Next ayah" (the step buttons), "Pause" and "Play" (twice while the pinned line is up), "Back 10 ayat" and "Forward 5 ayat" (the skips), "Go to an ayah" (the seek bar), "Close the player" (the way down), "Back to the player" (the arrow of a page).
- **"All surahs"** is `NavigationRequest.AllSurahs`: when the list lies below in the back stack, what is above it is left, as if Back had been pressed to it (so a surah chosen there does not stack a second list and a stale reader); from a place with no list below it opens over it and Back returns there. The sheet closes behind it.
- **The room and the fade.** The face is one scroll; `scrollFade` (`core/design/layout/`) is a modifier for any scrolling column. The view tells the face where the ayah that is recited stands (its top, `onNow`), and the face keeps it in view only while the pinned line is up: a listener at the top is never moved.
- **The scroll** to the ayah that is recited is at once and never glided: the view fades over to the new ayah and a glide would move the old one while it goes. The face keeps its place while a page of a door is open (the scroll state is held by `PlayerSheet`). The fade is made inside `transitionSpec` (`using`, which takes the size glide away, is a member of that scope and cannot be used in a helper outside it), from a spec that is read before it, because `motionSpec()` is composable.
## Still open

Check long ayat, large type and the gesture on the phone. The word-by-word mark (A3) needs timing data.

## Where the parts live

Under `feature/player/sheet`, `PlayerSheet.kt` handles navigation, `face/` holds the head, controls and ayah view, and `pages/` holds Go to and Options. The pinned line, actions and time formatting serve both. In `core/audio/engine`, `RecordingClock` checks the active voice, surah and time bounds before a seek. The desktop decoder only reports a length when its VBR header has a frame count.
