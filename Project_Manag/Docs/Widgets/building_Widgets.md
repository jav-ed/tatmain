# Building a widget

The Android gallery, editor and launcher share one renderer. See [Prayer times](prayer_Widget.md), [Recitation](player_Widget.md), [Continue reading](reading_Widget.md) and [The date](date_Widget.md) for what each one shows.

## Where the code lives

- `shared/.../feature/<topic>/widget/` supplies words, values and the next change from the same sources as the app.
- In `androidApp/.../widget/`, `WidgetKind.kt` joins each provider, receiver and widget class. Register its receiver in the manifest and dimensions in `res/xml/<name>_widget_info.xml`.
- `studio/` owns Settings → Appearance → Widgets. Gallery groups designs by purpose, Collections compares backgrounds and My widgets edits a placed copy. Search belongs to Tatmain. The launcher controls its own picker.
- `appearance/` stores the design in Glance preferences per widget ID. The system supplies the new ID only after pinning succeeds. Cancelling leaves existing copies untouched. Saving checks the provider against the ID.
- `design/WidgetData.kt` takes one snapshot for the gallery. `DrawnWidget` loads a snapshot for the launcher, `design/drawing/` fits each design to its bounds and `WidgetViews` adds the tap, spoken description and live clock.
- `redraw/` owns alarms, receiver registration and the stamp that asks active Glance sessions to reload.

## How a widget is drawn again

- **Its own next moment.** Each drawing hands `WidgetRedraw.scheduleNext` the moment its picture stops being true (the next prayer, midnight); one `AlarmManager` alarm per kind (RTC, never wakes the phone), exact when the app may set exact alarms, else within about ten minutes. It also comes in Battery saver, see below. A widget without such a moment (Continue reading) sets none.
- **When the reader leaves the app** (`MainActivity.onStop` calls `WidgetRedraw.request`), so a new place, reading position, calendar choice or theme shows at once.
- **After a restart, an app update, a clock change or a time zone change**, through `WidgetRedrawReceiver`, which draws every kind again.

The [recitation widget](player_Widget.md) also follows the player when it changes. It has no scheduled alarm.

**Battery saver (2026-12-22).** Android holds plain `setExact` and `setWindow` alarms of an app that is not in use until Battery saver ends or the app is opened. The home screen then keeps yesterday's date and a prayer that has passed. `CallAlarms.scheduleRedraw`, shared with the [prayer times notification](prayer_Notification.md), therefore sets alarms that are allowed while idle:

- **With Alarms & reminders:** one exact alarm. Android 12 and later allow 72 of these an hour, so a redraw cannot delay a call. Android 11 and older allow about one in nine minutes: within ten minutes of a call or reminder the call keeps the slot, and `CallReceiver` redraws when it comes.
- **Without it:** two alarms for the same moment. The window alarm comes within about ten minutes but is held in Battery saver. The one allowed while idle comes there too, up to an hour late, because Android delivers it at the end of its leeway. The first to come draws and replaces both.

In `dumpsys alarm`, `battery_saver=+364d` marks a held alarm. To check a change, place the widgets on a rooted emulator (a `google_apis` image, `adb root`) and run [Battery saver redraw](../../../Code/Development/Device_Checks/Widgets/saver_redraw.py) over midnight and over a prayer time, with and without `--inexact`. It moves the clock, so it refuses phones. It waits until Android no longer counts the app as active, about ten seconds after the last drawing: before that no alarm is held, and a faulty build passes.

```bash
uv run Code/Development/Device_Checks/Widgets/saver_redraw.py --serial emulator-5554 --at "2026-12-24 00:00"
```

**Nothing runs while no widget is placed.** The redraw receiver is disabled in the manifest. A widget's first drawing switches it on; when the last widget of a kind is removed its alarm is cancelled, and when no widget of any kind is left the receiver is switched off. Glance runs on WorkManager, so WorkManager no longer starts with the app: its start-up initializer is removed in the manifest and `QuranApplication` hands it its configuration when Glance first asks.

## The theme and the type

Under Layout → Paper, Olive uses a botanical engraving, Bookplate has a gilded frame and Meridian uses a graduated dial. Each follows the app’s light or dark appearance on redraw. Plain uses the reader’s own theme colours. The style is saved with each widget. Version 1 preferences for Paper open as Plain. Version 2 remembers the Paper choice even while a different design is active. New Paper designs start with Olive.

The editor swatches and launcher share the drawing code in `design/drawing/paper/`. Stock holds the palettes and a repeating grain tile. Engravings draws the ornament within the space reserved by the face. Prayer reuses the timetable and countdown. Personal draws Continue reading and Date. The clock stays inside the column reserved for it, including on a split Meridian card.

Arch draws its own border and ornament. Landscape can follow Home or use a separate scene. The editor uses Home’s background picker and downloads. Gallery thumbnails can illustrate an uninstalled picture. A placed widget uses installed artwork and asks for a missing download explicitly. `WidgetPaintings` reuses Home’s painting code to make a still at redraw time. No shader runs continuously on the launcher.

The renderer draws Newsreader or Figtree on a canvas and caps pixels per host size. Both fonts are variable, and a canvas draws them in their first cut unless told otherwise, which for Figtree is Light. `Lettering.cut` sets the weight and, for Newsreader, the optical size (2026-12-22). Words that stand in one row are levelled by the same letter (`like`), otherwise “Fajr” sits higher than “Asr”. With exact alarms enabled, the launcher runs the [countdown](prayer_Widget.md) over the image. Preview sizes in `WidgetSize.kt` show proportions. Android chooses the cells when adding or resizing and `SizeMode.Exact` follows the bounds it supplies.

On Android 15 and later, `PickerPreviews` supplies missing launcher previews at app launch using samples without personal place or reading history. The five providers also supply packaged `previewImage` resources for launchers without generated previews. Neither picker image includes a frozen countdown. The gallery labels example prayer times when no place is set. The launcher widget itself always uses the reader’s settings.

## Seeing the faces

Run [Widget pictures](../../../Code/Development/Widgets/widget_pictures.py) and open `Scratch/Screenshots/Widget/Board/index.html`. The debug board uses Robolectric and the widget renderer. It covers prayer times, large layouts, setup and unavailable times, reading positions and both calendar orders.

```bash
uv run Code/Development/Widgets/widget_pictures.py
uv run Code/Development/Widgets/widget_pictures.py --theme Ink InkNight --scale 1 2
```

Use `--write-picker` to regenerate the five WebP resources in `androidApp/src/main/res/drawable-xhdpi` from the same renderer. The fixed sample day keeps these images independent of personal data. Build the APK again after generating the resources.

Use `--part bounds` for compact faces, Fajr tomorrow, a long place, a right-to-left place and a 12-hour clock without exact alarms. The device board (2026-12-19) captures each example with its own view configuration. It leaves the phone’s settings and logs intact. Use `build_and_run.py --no-launch` from the app-skills device tools for phone updates.

For one Paper style, use `--part olive`, `--part bookplate`, `--part meridian` or `--part plain`. Each includes a 12-hour clock, a compact Next prayer, reading and calendar faces. On an unlocked phone, open the editor’s Layout tab and run [Paper choices](../../../Code/Development/Device_Checks/Widgets/paper_choices.py) with `uv run Code/Development/Device_Checks/Widgets/paper_choices.py --device SERIAL prayer`. It captures the four designs without tapping Add or Save. Back discards the preview. The selected Paper tab can be visible without being clickable (2026-12-19), so check for the swatches before tapping it.

For one picture add `--theme Ink --scale 1 --part date` to the first command. For device rendering use [Widget board on a device](../../../Code/Development/Device_Checks/Widgets/widget_board.py). On a launcher, check pinning, resize, editing one copy, the live countdown, taps and refresh after leaving the app.

## Gotchas of Glance and of the board (verified 2026-12-19)

Use `--part day` for the prayer times from morning to night, `--part designs` for Arch and the choices in Details, `--part landscape` for the painted places and `--part next` for Next prayer in every design.

- **The same grid count can give different bounds.** A Samsung 4×2 gave about 360×183 dp and a Pixel 8a gave 368×223 dp in portrait. Keep the timetable inside its measured inset. Preserve the aspect ratio in the pin dialog with `fitCenter`.
- **The shell cannot change the emulator's time zone** (`cmd time_zone_detector` lacks a permission), so the time zone redraw is only checked by reading the receiver in the manifest.
- **Robolectric draws rounded corners only through the hardware renderer** (`robolectric.pixelCopyRenderMode=hardware`, the picture copied from the window with `PixelCopy`); drawing the view on a plain canvas leaves them square. The window is set tall (`h2400dp`) so the longest board fits without scrolling.
- **Robolectric downloads Android itself** (`android-all-instrumented`, 220 MB) from inside the test unless told otherwise. Gradle fetches it as a dependency instead (`robolectric-android-all` in `libs.versions.toml`) and the test runs with `robolectric.offline`; that version must change together with Robolectric's.
