# Adhan voices and playback

## Default and per-prayer choices

**Owner decision, 2026-12-15.** Prayer setup and Call to prayer share one **Default adhan** choice. Ahmad al-Nafees starts selected for Dhuhr, Asr, Maghrib and Isha. Changing the default affects future choices only. It never requests permission, downloads audio or turns a prayer on. The first switch for a regular prayer uses the selected recording if installed. Otherwise the picker offers Get, other recordings and Quiet notice before enabling the call. A saved voice or quiet notice survives switching a prayer off and back on. Schema 3 stores the default and remembers disabled quiet notices. Older settings keep their assignments.

The first Fajr switch opens the sound choices directly. Malmö is the dedicated Fajr recording. Ahmad’s standard recording is a separate, explicit Fajr option labelled “Standard adhan · No extra Fajr phrase”. The four-prayer shortcut leaves Fajr unchanged. Keep reviewed content in `AdhanVoice.supports` and use `canChooseFor` for the picker, saved assignments and playback. The exception belongs to that recording, independently of the default.

## Scope and sources

Use the reviewed [voice sources](adhan_Voices.md). Four original audio files and two video extracts come from Commons. Three recordings come directly from AlAdhan. Malmö is the dedicated Fajr recording. The other eight cover the four regular prayers. See [retired recordings](adhan_Voices.md#retired-recordings) for upgrade behaviour.

Audio stays optional and outside the package. Use the shared download queue with each provider’s delivery and verification rules. Caddy remains the selected replaceable HTTP front end of the asset service. Rights/author information lives in credits and documentation; ordinary sound choices focus on listening, availability and selection.

Each prayer remembers its own Off / quiet notice / explicit voice choice. A preview needs the verified installed recording, can be stopped, and never turns a prayer on. Removal protects voices still selected or playing. Missing/corrupt selected bytes block audio with a clear explanation; no substitute voice, streamed download or quiet-success fallback. Changes retain the existing notice choices through an explicit versioned migration.

## Listening and active calls

[The voice library](../../Design/Navigation/adhan_Voices_Sheet.md) has two entry points. Opening it for a prayer scopes the list and any bulk download to that prayer. Opening it to listen leaves the choice of prayers empty. The heart only saves a favourite. The player shares the existing verified file and download controls.

Tatmain observes the scheduled prayer while its main activity is resumed. Loading and playback share a single destination. Only the alarm receiver marks a call for automatic presentation. Previews, tests, replays and preparation cannot wake the display. See [the lock screen and playback notification](notifications_And_Alarms.md#lock-screen-player).

Both hosts use the same scheduled player. The scene, phrase highlighting and optional meaning follow the choices on the Adhan screen. Controls start hidden. Tap the picture to show or hide them. The down arrow on the temporary player leaves the audio playing. The small square beside the waveform ends playback and closes the player. It keeps the accessible label “Stop and close”. The private activity reads only installed artwork and local timings without opening the download centre, changing the queue or requesting a transfer.

The screen shows only approved phrases in public builds. Without approved text it shows the recording name. Display offers the meaning switch when the preview has imported words. Draft text and draft timings remain available for owner review in debug tools. Use `adhancall: ID | PRAYER` for silent navigation and `adhanplay: ID` for listening previews in the offscreen driver.

## Platform behavior

Android uses a separate media-playback foreground service started by an explicit preview or an exact alarm the reader requested. It validates installed bytes away from the main thread, requests transient audio focus, pauses competing recitation through normal focus handling, and keeps a visible Stop action. It does not restart interrupted audio or play a missed call late. A preview uses media volume; scheduled calls offer alarm/media volume explicitly. A preview can be paused, resumed and moved along (`AdhanPlayer.pause`, `resume`, `seekTo`, with its position as a flow of its own, counted from the reviewed opening and published four times a second by the service); a call at its time is never paused and has only Stop. Permission, missing-file, audio-focus and player errors must be visible and descriptive. A preview needs no notices from the phone: a press on a voice plays at once, because it is a press on the open screen with its own player (pause, a track to move along, close to stop), and Android asks no notice permission to run a foreground service (its notice then shows in the Task Manager only; official Android docs, checked 2026-11-02). A call at prayer time does need them: it sounds while the phone is in a pocket or on a table, so the service refuses to start it without the app's notices and its Adhan playback notices, because Stop must stay reachable from the lock screen. The sound sheet and the switch of the call page ask for the notices when a call is chosen or switched on (`PrayerSoundSheet`, `CallScreen`); until the phone allows them the call is held back and the page says so.

**Headphone buttons (2026-12-19).** While an adhan sounds, the headphone and earbud buttons are its own, so a press never wakes a paused recitation, which would take the sound and end the adhan. A call at prayer time stops on a press, like its Stop, and the presses of the next second are swallowed too, so the second half of a double press does not start the recitation. A preview pauses and resumes on a press, like its own button. Next, previous and the rest are swallowed. The adhan has a media session of its own for this (`AdhanButtons`), and the recitation's session hands every press to it while an adhan sounds, because Android leaves alarm sound out when it picks the session for a press. A press can still reach another app whose music played last; that app may take the sound and end the adhan, as any app could. Checked on the phone with presses sent through the system's media button route; real headphones in hand and a phone call are still the owner's check. How to check it: [Headphone buttons](../../Setup/App_Skills/Device_Checks/headset_Buttons.md).

Official Android [foreground-start exemptions](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start), checked 2026-10-26, include a requested exact alarm. Boot only rearms future alarms; it never starts playback. Native delivery, Doze, focus, phone calls, volume and reboot still need device proof. iOS scheduling/playback waits for the existing Mac/platform work and is not represented as working by the desktop tool.

## Code ownership

Before: `core/prayer/call/` has settings, pure plans and scheduler contracts; `feature/prayer/call/` has the notice screen; Android `call/` has alarms, notice delivery and restart storage.

After, with existing owners retained:

```text
core/prayer/adhan/           # voice metadata, catalogue, preview contract and verified availability
core/prayer/call/            # versioned per-prayer sound choices and scheduled voice identities
feature/prayer/call/voices/  # existing-style voice choices, preview/download controls
androidApp/.../adhan/        # foreground playback, notification, focus and platform preview adapter
Quran_Resources, Code/Adhan/     # reviewed selection, fetch and catalogue generation
```

Shared transfer/state components remain in `core/download`; publication belongs to Quran_Resources (`Code/Publication/`). Tests mirror their owners. No new player library or broad file move is needed. Keep files under 300 code lines and new signatures at most 15 parameters.

## Proof still owed

The headless player is deliberately silent: it proves shared callbacks, state, installation and requested schedule metadata, not a decoder, Android alarm, sound, Doze, focus, wake lifetime, process death or reboot. The [phone check](../../../Live_Working/Owner_Checks/on_The_Phone.md) owns those steps. The app rechecks disk availability after a native playback failure, including deletion outside the download manager. Corruption found by `readVerified` invalidates the shared receipt and never reaches the decoder.

One earlier normal-motion recovery capture left the Dhuhr switch row undrawn despite correct saved/scheduled state and non-clipped semantics; the reduced-motion recovery rendered it. Retained artifact. Do not call native rendering accepted from that capture or change the established design speculatively. Check the row after download/sheet dismissal with normal animation on a phone.

The [owner's ear](../../../Live_Working/Owner_Checks/to_Hear.md) still needs to approve the four earlier audio originals' public-release quality. The accepted Malmö source supplies Fajr; further famous voices need their own reviewed originals. iOS scheduling/audio needs its Mac/platform work. The app files on g12 ([`Quran_Resources`](../../Setup/internal_Repo_Paths.md): `Project_Manag/Docs/Setup/preview_Hosting.md`) are public since 2026-12-18; a general public download release and long-term backup/retention policy remain separate. The build's default loopback origin is for local development, not a service reachable from a phone; build with `--origin https://tatmain.javedab.com` for hardware download checks. Caddy remains replaceable. No public source-code upload was made.
