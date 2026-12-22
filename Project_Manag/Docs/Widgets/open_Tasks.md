# Open widget tasks

See [Building a widget](building_Widgets.md) for the gallery, launcher and preview workflow.

## Android

- Check the packaged picker previews on a pre-Android 15 launcher. Compare light, large-text and 12-hour faces with the on-device board on a launcher already configured for them.
- Verify the launcher redraw after real clock, time-zone and exact alarm permission changes. Midnight and prayer times are covered by the [Battery saver check](building_Widgets.md#how-a-widget-is-drawn-again) on an emulator; confirm them once on the Samsung.
- Review Recitation on a second physical launcher. Check that the controls remain easy to reach at compact widths.
- Verify the [live countdown](live_Countdown.md) on the Samsung lock screen and check the final minute and expiry after idle. Compare the status chip on another supported Android phone.

## Later

- **iOS with WidgetKit.** The state is already shared; the extension needs the data handed over (App Groups, see WidgetBridge in [Libraries for widgets](../Investigation/Libraries/Widgets/linker_Widget_Libraries.md)) and our Linux iOS build must learn to make an app extension.
- Keep [Ayah of the day](ayah_Of_The_Day.md) on hold while the owner considers it.
- [A dua of ours](dua_Of_Ours.md) needs checked entries in the [short dua register](../Dua/Short_Duas/register.md) and a decision about when each one appears.
