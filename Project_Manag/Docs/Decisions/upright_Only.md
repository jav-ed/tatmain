# Upright on phones

**Owner decision, 2026-12-24: on a phone the app stays upright.** Turning the phone does not turn the app. We do not design, build or test a sideways layout for phones.

## Reason and tradeoff

Every screen would need a second layout: the Home with its sky and date, the calendar, the reader, the sheets and the player bar. On its side a phone leaves about 390 dp of height, and several of them were already too tight there. That work goes into the upright screens instead.

What a reader gives up: Arabic and translation side by side on a phone held sideways. That view needs 600 dp of width ([layouts](../Descr/Features/Reading_Views/layouts.md)). A phone shows them one above the other.

## Tablets and unfolded phones

- From Android 16 on, the system [ignores the lock](https://developer.android.com/about/versions/16/behavior-changes-16) on screens from 600 dp, because we target a recent Android. The app turns there and has to stay usable. Older Android tablets keep it upright.
- The iPad keeps all four directions.
- The rules for wide windows (`isWideScreen()`) therefore stay.

## Where it is set

- **Android:** `android:screenOrientation="portrait"` on `MainActivity` and `AdhanLockActivity` in the [manifest](../../../androidApp/src/main/AndroidManifest.xml). A new screen with its own activity needs it too. Not on `LauncherEntry`: it is see-through, and Android 8 stops an app that locks such a screen.
- **iPhone:** `UISupportedInterfaceOrientations` in [Info.plist](../../../iosApp/iosApp/Info.plist).

## Options dropped

- **Turning everywhere:** the second layout for every screen, for a view few readers use.
- **Turning only the reader:** the player bar, the sheets and the way back Home would still meet the sideways window.
