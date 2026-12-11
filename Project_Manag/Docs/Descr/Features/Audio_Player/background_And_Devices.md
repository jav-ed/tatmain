# Audio player: Background, gapless play and other devices

Listening with the screen off, without gaps, and on a car, speaker or watch. Part of [Audio player](linker_Audio_Player.md).

| ID | Feature | What it does | Needs | Level | From |
| --- | --- | --- | --- | --- | --- |
| A10 | Background playback | Keeps playing with the screen off, shows lock screen and notification controls, answers headset buttons, pauses for a call and resumes after. **Built on Android**, see Where it stands below. | platform media session | Core | Added |
| A12 | Gapless between ayat | No click or silence between two ayah files. **Built on Android**, see Where it stands below. | careful player setup | Core | Added |
| A15 | Car, Cast, AirPlay, watch | Playback controls on a car screen, a Cast or AirPlay speaker, or a watch. | platform integrations | Later | Added |

## Where it stands (2026-10-08)

| ID | State |
| --- | --- |
| A12 | Gapless on Android (ExoPlayer plays the list as one). The desktop tool decodes one file after the other and may click. The iOS engine is written and not built yet. |
| A10 | Done on Android (verified on the Pixel_8a emulator, 2026-10-08). A Media3 media session service holds the player, so a recitation goes on with the screen off and after the app is swiped away from the recent apps. The notification shade shows the media card (surah and ayah, reciter, previous, play or pause, next, a seek bar), the lock screen and the headset buttons answer, and tapping the card opens the app on the surah being recited. The close button in the player bar stops it and removes the card. Not yet checked: a phone call and other apps taking the sound, on a real phone. iOS waits in [Deferred](../../../../Live_Working/open_Issues.md). |
