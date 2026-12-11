# Duas redesign: listening to a dua

*On 2026-11-06 the owner saw that the page of a dua has no way to hear only the dua. Readers usually read or listen to their recitation first and only then maybe listen to a dua, so hearing it may need a second player that leaves the recitation as it was. The owner asked for every option to be weighed and one direction to be chosen. This page is that decision, and what was built from it. The block is Z-D12 in [blocks and decisions](blocks_And_Decisions.md): the second player, its coordinator and the Listen of the page are built (2026-11-07), and so is the Share beside it (the reader's own sheets, see [the pages](pages.md#one-dua)).*

## What a good answer does

A dua is a list of passages (89 of 101 have several, the median has 4, a place is 1 to 18 ayat, see [facts and ratings](ratings.md#the-facts-that-decide)). The reader meets it after a recitation, not instead of one. So the answer must keep three promises:

- **The recitation is not lost.** The surah that plays, its place, its repeat and speed, its sleep timer, the reader that follows it and the lock screen are as they were when the dua is heard, and the recitation takes up again where it left off.
- **One tap on a passage plays that passage,** with the voice the reader chose, and the card says what plays and lets the reader pause or stop it where the tap was. Never two voices at once.
- **It is something the app can prove.** The Android and the iOS engines differ, and iOS cannot be built on this machine.

## What the app has (read in the code on 2026-11-06)

- **One player per process.** `PlaybackController` sits over one `AudioEngine` (ExoPlayer on Android, AVQueuePlayer on iOS, a JLayer decoder in the desktop tool, a silent fake in the tests). Its comment says one controller must exist per engine, so a second player is a second controller over a second engine.
- **The screens read one `PlayerState`.** The reader follows its ayah and offers to change surah when another surah plays, and the player bar and the sheet show it. A dua played on this player would change that state for everything.
- **Android:** the ExoPlayer is made once in `QuranApplication` and stands behind `PlaybackService`, a media session service that gives the notification, the lock screen, the headset buttons and the foreground life that lets a recitation outlive the app. Audio focus is handled by the player (media usage, speech content).
- **A second sound already has a home of its own:** the call to prayer plays on `AndroidAdhanPlayer` with its own service and a short focus request, and never touches the recitation player.
- **A sample** (hearing a reciter) plays on the one player and closes after it: it replaces what played and does not give it back.
- **A `PlaySpan` cannot hold a dua.** Its parts must follow each other from one surah into the next, while the passages of a dua are far apart. The controller has `playRange` for one run of one surah.
- **Where a recording has no ayah times** (one file per surah) it cannot start at an ayah. The reader already says "This recording cannot start at an ayah" there, and a card says the same.

## The criteria

Fit and data are replaced here by what this question is about. The total is Recitation kept × 2 + Easy for the dua × 2 + Robust + Cost, out of 30, and the scores are the agent's judgment for the owner to overturn.

- **Recitation kept** (twice): what the reader was hearing or reading is never lost or changed.
- **Easy for the dua** (twice): one tap, the reader's own voice, a play and a stop on the card, a whole dua as well as one passage.
- **Robust:** Android focus, background and a call, iOS, and tests that run here.
- **Cost:** 5 is cheap and safe, 1 is large or risky.

## The options

| Option | Kept | Easy | Robust | Cost | Total | Verdict |
| --- | --- | --- | --- | --- | --- | --- |
| A. One player, the dua replaces what plays (as a sample does) | 1 | 4 | 4 | 5 | 19 | the smallest change, and the thing the owner fears: the recitation is gone and the reader is told another surah plays |
| B. One player, an interlude: keep the place, play the dua, give the place back | 3 | 4 | 2 | 2 | 18 | keeps the sound but not the state: the reader, the bar and the lock screen show the dua for a while, and the return must be exact for every shape of recitation (a run, a page, a repeated ayah) |
| C1. A second player with its own service, notification and media session (as the call to prayer has) | 5 | 5 | 2 | 1 | 23 | the dua could outlive the page, but two notifications, two lock-screen entries and two sessions that want the headset button are a high price for a sound of a minute or two |
| **C2. A second player that lives with the page, no service; the recitation is paused and taken up again** | 5 | 4 | 4 | 3 | **25** | the recitation player is never touched except for a pause and a resume; the dua has its own small state |
| D. Play the dua after the recitation (a queue) | 5 | 1 | 3 | 3 | 18 | a surah can last an hour: the dua the reader asked to hear now would wait |
| E. Nothing in the app, only "Open in the reader" (today) | 2 | 1 | 5 | 5 | 16 | the reader's own Listen replaces the recitation too, and the dua page cannot play |

The difference between C2 and C1 is two points, which is taste and not proof. C2 is chosen because a dua is short and is read on its page, and because C2 is the first half of C1: the second controller, the second engine and the coordinator are the same, and a service is the only thing C1 adds. If the owner wants a dua that goes on with the screen off, it is added to C2 without undoing anything.

## The direction: C2

- **A second `PlaybackController` over a second engine.** Android: a second ExoPlayer without the media session service. iOS: a second AVQueuePlayer that leaves the Now Playing entry to the first. The desktop tool and the tests: another decoder or another fake. The recitation controller keeps its engine, its state and its screens exactly as they are.
- **A small coordinator in common code** (`core/audio`, tested with two fakes). When a dua starts and the recitation is playing, it pauses the recitation and remembers that it played. When the dua stops, for any reason (it ended, the reader stopped it, the page was left, the app went to the background), it resumes the recitation if and only if it was playing before. A recitation that was already paused stays paused.
- **The page owns the dua's sound.** It is heard while the page is open. A card shows Listen and, while its passage plays, Pause; leaving the page or sending the app to the background stops it. The first tap on a passage plays that passage; a button on the hero plays the whole dua passage after passage (the coordinator sequences them, since a span cannot).
- **The voice is the reader's own reciter.** A passage that the recording cannot start at (`Reciter.startsAtAyah`) has no Listen, and its card says so in the reader's sentence.
- **What stays out:** a lock-screen entry, a notification and a media session for the dua, and a queue that mixes duas with the recitation. A recording of a dua of the Sunnah (feature D7 of [the feature table](../../Descr/Features/duas.md), licensed audio, later) would play on this same second player.

## What is built, and the choices inside it

- **`SecondPlayer`** (`core/audio/`): the coordinator, with the state `SecondState` (silent, preparing, hearing a passage at an ayah or paused, a problem with its reason). It plays on a controller of its own and touches the recitation's controller only by one pause and one resume. Two fake engines prove it (`SecondPlayerTest`): the recitation waits and comes back, a pause of the reader's own stays, a second tap keeps the first answer, a whole run goes passage after passage, the reader pressing play wins, a missing recording shows its reason and gives the recitation back at once, and a voice that cannot start the surah is refused with the reason.
- **The engines.** Android: a second ExoPlayer made by the same `createExoPlayer` over the same files and cache, and an `ExoPlayerAudioEngine` with no service (`serviceIntent = null`), so the notification, the lock screen and the headset buttons stay with the recitation. Desktop: a second decoder. iOS: a second queue player, written from the first one's pattern and not built.
- **Speed and repeat are the reader's own.** The second player takes the mode of the recitation when a passage starts (speed, repeat of each ayah, repeat of a range), so one set of choices rules both, as one set rules what the cards show.
- **When the sound ends.** When the passage has ended; when the foot changes the dua; when the page of a dua is no longer the page on top of the back stack (the reader, the topic, any other feature: `SecondPlayerStaysOnTheDuaPage` watches the top and not the page leaving the composition, because a turn of the phone also takes the page out of the composition and must not end the sound); and on Android when the app leaves the screen, unless the activity is only being made again for a turn of the phone. Every end gives the recitation back when it was playing before.
- **Listen is not offered where the voice cannot start the surah** (a recording in one file whose times are missing): the card says so in the reader's sentence and offers "Choose another reciter". The whole dua is offered only when the voice can start every passage, because a button for a dua must not play half of it.
- **Where it does not reach.** A recitation that is still being got ready when a passage starts is not paused (nothing plays yet): if it starts after, the second player stops, because the reader's hand on the recitation wins.

## Proof

Done with fakes: the coordinator with two fakes, the states of the card, and the flows through the app (a passage heard and paused and the recitation back, the whole dua passage after passage, leaving the page, the foot). Done on an Android 14 emulator (silent, 2026-11-08, with `audio_focus.py`, the walk and the readings are in [a dua beside the recitation](../../Setup/App_Skills/Device_Checks/dua_Beside_Recitation.md)): the recitation pauses when a passage starts, the passage player takes focus and the recitation player gives it up, and when the passage ends the recitation starts again by itself, with never two of our players sounding together; an incoming call puts both to sleep (the telecom service holds focus on top, the recitation does not slip in) and the passage goes on by itself when the call ends; a turn of the phone and back leaves the passage sounding; Home ends the passage and the recitation goes on; a recitation the reader paused by hand stays paused when the passage ends; Play on the bar while a passage sounds stops the passage and plays the recitation. On the owner's phone (2026-11-09, without sound): both ways of sharing open the system share sheet and the image asks for the look first; with the phone's reciter (one file per surah) the cards give the designed refusal and no Listen. Still owed on a phone: the real sound and the tick with a reciter that starts at an ayah, the video of another app, and a passage whose surah is not on the phone. Gap: the iOS engine cannot be built on this machine, so the second AVQueuePlayer is written from the first one's pattern, and stopping it when the app goes to the background is not written yet; both wait for a Mac ([open issues](../../../Live_Working/open_Issues.md)).

## Decision for the owner

This direction was chosen by the agent on 2026-11-06 after the owner asked for it to be weighed ("you decide" and "just keep going" are the owner's words of the same day). One choice inside it is the owner's to overturn: the recitation takes itself up again after the dua. The alternative is to leave it paused and show the player bar's play button; the agent chose the first because a person who paused nothing expects the recitation back, as a navigation voice gives it back.
