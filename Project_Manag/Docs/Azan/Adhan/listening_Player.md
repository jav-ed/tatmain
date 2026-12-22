# Listening to a voice

[Adhan voices](../../Design/Navigation/adhan_Voices_Sheet.md) owns the selection and the preview. The compact and full-screen players share the same service, progress and seek control. Expanding, reading the list of phrases and returning to the library keep the recording in place. Closing the library stops the preview. A [scheduled call](adhan_Playback.md) has a read-only waveform. It never inherits a listener’s speed or repeat range.

## Quiet listening

**Adhan screen → Sound** offers a direct preview of the recording assigned to the prayer on screen, or the default voice when the prayer has no active recording. A missing file opens the download sheet first. **Adhan voices** opens the whole library. Both paths use the same preview session. Only **Use this voice** followed by confirmation changes a prayer.

The compact bar has a **Full screen** button. In full screen, the gold drop opens backgrounds, phrases and the heart. During uninterrupted playback the controls fade after 2.8 seconds. The first tap reveals them without seeking or pausing. Pausing, dragging, keyboard use and open panels keep controls visible. The system can extend the timeout.

### Scheduled calls and sound tests

[PlayerVisibility](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/prayer/adhan/player/controls/PlayerVisibility.kt) serves the library, calls and [sound checks](notifications_And_Alarms.md#test-prayer-notifications). A call begins with only the landscape, supported words and the small drop. Tap once to reveal the waveform and transparent **Stop and close** action. The drop exposes temporary meaning and motion controls. Stop remains available on the notification and through an accessibility action while the controls are hidden.

A natural finish releases the player and offers **Replay** or **Done**. Playback restarts from the reviewed opening only on request. The test replays its short sample. Neither path adds an alarm. The service records completion separately from Stop, loss of audio focus and playback failure. A new call supersedes any previous replay offer.

## One clock

On Android, `AdhanSession` publishes the playback position for calls and previews. Only previews accept seek, speed and repeat commands. The audio file and the timing export count from the original start. The user’s clock, seek bar, phrase list and loop all count from the reviewed opening. `ListeningTimeline` subtracts that opening once. Android adds it back when seeking. A repeat ends at the next phrase start. For the last phrase it ends at the earlier of the speech exclusion and the end of playback. The recording can continue beyond that exclusion, with no phrase selected. These are navigation boundaries. The source measures starts only. Seeking outside it clears repeat. Changing voices clears repeat and speed.

A recording without timings has ten-second steps and whole-recording repeat. With reviewed timings it has phrase steps, a list and phrase repeat. The [words](Words/linker_Words.md) are shared with the call. A word highlight colors existing Arabic and Latin spans without rebuilding either line. The meaning follows the reader’s existing preference.

## Waveform delivery

Keep the measured amplitudes with the recording catalogue under [Q7](../../Descr/Features/design_And_Quality.md). The eight waveforms together occupy 4,675 compressed bytes in the Android review APK (2026-12-17). They depend on the recording, its opening and its duration. A correction to a word start does not change the waveform. The same bars work offline for previews, calls and short tests, including recordings without approved timings.

A separate download would need its own version and offline state. Decoding the full recording on the phone would delay the first waveform and still need a cache. Revisit delivery if recordings become independently updatable or the catalogue grows substantially.

## Preparing the measurements

Run these from the app root. Both commands compare the generated resources with their sources. Use `--write` after reviewing a source change, then run the checks again.

- `uv run Code/Development/Assets/Adhan/waveforms.py` measures each recording from its reviewed opening. Prepare the AlAdhan cache with `uv run Code/Development/Assets/Adhan/aladhan.py` and use the audio held by Quran_Resources for the other recordings. Recheck when changing the catalogue, audio bytes, opening or duration. Only the amplitude measurements belong in the app.
- `uv run Code/Development/Assets/Adhan/listening_cues.py` checks the app’s Latin span lengths and public key against Quran_Resources. Add `--live` to compare the published index and every fingerprinted file with the selected local exports. Add `--apk PATH` to verify the packaged resources, including one matching waveform per voice, and see their compressed sizes. Use `--write` after a reviewed key or alignment change. A timing correction alone needs no app rebuild.

## Timing updates

On Android, **Downloads → Updates → Adhan word timings → Manage** shows the last check, release and voices on this phone. Timings follow installed audio. Get one or all separately without downloading any sound. Removing a recording removes the associated timings. A timing-only download has its own Remove action. A correction of times already on the phone is told in Downloads and Adhan voices until dismissed; times that arrive with a new voice are not. No notification permission is needed.

[AdhanTimingUpdates](../../../../shared/src/androidJvmMain/kotlin/com/example/quran/core/prayer/adhan/timing/AdhanTimingUpdates.kt) checks during app use when the last successful check is a day old. A new selection, a pending transfer or **Check for updates** can run sooner. Wi-Fi only applies to every request. The phone compares its own files against the common index. It sends no inventory.

The app pins the independent P-256 public key. [Brotli delivery](../../Setup/asset_Hosting.md#local-brotli-review) verifies the signed catalogue and both hashes of each compressed and decoded file. A private receipt records the highest accepted release and index digest together. Reject rollback, same-release changes, unknown voices, mismatched recording identities and invalid cue boundaries. The publisher increments the release and changes only the URLs of changed files. Local source filenames stay stable. See Quran_Resources, `Project_Manag/Docs/Setup/static_Hosting.md`.

The app publishes the selected set together after validation. If interrupted, the previous verified set remains available offline. An open player keeps its timeline. Reopen it to use new data. The APK contains the verification key and span lengths. The editor, full-screen listener and call all use the same local timing source. Without a verified word timeline the player can use approved phrase measurements. The call can also show the approved list without highlighting. A recording without the Fajr phrase never adds it to that list. Every build highlights the words (owner, 2026-12-22). The timing licence covers timing data alone. Approval of wording, audio and artwork is separate.

## Illustrated backgrounds

Open **Call to prayer** to prepare the [background catalogue](https://assets.tatmain.javedab.com/adhan/backgrounds/manifest.json). On first use, Tatmain selects **Al-Aqsa at sunset** with the animated Palestinian flag, matching Tatmain Web; a reader who chose a look before keeps it. Wi-Fi only applies. The scheduled screen reads local files only. **Plain sky** works without a connection.

**Background** is the same list as on Home, the paintings and the website's backgrounds together (owner, 2026-12-18; why one list: [the layers of the home](../../Design/Home/backdrop_Layers.md)). In **View all**, **Follow Home** links the picture and motion to Home. The same choice appears in the voice player’s gallery. Choose under **Adhan screen → Background** or from **Backgrounds** in the voice library player; the choice is the adhan's own and changes the look in all three places, and it leaves the recording, playback position, Home and prayer assignments alone. **Light** and **Motion** appear when the picture offers them; **Still** stops the landscape. On Android each available atmosphere effect has its own switch and they can run together. Under **Light → Follow the day**, prayer chips appear when local prayer times are available. Each previews the light at that prayer. **Display** groups call effects and the optional meaning when words are available. A preset or the "Animate landscape" switch saved before 2026-12-18 loads as the picture of that background, still where the switch was off (`AdhanLookStore`).

[The shared player](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/prayer/adhan/player) uses the Tatmain Web paintings. On Android the website's own scene shaders draw them on OpenGL ES, the phone's graphics interface, not in a browser; desktop and iOS keep native Compose light and the [flag](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/scene/web/flag/AqsaFlag.kt) drawn as canvas paths. Why and how: [web scenes](../../Investigation/Ui_Assets/Animation/Web_Scenes/linker_Web_Scenes.md). The scene moves only while the adhan plays and holds still when it is paused, unlike the website (owner, 2026-12-17). The shared motion clock holds a still frame for reduced motion. Using the phone's existing drawing and motion controls keeps playback independent of a browser, a second audio session and connectivity. A background not on the phone yet shows a small colour study of its sky; only the chosen one needs full-size images.

Every downloadable website background includes portrait and wide WebPs for offline rotation. The player decodes only the frame it needs. Each optional choice shows the total size before download. Use **Downloads → Backgrounds** to remove one. Removing a selected scene prevents automatic reinstallation. A fresh device with no network can play available audio over Plain sky.

[BackgroundCatalogue](../../../../shared/src/commonMain/kotlin/com/example/quran/core/scene/web/BackgroundCatalogue.kt) validates the HTTPS list, the two frame identities and the WebP dimensions. The shared installer checks sizes and SHA-256 before publication. [WebBackgrounds](../../../../shared/src/commonMain/kotlin/com/example/quran/core/scene/web/WebBackgrounds.kt) registers previously saved packs before restoring the queue and makes the first choice; [PlaceShelf](../../../../shared/src/commonMain/kotlin/com/example/quran/core/scene/web/PlaceShelf.kt) reads the frames for Home, the cards and the player. An updated list takes effect on the next launch so an active transfer keeps its identity. The three website posters are outside the download packs. Source art and publication belong to Quran_Resources, `Project_Manag/Docs/Internal/Categories/Adhan/backgrounds.md`.

Use [the background walkthrough](../../../../Code/Development/Preview/Flows/Adhan_Voices/backgrounds.txt) with the offscreen host. Check `uv run Code/Development/Assets/Adhan/backgrounds.py APK` against the completed APK. It rejects the former bundled illustration, the current list and any of its pictures, including renamed copies.

## Listening checks

[Quiet listening](../../../../Code/Development/Preview/Flows/Adhan_Voices/quiet.txt) advances the Compose clock through the fade, reveals controls and checks pause. [Offline listening](../../../../Code/Development/Preview/Flows/Adhan_Voices/offline_art.txt) uses an installed recording with no picture catalogue. [Sound preview](../../../../Code/Development/Preview/Flows/Adhan_Voices/sound_preview.txt) checks cancelling and completing a missing voice download.

[Immersive walkthrough](../../../../Code/Development/Preview/Flows/Adhan_Voices/immersive.txt) covers presets, Sound, a silent scheduled interruption and Stop. [Listening walkthrough](../../../../Code/Development/Preview/Flows/Adhan_Voices/listening.txt) checks pause, speed, repeat and changing voices with a fixed clock. [Fajr walkthrough](../../../../Code/Development/Preview/Flows/Adhan_Voices/fajr_timing.txt) checks both repetitions and the speech cutoff. It cannot prove media playback. On Android check that changing speed while paused stays silent, seeking reaches the selected phrase, repeat returns to its start, collapsing preserves progress and leaving the library releases the service. Permission and scheduled sound checks are separate.
