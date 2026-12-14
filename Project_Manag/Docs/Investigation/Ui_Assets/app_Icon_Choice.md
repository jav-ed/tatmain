# App icon choice

[Water drop](../../Brand/app_Name.md#the-icon) stays the default. Classic changes the phone’s launcher icon for this installation. The app keeps its name, its Home button and its reading settings.

## Settings

One [Settings row](../../Design/Navigation/settings_Pages.md#finding-a-setting) shows the current mark. In the sheet, selecting an icon previews it. **Use Classic** or **Use Water drop** requests the change. Dismissal leaves the phone alone. Unsupported platforms omit the row. The [platform contract](../../../../shared/src/commonMain/kotlin/com/example/quran/core/settings/AppIcons.kt) reads back the result. There is no preference to sync or restore on another phone.

## Android

[LauncherEntry](../../../../androidApp/src/main/kotlin/com/example/quran/launcher/LauncherEntry.kt) is a short-lived target for two [launcher aliases](https://developer.android.com/guide/topics/manifest/activity-alias-element). Its empty task affinity keeps the main task independent. Keep both alias names stable across updates. A shortcut to a second entry would look like another installation.

[AndroidAppIcons](../../../../androidApp/src/main/kotlin/com/example/quran/launcher/AndroidAppIcons.kt) uses the [atomic update](https://developer.android.com/reference/android/content/pm/PackageManager#setComponentEnabledSettings(java.util.List)) from Android 13. Older versions enable the destination before disabling the source. If interrupted, the explicit drop state distinguishes a return to the default from a switch to Classic. The manifest defaults are the settled Water drop state.

**What mattered on a Pixel launcher running Android 14 (2026-12-14).** An isolated app used Tatmain’s two designs and the same single-task activity pattern. These observations apply to that prototype.

| Choice | Observed behavior |
| --- | --- |
| Alias targeting the main activity | Disabling the alias returned the reader to the phone’s Home screen even though the process stayed alive. |
| Forwarding activity in the same task | The screen still closed on a switch. |
| Short-lived entry with empty task affinity, no history and no Recents entry | Starting the stable main activity in its own task kept the screen open in both directions. The pinned position survived, Classic stayed selected after an upgrade, and the launcher reported one enabled entry. |

[PlaybackService](../../../../androidApp/src/main/kotlin/com/example/quran/audio/PlaybackService.kt) uses the stable main activity. In the prototype, a pending intent held by a session for the previous launcher alias raised `CanceledException` after switching. The explicit destination remained valid. Links, prayer reminders and calendar notices also have stable destinations.

Use adaptive vectors on Android. A flat image acquired a white surround on the Pixel launcher.

## iOS

The Xcode catalog declares Classic as an alternate. [IosAppIcons](../../../../shared/src/iosMain/kotlin/com/example/quran/IosAppIcons.kt) checks support, reads [alternateIconName](https://developer.apple.com/documentation/uikit/uiapplication/alternateiconname) and passes `nil` for the default. [UIKit announces the change](https://developer.apple.com/documentation/xcode/configuring-your-app-to-use-alternate-app-icons). Avoid a second confirmation.

## Verification

The [device check](../../Setup/App_Skills/Device_Checks/linker_Device_Checks.md) distinguishes a launcher test from starting a specific screen. Check an existing pinned entry across upgrades, both directions, canceled choices, cold and warm starts, an active player session and returning from a link. Verify the app returns to the original icon after a test on a reader’s phone.
