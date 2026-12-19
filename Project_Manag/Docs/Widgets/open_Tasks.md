# Open widget tasks

See [Building a widget](building_Widgets.md) for the gallery, launcher and preview workflow.

## Android

- Check the packaged picker previews on a pre-Android 15 launcher. Compare light, large-text and 12-hour faces with the on-device board on a launcher already configured for them.
- Verify the launcher redraw at midnight and after real clock, time-zone and exact alarm permission changes. The timing tests cover the calculations and timer visibility.
- Review Recitation on a second physical launcher. Check that the controls remain easy to reach at compact widths.

## Later

- **iOS with WidgetKit.** The state is already shared; the extension needs the data handed over (App Groups, see WidgetBridge in [Libraries for widgets](../Investigation/Libraries/Widgets/linker_Widget_Libraries.md)) and our Linux iOS build must learn to make an app extension.
- Keep [Ayah of the day](ayah_Of_The_Day.md) on hold while the owner considers it.
- [A dua of ours](dua_Of_Ours.md) needs checked entries in the [short dua register](../Dua/Short_Duas/register.md) and a decision about when each one appears.
- **Live prayer countdown.** Compare Timer, Prayer time and Progress before implementation. The proposed default is an optional 15-minute window with a way to unpin it. Verify [Android Live Update eligibility](https://developer.android.com/develop/ui/views/notifications/live-update) and [Samsung Now Bar visibility](https://www.samsung.com/us/support/answer/ANS10002524/) on supported devices. The system controls placement and appearance.
