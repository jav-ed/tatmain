# Home swipes

## The rule

A completed swipe takes the reader to the destination in one gesture. Back, the page’s own Back button or the menu’s Home button returns to the landscape. A child page such as a reader, a settings page or a dua topic returns to the destination that opened it. An open search or sheet handles Back before its parent.

| Direction by default | Destination | What the first swipe gives the reader |
| --- | --- | --- |
| Up | Prayer times | The full daily schedule, place and sound controls |
| Right | All surahs | Continue reading when a place is saved, search, browsing and Recent when earlier places exist |
| Left | Calendar | A selectable month and the details of the selected day |
| Down | Overview | The same menu as the drop, including Home and Settings |

The directions are physical even in a mirrored layout. The [Home settings](home_Settings_Page.md) assign destinations. Swapping directions moves the whole behavior. Nothing disables a direction. Yours has no separate page, so it remains a compact group of links. Duas opens its full categories page when available.

**Why this changed, 2026-12-15.** A mandatory overview added a second gesture, hid controls and made Home return to a smaller menu. In the calendar it also lost the day that had been tapped. Giving each direction a different expansion rule would make a custom arrangement hard to learn. When prayer times have a direction, tapping the pill opens a glance from that side. Expanding replaces the glance in place. With no direction assigned, the pill opens the full page directly.

A stationary hold opens the [background controls](background_Upgrades.md#where-a-gesture-goes), with a full-screen viewer for landscapes and a direct route to the picker otherwise. The hold observes touches after the controls have handled them. A swipe, a second finger, a system edge or an open overview rules it out. Free panning begins with a fresh drag inside the viewer. Reduced motion keeps the shortcut and skips the ring, the reveal and camera movement.

## Where a gesture goes

- A direction locks on the first drag past touch slop, away from system edges. The page follows the finger. `SlideDecision` owns the distance and speed thresholds. A quick flick opens at once (owner, 2026-12-21): the speed counts the touch-down and the lift too, since a flick has only a few moves after the slop, and the page glides on at the finger's speed (`fingerGlide`) instead of starting again from rest. The arrows and screen-reader actions open the same destination.
- A reverse swipe can take an open page Home. A swipe that moves the list stays with the list, even if it reaches the end. For example, in Overview, scroll to the bottom, then swipe up again to go Home. A swipe over the fixed header can return directly. Back always gives a direct way out of the page.
- A full page uses the actual screen dimensions. Only compact views use the smaller panel or sheet measurements, grip, scrim and outside tap. When a full page settles, the landscape leaves composition. It returns as the page is dismissed.

## Owners in the code

- `feature/home/HomeControl.kt` remembers the slide independently of setting changes. `core/design/components/overview/OverviewSlides.kt` stores its direction, destination and presentation. A partial drag is transient.
- `HomeScreen` uses `SwipePages` for full destinations and `OverviewHost` for compact views. `OverviewFinger` handles unconsumed drags and `OverviewPull` receives movement from scrolling content. Motion follows the shared reduced-motion setting.
- [PreparedPages](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/components/overview/PreparedPages.kt) prepares only assigned Calendar and All surahs pages after Home settles. Composition is spread over frames. Each page is measured at the current viewport size and stays unplaced with its semantics cleared until selected. A gesture that arrives early can still open the page directly. Closing releases the visited slot so the next visit starts fresh.
- Preparation runs composition effects and uses memory. Keep the candidate list small. Avoid preparing pages that would start a network request, take focus, prompt for a permission or activate a sensor. Compare first use, repeated visits and the idle period after closing with [the device checks](../../Investigation/Performance/how_To_Measure.md#the-phone).
- `entries/home/HomeEntry.kt` uses the same content functions as the standalone navigation entries. Keep changes there and in the destination screens. A second calendar, menu or list implementation would drift.
- The Home entry holds the swipe while child routes use the app back stack. `ScreenWiring.showAllSurahs` returns to an existing list before adding a new one. `App.kt` accounts for the open page when placing the player, download and feedback controls.

## Checks

Use [the Home flows](../../../../Code/Development/Preview/Flows/Home_Slides) for direct pages, calendar selection, the prayer pill, a held background and reverse swipes. `HomeFlowTest` and `HomeSecondSlideFlowTest` exercise touch, system Back, page controls and custom assignments. `OverviewSlidesFullPageTest` checks gesture distances and restored state.
