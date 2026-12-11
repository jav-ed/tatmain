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

## Chosen: C, and choosing as a step of its own

- **The list is for hearing.** A row is the name, how long the voice is and how big, and at its end the quiet ring ([reciters pages](reciters_Page.md)) of a voice that is on the phone or the word **Get** of one that is not. A press on a row plays it, a second press pauses it, one voice plays at a time, and closing the sheet stops it. **Hearing never changes a prayer, needs no notices and is not filtered by prayer**: the reader may hear any voice, and the player says what it is for.
- **The question of what is missing.** Two or more voices not on the phone are one line over the list, "5 voices are not on this phone" with "Get all" and what they come to, which opens the ask every list of downloads uses (count, size, where from, terms; "Get 5" or "Not now"). One missing voice is its own row with Get. A voice on its way says where it stands in its row, in the words of the downloads. When a voice the reader got has arrived, the sheet of its download offers **Hear it** above Done (2026-12-02): it closes that sheet and gives the list back with the voice in hand and playing, so the player under it offers its prayers. A call that sounds at its time is not interrupted; the voice is then only put in hand.
- **The player** is pinned under the list for the voice in hand: its name, what it is for ("For Dhuhr, Asr, Maghrib and Isha", and ", not Fajr" where the prayer in front of the reader is not one of them), the ring, a track with the time and the length, and the one action: **Use for Maghrib** (a prayer in front and the voice fits it), **Use for…** (otherwise), or "In use for Maghrib", with **Other prayers**. The track can be touched or dragged; a touch before the voice plays starts it.
- **The second step** (a panel of the same sheet, back arrow at its head): the voice's name over "Use it for which prayers?", square marks (a choice among many), the row "All 4 prayers it fits", each prayer with **"Now: ..."** (what it has now, so nothing is replaced unseen) and the foot of the pickers (what is chosen, what it replaces, **Use**). A prayer that already has the voice says so and stays. **"All" means all the prayers the voice is reviewed for**: no recording is reviewed for all five, and Malmö is for Fajr only, so "one for all" is never a voice on a prayer it was not reviewed for (checked again in the code, a hard error).
- **With a prayer in front of the reader** (the door under the next prayer, and the sound line of a prayer on the call page) the label "Sound for Maghrib" and its two answers that need no voice, **Off** and **Quiet notice**, come first as choice rows; a voice in use says "In use for Maghrib" in its row. A call chosen there while the phone shows no notices asks for them in the phone's own question, as the switch of the call page does.
- **The ways in.** The door under the next prayer (the title "Sound for Maghrib", the word **Hear and choose** where nothing is chosen and **Change** where something is, at the end of the state line so the title keeps its own line), and the row **Adhan voices** ("2 of 7 on this phone") under the call to prayer, on the prayer times page and on the call page. One name for the sheet and the rows that open it.

## Rules that came out of it

They are in the [design system](../../Architecture/design_System.md) under Pages and rows: a list of things to hear plays on a press and never chooses; the thing in hand has one player pinned at the foot; "all" means all it fits; several missing things are one question over the list.

## What to know when building

- **Lengths.** The catalogue carries `duration_ms` (the whole recording, measured on the held file and checked in the assets repo against its own evidence; the build fails on a mismatch). The reader hears a recording from its reviewed opening, so what the list and the track show is `duration - start`, rounded to the nearest second (`adhanClock`).
- **The player** (`AdhanPlayer`) gained `progress`, `pause`, `resume` and `seekTo` for previews; a call at its time cannot be paused. The Android service counts the position four times a second into its own flow so a moving bar redraws only itself. [Playback](../../Azan/Adhan/adhan_Playback.md).
- **Shared pieces** that moved into `core/design` so no feature imports another: `PlayRing`, `SeekBar` (the recitation's ayah slider is the same bar), `PickRow`, the `end` slot of `PackRow`, `pullRingEnd`.
- **Words for a screen reader.** A row says what a press does ("Play X", "Pause X", "Get X") and its line as its state; the ring in the player says the same, so a test taps the row with `#0` and the player with `#1`.
- **A hearing that failed** stays the player's last word on that voice, so its ring says "Try X again" (and the player "It could not play. Try again.") until the next try, also after the voice was fetched again. The sheet has no failure line of its own; the page of the call shows the reason of a call that failed, with Dismiss.
- **Large text** (from 1.3, `isLargeText`). Words that stood beside an action give it the line under them: the action of the player has the whole width with "Other prayers" under it, the question over the list has "Get all" under it, and the door has its word under the state. The list above the player is then two or three rows tall and scrolls; the sheet keeps its height.
- **The driver.** A sheet merges its content into one node, so `scroll:` swipes from the edge of the whole sheet, which is the player when it is there: use `swipein: <row> | up` to scroll the list. The grey row in a picture is the hover of the driver's pointer. [Look without a window](../../../../.agents/skills/app-skills/Operations/look_Without_A_Window.md).
- **Where the code is.** `feature/prayer/call/voices/`: `VoicesSheet.kt` (the sheet), `VoiceRows.kt`, `PlayerBar.kt`, `MissingVoices.kt`, `ChoosePrayers.kt`, `VoiceChoices.kt` (what choosing means, apart from any screen), `CallStatusLine.kt`, `SoundSheets.kt` (the holder, one for both pages); `call/AdhanVoicesRow.kt`. `VoiceChoicesTest` holds the choosing rules; the walkthroughs are `Adhan_Voices/*.txt` and `Prayer_Page/door_*.txt` in the app-skills `Code/Preview/Flows/`.

## Still open

The real phone with a walk through the sheet (sound goes to the phone's output, a call at prayer time is not yet heard on it; the owner's check is in the phone checks). Settled for now: an adhan at prayer time does not play where notices are off (Stop must stay reachable from the lock screen), and the door on a Friday still says Dhuhr.
