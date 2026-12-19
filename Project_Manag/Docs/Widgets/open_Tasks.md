# Open widget tasks

See [Building a widget](building_Widgets.md) for the gallery, launcher and preview workflow.

## Android

- Check generated previews in the Android 15+ system picker and supply previews on older versions.
- Check tomorrow, long place names and RTL. Check two placed copies side by side on a launcher. Review the board’s 12-hour, large text and light variants on a physical launcher.
- Verify clock and zone changes and the date crossing midnight on device.
- Resolve a possible negative countdown while Android delays the next prayer redraw without exact alarms.
- Check concurrent adhan playback, range and juz boundaries, loss of a background download and two recitation widgets with different designs.

## Later

- **iOS with WidgetKit.** The state is already shared; the extension needs the data handed over (App Groups, see WidgetBridge in [Libraries for widgets](../Investigation/Libraries/Widgets/linker_Widget_Libraries.md)) and our Linux iOS build must learn to make an app extension.
- **Ayah of the day** and **a dua of ours** wait for the owner's decisions: [Ayah of the day](ayah_Of_The_Day.md), [A dua of ours](dua_Of_Ours.md).
- **A live countdown** to the next prayer in the status bar and the Now Bar (Android 16 Live Updates).
