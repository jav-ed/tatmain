# Open features: Functional platform work

Behavior that is still missing on a platform, and one noticed piece of upkeep. Part of [Platform and verification](linker_Platform_And_Quality.md).

| ID | Unfinished part | State and dependency |
| --- | --- | --- |
| A7 | Desktop and iOS native streaming/cache adapters. | Android is implemented and checked with actual provider transport, offline cache reuse and corruption rejection. Other platforms retain local playback; their streaming adapters are unwritten, and iOS requires a Mac. [Implementation and evidence](../../../../Decisions/recitation_Streaming.md). |
| Home H6 / H8 | Mirrored slide order, restoring the open overview after rotation and suitable wide-window behavior. | Open. Saved home choices and the feature menu are built. Preserve system gesture edges and the non-gesture routes. [Home plan](../../../../Design/Home/linker_Home.md). |
| N9, A8, A10, P9, P10, Z12/Z13, C9 | iOS deep links, bounded playback/repetition, background media/lock-screen controls, image sharing, backup file picker, prayer/calendar notices and adhan playback. | Waits for a Mac with Xcode. Some adapters remain unwritten; the existing code cannot be treated as compiled or device-proven. [Deferred iOS work](../../../../../Live_Working/open_Issues.md#deferred). |
| Q12 | Repair the prayer-accuracy harness's source set when it is needed again. | Deferred maintenance. `Code/Development/Prayer_Check` takes all of `core/prayer` as one source folder and therefore pulls in calendar and resources it cannot compile (it has not compiled since `PrayerMonth` and `PrayerSchedule` came in with imports of `core/calendar`, checked 2026-10-21). Repair it with a list of the files it really needs, only when the check is needed again. |
| Home H9 | The layered home backdrop is built (eight pictures, four lights, seven movements, finished looks). What is owed: the frame times of the moving pictures on the owner's phone (Q13), and the look of it all on the phone. | Needs the phone. [Backdrop layers](../../../../Design/Home/backdrop_Layers.md) holds the blocks. |
| Sheets and screen readers | A sheet does not hide the screen behind it from a screen reader (noticed by the design session, 2026-12-03). | Open. |
| Shared sheets | Keep scrolling full-height sheet content below Android's status bar. | Native Android 14 observation, 2026-10-26, reproduced on API 24 on 2026-10-27: the expanded adhan sheet scrolls text behind status icons. Preserve the current design and fix the shared inset/viewport boundary in a focused change. |

The confusing `FlowTest.onAllNodesWithText` helper name was a noticed maintenance item, not a requested feature; address only alongside relevant test work. Large parameter lists have their rule since 2026-10-21 (at most 15 parameters, one object per role; `long_params.py` lists what is over it), see the [file tree plan](../../../../../Live_Working/file_Tree_Plan.md).
