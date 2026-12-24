# Recitation

In Settings → Appearance → Widgets, open **Listen**. Halo is the default. Choose Madinah for a single prominent play button over the evening painting, or Folio for the bookmark and olive branch. Each placed copy keeps its own design, lettering and progress setting. All copies control the same recitation.

## Controls and position

- When nothing is loaded, Play goes on with the recitation where it stopped (feature A22), and without one it starts at the saved reading position, with the selected reciter. On first use it starts at the first ayah. A paused session resumes at its exact playback position. The widget keeps no separate listening history.
- Tap the body to open Tatmain. The buttons use the same commands as the app and headset. A second pause request cannot start playback.
- Square Halo shows the current ayah below the reciter. On shorter squares the position takes priority over the reciter name. Halo has previous and next controls when they fit. Wide Folio has them too. A short strip can omit them to keep a long reciter name readable. A whole recording without ayah timing has no ayah controls or progress ring.
- The ring and line indicate the current ayah within the surah. A wide Halo adds a mark per ayah up to 140 marks. The line is a position indicator. Tapping it opens the app.
- A square stop button cancels loading. A retryable failure offers retry. The adhan takes precedence over a request to start a recitation.
- On a wide Madinah card the play button stands in the lower corner, so it never covers the green dome (2026-12-22).
- Madinah uses the existing background download. The editor offers the download if it is missing. A voice without an installed photo uses the same mark as its reciter page.

## Where to change it

- Android’s `widget/player/` owns the current card, widget lifecycle, actions and tap targets. `widget/design/drawing/player/` draws the responsive faces, shared transport symbols and portraits. The editor and launcher use the same renderer. See [Building a widget](building_Widgets.md).
- `PlayerWidgetReceiver` registers the launcher entry. `WidgetPlayback` follows the existing controller and the adhan state while a copy is placed. For timed continuous audio it asks the controller to follow the current position even after the activity closes. Only changes to the card need a redraw.
- `PlaybackService` accepts explicit, immutable intents for its controls. Android 8 and later require a foreground start when the app is in the background. The service promotes the same notification that Media3 uses before waiting for playback preparation. See [Background and devices](../Descr/Features/Audio_Player/background_And_Devices.md).
- `RecitationSetup` shares download policy, metadata-derived packs and stream registration between Android’s application and the app screen. The streaming library can use a wholly installed queue while registration runs. A missing file still requires the registered source. The controller handles the recording boundaries and timing data.

## Checking it

Use `uv run Code/Development/Widgets/widget_pictures.py --part player` for the strip, square and wide faces. The board uses bundled artwork and sample metadata. Inspect an installed portrait and the full Madinah picture on a launcher.

On a silent Pixel emulator, install the debug APK, then place the widget with `uv run Code/Development/Device_Checks/Widgets/place_widget.py Player --serial emulator-5554`. For an offline check, install an existing local recording using `uv run Code/Development/Device_Checks/install_audio.py ar.husary-64kbps --surahs 1 --device emulator-5554`. Select the same reciter in Tatmain. Start from the first surah on a fresh device.

Run [Player controls](../../../Code/Development/Device_Checks/Widgets/player_controls.py) on the launcher with a single visible Halo strip. The script resolves each button by its accessible name and prints the app’s actual media session. Use `observe` for a read-only check.

```bash
uv run Code/Development/Device_Checks/Widgets/player_controls.py --device emulator-5554 play pause
uv run Code/Development/Device_Checks/Widgets/player_controls.py --device emulator-5554 play next previous pause
```

**Launcher details (2026-12-19).** On a Samsung five-column grid, four columns gave only 320 dp. Test that width in addition to the wider preview. Android can reuse the previous remote view hierarchy, so hide obsolete control slots explicitly on every redraw. Check playback before opening any activity after an update. Opening the app first can conceal a missing catalogue initialization.

**Interruption checks (2026-12-19).** After the cold playback check, open Tatmain once before starting an adhan preview from a test fixture. This creates the adhan notification channel. Calling the service directly before setup can make Android reject its foreground notification. Try the preview during playback and again while paused. Both copies should hide the controls during the adhan and return to the previous playback state afterwards.

For two copies, place `Player Player` together and give the second one a different design. Start from one and pause from the other. The single-widget script deliberately refuses ambiguous taps. On a disposable emulator, check that losing a Madinah frame removes the old controls on redraw and restoring it brings them back. When supplying artwork from the shell, ensure the app can still create sibling folders under `Pictures`.
