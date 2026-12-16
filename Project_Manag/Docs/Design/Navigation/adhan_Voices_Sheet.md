# The adhan voices sheet

*Owner, 2026-11-02: "what i actually wanted is a preview, without selecting the voice directly ... on the main prayer page, you dont get an intuitive way of listening to the available voices ... hey you are missing those voices, do you want to download those ... then you should be able to listen to them, even with a player, see how long things are and then separately select what you want for which prayer, or one for all."* The agent weighed the options, chose and built; the owner accepted it on 2026-11-04 as fine for now, to be upgraded later.

## What was wrong

The old sound sheet was a list where every voice carried "Hear" and "Use X for Dhuhr": hearing and choosing were one press away from each other, for one prayer at a time. Nothing said how long a voice is, the only player was a line of text with Stop, a voice that was not on the phone was a row to find among the others, and the only way in was the sound line of one prayer. A reader who wanted to listen first had no place to do it.

## The versions drawn

| Version | What it is | Verdict |
| --- | --- | --- |
| A: a player in the row | The row of the voice that plays opens into a track under its name | The list jumps under the finger when a row opens and closes, and the one action (use it) moves with the row |
| B: a deep card at the head | The voice in hand stands on a deep card at the top of the sheet, the list under it | Right by the rule of the pages (the subject on its deep card), wrong in a sheet: it takes a third of the 640 dp and the list is left a window |
| **C: quiet rows, one player at the foot** | Rows that only play; the player of the voice in hand pinned under the list | Chosen: the rows keep their places, the action never leaves the screen, and it is the rule of the [welcome page](welcome_Page.md) (the one action of a page that can grow is pinned) |

## Listening and choosing

The general **Adhan voices** library opens from Prayer times, Call to prayer and the Sound tab. Keep it in the same sheet host as the prayer-specific picker so playback has one owner. A separate route with its own player would lose the listener’s place on every trip to the library. One view per prayer would duplicate the download and preview rules.

- **Default adhan** shows the name before a download. The [default and Fajr rules](../../Azan/Adhan/adhan_Playback.md#default-and-per-prayer-choices) apply across setup, the player and saved choices. Show the Fajr note before confirmation and beside the resulting assignment.
- **All** lists the recordings. Search by name, original title or prayer. Searching for “Fajr” or “Fajar” uses the Fajr filter’s order and note. A search still opens a preview with no prayer selected. **Fajr**, **On device** and **Saved** narrow the list. Saving with the heart changes no prayer. Keep the viewport, query and filter while viewing download details or choosing prayers.
- **Sound for a prayer** starts with Off and Quiet notice, then only recordings eligible for that prayer. A single option opens straight into its player. The list and the bulk confirmation share the same eligibility calculation. The bulk action stays below individual choices.
- **Full screen** opens [quiet listening](../../Azan/Adhan/listening_Player.md#quiet-listening) and keeps the recording in place. The waveform seeks in both preview sizes. Sound can open the same full player directly.
- **Use this voice** opens the same picker in the compact and full player. Opening from a prayer preselects it if eligible. Starting in the general library, including the Fajr filter, leaves new choices empty. Back keeps the preview and discards unconfirmed selections. Only confirmation applies new calls and can trigger a permission request. The group shortcut covers reviewed prayers and leaves optional Fajr separate. Existing assignments stay checked. When every supported prayer uses this voice, the player shows that status instead of opening an empty picker.

## Rules that came out of it

They are in the [design system](../../Architecture/design_System.md) under Pages and rows: a list of things to hear plays on a press and never chooses; the thing in hand has one player pinned at the foot; "all" means all it fits; several missing things are one question over the list.

## What to know when building

- **Lengths.** The catalogue carries `duration_ms` (the whole recording, measured on the held file and checked in the assets repo against its own evidence; the build fails on a mismatch). The reader hears a recording from its reviewed opening, so what the list and the track show is `duration - start`, rounded to the nearest second (`adhanClock`).
- **The player** (`AdhanPlayer`) gained `progress`, `pause`, `resume` and `seekTo` for previews; a call at its time cannot be paused. The Android service publishes progress separately from the library and checks more often during repeat. [Playback](../../Azan/Adhan/adhan_Playback.md).
- **Shared pieces** that moved into `core/design` so no feature imports another: `PlayRing`, `SeekBar` (the recitation's ayah slider is the same bar), `PickRow`, the `end` slot of `PackRow`, `pullRingEnd`.
- **Words for a screen reader.** A row says what a press does ("Play X", "Pause X", "Get X") and its line as its state; the ring in the player says the same, so a test taps the row with `#0` and the player with `#1`.
- **A hearing that failed** stays the player's last word on that voice, so its ring says "Try X again" (and the player "It could not play. Try again.") until the next try, also after the voice was fetched again. The sheet has no failure line of its own; the page of the call shows the reason of a call that failed, with Dismiss.
- **Large text** (from 1.3, `isLargeText`). With large text or a short window, pressing Play opens the full player directly. One scroll area keeps the title and controls reachable. The full-width action opens the prayer picker, where the confirmation button sits below the selection summary at large sizes.
- **The driver.** A sheet merges its content into one node, so `scroll:` swipes from the edge of the whole sheet, which is the player when it is there: use `swipein: <row> | up` to scroll the list. The grey row in a picture is the hover of the driver's pointer. [Look without a window](../../Setup/App_Skills/preview_Walkthroughs.md).
- **Where the code is.** Under `feature/prayer/call/voices/`, `VoiceLibrary.kt` owns the filtered list, `SoundSheets.kt` its state and layers, `VoicesSheet.kt` the choices, `VoicePlayerBar.kt` the compact controls, `player/` the full view and shared waveform, `ChoosePrayers.kt` the assignment step. Use the existing scene window, controls and theme tokens.
- **Walkthroughs.** The [preview flows](../../../../Code/Development/Preview/Flows/Adhan_Voices) cover search, saving, per-prayer choices, downloads and scheduled navigation. For direct-provider sample files prepare the local cache with `uv run Code/Development/Assets/Adhan/aladhan.py`. The [playback contract](../../Azan/Adhan/adhan_Playback.md) distinguishes silent previews from native evidence.
