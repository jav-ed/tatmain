# Audio player: The player bar, speed and sleep timer

The bar under every screen, how fast a recitation plays and when it stops by itself. Part of [Audio player](linker_Audio_Player.md).

| ID | Feature | What it does | Needs | Level | From |
| --- | --- | --- | --- | --- | --- |
| A1 | Player | The player bar opens the reader from Home and controls from the reader. A swipe up anywhere on the bar opens the player menu. | audio files | Core | Owner |
| A22 | The recitation waits for you | After the app was closed or updated, the bar comes back with the recitation where it stopped, paused. Play goes on from that ayah. **Built 2026-12-24**, see Why it waits like this below. | none | Next | Owner |
| A9 | Speed | 0.75x to 1.5x with the pitch preserved. **Built 2026-10-09**, see Where it stands below. | platform audio | Next | Added |
| A11 | Sleep timer | Stop after N minutes or at the end of the surah, with a gentle fade. **Built 2026-10-09**, see Where it stands below. | none | Next | Added |

## Where it stands (2026-10-08)

| ID | State |
| --- | --- |
| A1 | A player bar under every screen and a listen button in the reader. **Built 2026-12-11:** the bar is one rounded piece that floats above the page: the reciter's mark in a circle, the surah's name in the serif, the ayah of how many with the reciter's name, and one round play or pause button inside a gold ring that is how far through the surah (or the page or the juz) the ayah is. On the home it is glass over the picture and stays there while a view is slid in, so nothing behind it moves; Android below 12 gets a stronger tint in place of the blur ([how it floats](../../../Design/Home/backdrop_Layers.md)). Not yet tried on a phone: what the blur costs and the older Android. Previous, next and close are in the full player (the step buttons and "Stop and close the player"); only a playback problem keeps a close button on the bar. Tap its words or portrait on Home to open the reader at the playing place. Tap in the reader for controls, Go to and Options. Swipe up anywhere on the bar for the menu. **Built 2026-10-09:** a seek bar over the ayat in the sheet (tap or drag, goes to the ayah when the finger lets go, a screen reader can set it; **since 2026-11-06** a finger on it brings a card with the ayah in large figures and a ruler of the surah, and going up steers finer, one ayah for 14 dp at the top, with a light tick for each ayah, see [the ayah scrubber](../../../Design/Navigation/ayah_Scrubber.md)). Checked on the Pixel_8a emulator on 2026-10-08 and 2026-10-09 (a drag from ayah 4 to ayah 160 of Al-Baqara moved the recitation there). **The sheet is one face with two doors since 2026-12-11** ([the player sheet](../../../Design/Navigation/player_Sheet.md); `PlayerSheet`, `PlayerFace`, `PlayerHead`, `Transport`, `Doors`, `PinnedLine`, `SubPage`, `AyahView`, `GoToPage`, `OptionsPage` in `feature/player/sheet/`, the ayah view `PlayerAyahLens` in `entries/player/`): the hour's band with the name of the surah, where the recitation is and the way down ("Close the player", Back and the pull close it too); the reciter's face on the band's rule beside the name; the seek bar (a gold notch keeps the place of what plays while a finger holds another ayah) and the bare transport (previous ayah, pause, next ayah); the doors "Go to" (the reader at the ayah that plays, the skips by five and ten, the other surahs) and "Options" (the reciter, the speed, repeating each ayah, repeating a range, a page or a juz, what happens when the surah ends, the sleep timer and "Stop and close the player"), each opening a page with the way back; and, outside the reader, the ayah that is recited, whole, with its translations and the one after it, in the script and the translations the reader chose. Once the controls scroll away one line stays at the foot with the surah, the ayah, how far through it is and the pause, also under the pages of the doors. A recording played whole says "Whole surah", says why the ayat cannot be followed and offers pause. When the engine reports a duration, a time bar and steps of ten seconds let the listener move through the recording. Before 2026-12-11 the sheet had three tabs ("Current ayah", "Go to", "Options") over a foot of the seek bar and a round button. Not yet seen on a phone. |
| A9 | **Built 2026-10-09:** 0.75x, normal, 1.25x and 1.5x in the player sheet, saved. ExoPlayer changes the speed and keeps the pitch (the media session showed 1.25 and 0.75 on the emulator). The desktop tool ignores it, the iOS engine sets the rate and is unbuilt. |
| A11 | **Built 2026-10-09:** pause after 10, 20, 30 or 60 minutes with a fade over the last ten seconds, or stop at the end of the surah (which also beats go on and play again), cancel at any time. The countdown showed 9:57 and then 9:50 on the emulator, the pause and fade are tested in virtual time (`SleepTimerTest`). |

## Why it waits like this (A22, 2026-12-24)

Android ends an app that is only paused in the background, and an update does it too. The place in the recitation was then gone, while the place in the text was kept. The options:

- **The same bar, asleep (chosen).** The bar shows the surah, the ayah and the reciter as it did when it was paused. Nothing is loaded or fetched before Play, so the app starts as fast as before and needs no internet.
- Loading the recitation again at the start: ready at once, but it asks the internet at every start, also when nobody wants to listen, and shows an error without a connection.
- A line "Continue listening" in the overview: calm, but away from where the listener looks for the player.

What follows from it:

- Kept are the ayah and the run it belongs to (some ayat, a page, a juz). The reciter, the translation read aloud and the speed are the listener's settings already. The rounds of a repeated run begin anew.
- The place is forgotten when the recitation ends or the listener closes the player. A short hearing of a voice does not touch it, and neither does a start that fails without internet.
- A recording without ayah times has no place inside it: it starts at its beginning.
- The bar looks and answers exactly as it does for a paused recitation. Opening the player menu loads the recitation and leaves it paused; it is closed there, as always. An X in the bar was tried and dropped: it broke the reciter's name onto a second line, and the bar jumped at Play.
- A notice on Home (a new version, the question for feedback) comes also while a recitation waits. Otherwise a listener of every day would never see one.

Code: `core/audio/resting/` (the place, its store, what is kept and forgotten) and `PlayerState.Resting`. It belongs to the process and not to a screen, because a recitation is also paused from the lock screen.
