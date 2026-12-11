# Back to the playing ayah (2026-10-30)

*The owner said the player gives a lot already and one thing is missing: an easy way to go back to the ayah that plays now. They left the answer to the agent. This page keeps what was found, the options weighed and what was built. The feature is A20 in the [audio player catalogue](../Descr/Features/Audio_Player/linker_Audio_Player.md).*

## What was found

Looked at in pictures on 2026-10-30 (375 x 812 dp, Al-Baqara, the silent player with every file):

- **The reader follows the recitation by itself** (`ReaderScreen`, A2): the ayah that plays is marked and the list moves to it when it changes and is not fully in view, never while a finger is on the list. That is all there is.
- **A reader who scrolls on, or back, has no way to return.** The bar at the bottom still says "Al-Baqara · ayah 34", the list shows ayah 43 or 51, and the only way to the playing ayah is to scroll there by hand (or wait for the next ayah to pull the list back, which can take half a minute for a long ayah and never happens while the player is paused).
- **From another surah in the reader** the banner says which surah is recited and offers to recite this one instead; it has no way to go to the one that plays.
- **From another screen** (home, prayer times, settings) the bar opens the full player, which has no row that leads to the reader at the playing ayah.

## Options weighed

| Part | Option | Verdict |
| --- | --- | --- |
| In the reader, list scrolled away | A. A chip that appears only while the playing ayah is out of view, on the edge it lies beyond (top when it is above, bottom when it is below), with an arrow and "Back to ayah 34"; a tap travels there | **Chosen.** It is where the eye is, it says which way the ayah lies, and it is gone when not needed. |
| | B. A button always in the top bar | The top bar has four things already, and a button that is mostly dead is noise. Dropped. |
| | C. Stop following when a finger moves the list, and show the chip to resume | Changes A2 (the list would no longer come back by itself), and the owner did not ask for it. Left as it is: the list still follows on the next ayah. |
| In the reader, another surah than the one that plays | D. A second action in the banner: "Go to ayah 34" | **Chosen.** The banner is where this case already shows. |
| From any screen | E. The full player has "Show in the reader" (with "Ayah 34" under it) at the top of its page "Go to" | **Chosen.** Two taps from anywhere, and the sheet is where the player's other jumps are. Since 2026-11-02 it is a deep card, the one deep thing of the page, with the list of all surahs joined under it ([the player sheet](../Design/Navigation/player_Sheet.md)). |
| | F. A tap on the bar goes to the reader | The tap opens the full player today and the bar is calm; two meanings under one tap would be a surprise. Dropped. |

**Direction, a mix:** A, D and E. All three end in the reader at the playing ayah. A moves the list that is on screen; D and E ask the back stack for the reader at that ayah (`NavigationRequest.ReaderAtAyah`), which replaces a reader on top and otherwise opens one over the screen the reader was on, so Back goes back to where the reader was.

## What was built

- **The chip** (`feature/reader/aids/BackToPlaying.kt`, wired in `ReaderScreen`): a pill with an arrow and "Back to ayah 34" (with the surah's name when the list holds several surahs). It stands at the top of the text when the playing ayah is above the screen and at the bottom when it is below, and is there only while no part of that ayah is on screen (`LazyListState.sideOf`; "fully in view", the test of the follow, would keep it up for an ayah taller than the screen). It also shows while the recitation is paused. A tap travels to the ayah the way the follow does (`travelToTop`, slow and eased, at once with reduced motion). It waits while the bar of a chosen ayah or run is up, which take the bottom of the reader. No shadow, as nothing in the app has one: a surface and a hairline of the divider colour, like the player bar.
- **The card in the full player:** "Show in the reader" with "Al-Baqara · ayah 34" under it, an arrow in a gold circle, as the deep card at the top of the page "Go to". A recitation that cannot say which ayah it is at gives the name of its surah and opens the surah from its first ayah. The sheet closes behind the choice and asks the back stack (`NavigationRequest.ReaderAtAyah`, handled in `AppScreens`).
- **The banner of another surah** now has two actions on one row, "Recite Al-Kahf instead" (as before, but no longer the whole card) and "Go to ayah 34" at the end (`ReaderAudio.onShowHeld`, which replaces the reader on top with the one at the playing ayah). The whole card is no longer one button.
- **Words:** "Back to ayah 34", "Show in the reader", "Go to ayah 34", one verb for one thing: back where it plays.
- **Tests:** `AudioFlowTest.aReaderWhoMovedOnByHandHasAWayBackToTheAyahThatPlays`, `PlayerSheetFlowTest.theSheetShowsThePlayingAyahInTheReaderFromAnotherScreen` and `theBannerOfAnotherSurahLeadsToTheOneThatPlays`.

## Found on the way and not changed

- The tests of `PlayerSheetFlowTest` that scrolled the sheet with `performScrollTo` never ended (seen 2026-10-30). The cause is not this feature: that call loops on a name that starts in the margin of the page, and the tests now scroll the page by its own action; the explanation and the helper are on the [testing page](../Setup/testing.md).
- Where this working tree held another session's half-written files, a build broke for some minutes (`ownOrigin` in `core/download/access`); see [desktop setup](../Setup/desktop_Setup.md).
