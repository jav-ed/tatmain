# Libraries for home screen widgets

*Asked by the owner on 2026-12-19: which libraries exist to build home screen widgets, starting with the prayer times. Searched with `gh` (keywords, topics `appwidget`, `glance`, `android-widget`, `homescreen-widget`, `widgetkit`, `home-widget`), Google's Maven and Maven Central the same day.*

## The answer in short

A widget is drawn by the launcher (Android) or by the system (iOS), never by our Compose code, so the question is which library writes those native widgets for us.

- **Android has one mature library: Jetpack Glance** (Google). Everything else is the plain system API (RemoteViews) or a layer on top of Glance.
- **iOS has only Apple's WidgetKit**, written in SwiftUI inside a widget extension. No library replaces it; the cross-platform ones generate or feed it.
- **Two young Kotlin Multiplatform libraries** sit on top of both: WARP writes the widget once in Kotlin, WidgetBridge only hands the data from the shared code to the two native widgets.
- The prayer times themselves come from our own `core/prayer`, whichever library draws them.

## The libraries

| Library | Platforms | Licence | State (2026-12-19) | What it does |
| --- | --- | --- | --- | --- |
| [Jetpack Glance](https://developer.android.com/develop/ui/compose/glance) (`androidx.glance:glance-appwidget`) | Android | Apache-2.0 | 1.2.0 stable, 1.3.0-alpha02; Google | Widgets written in a Compose-like style, turned into RemoteViews; sizes, dark mode and Material You colours handled |
| RemoteViews and `AppWidgetProvider` | Android | the system | part of Android | The plain way: XML layouts filled from code. No library, all by hand |
| [Glance Experimental Tools](https://github.com/google/glance-experimental-tools) | Android | Apache-2.0 | archived (last push 2025-03) | A host to preview widgets inside an app, a configuration screen, testing helpers; parts moved into Glance itself |
| [WARP](https://github.com/DevAtrii/Warp) (`io.github.devatrii:warp-widget`) | Android, iOS | MIT | 0.1.8 (2026-08-10), alpha, one maintainer, 40 stars | One widget in Kotlin turned into a JSON tree: Glance draws it on Android, a Swift package draws it in a WidgetKit extension on iOS. Its own example extension is 8.5 MB on iOS |
| [WidgetBridge](https://github.com/vaazh-studios/widgetbridge) (`com.vocabloot:widgetbridge`) | Android, iOS | Apache-2.0 | 0.3.0 (2026-09-13), 10 stars | No drawing: the app writes a typed payload and pictures atomically, a Glance widget or a small Swift package reads them. Says why: an iOS widget extension cannot link the Kotlin framework (memory ceiling, App Store rules) |
| [WidgetKit](https://developer.apple.com/documentation/widgetkit) | iOS | Apple | part of iOS | Timelines with one entry per moment, a countdown the system draws itself (`Text(date, style: .timer)`), App Groups to share data with the app |

**Witnesses from other frameworks:** Flutter's [home_widget](https://github.com/ABausG/home_widget) (989 stars) and [react-native-android-widget](https://github.com/sAleksovski/react-native-android-widget) (899 stars, MIT) show that even cross-platform frameworks end in native widget code per platform. home_widget passes data and the widget stays native; the React Native one draws Android widgets from JavaScript.

## What it means for us

| Option | For | Against |
| --- | --- | --- |
| **Glance on Android, WidgetKit later on iOS** | The official, maintained path; Compose-like code; the numbers below | One more library; Glance has its own small set of elements, so our Compose screens are not reused |
| RemoteViews by hand | No library, full control | Much more code per size; the XML way the app left behind |
| WARP for both | One widget code for both systems | Alpha with one maintainer; its iOS side still needs a Swift extension, which our Linux iOS build cannot make yet (xtool's open issues with app extensions) |
| WidgetBridge beside Glance | A tested way to hand data to an iOS extension later | Not needed while Android is the only target; our widget can read the app's settings directly |

**Measured on 2026-12-19:** Glance 1.2.0 (with the WorkManager it brings) adds **143 KB** to the shrunk `releaseCheck` APK, 9.32 to 9.46 MB (+1.5%): 77 KB of code and 62 KB of Glance's own layouts. Minimum Android 7 matches ours.

## Open-source apps read

| App | Licence | What it shows |
| --- | --- | --- |
| [Namaz Vakti](https://github.com/metinkale38/prayer-times-android) (266 stars) | Apache-2.0 | Eight prayer widgets in plain RemoteViews (small, long, clock, progress, Ramadan, a silencer): the hand-made way in practice |

## Chosen

Glance on Android, WidgetKit later on iOS. The prayer times widget was built that way on 2026-12-19: [the prayer times widget](../../../Widgets/prayer_Widget.md) answers the questions this page left open (the fonts, a countdown that ticks by itself), what every widget shares is in [Building a widget](../../../Widgets/building_Widgets.md), and the widgets still to build are in [Widgets: open tasks](../../../Widgets/open_Tasks.md).
