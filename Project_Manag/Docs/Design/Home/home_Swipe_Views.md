# Swipe views: one finger, one kind of view, one way to the full page

*Owner, 2026-11-01: "if you now swipe to the left, and then back to the right, you would expect to come back home, but this is not what's happening", and "if you swipe to the left, up, down and co we are expecting to see a swipe view... we need consistency", with an easy way to a full screen as a reusable component, and then "swiping two times in one direction should give you also the fullscreen". Owner, 2026-11-02: "if you swipe upwards, at the top there is a small holder. if you hold it and then swipe upwards, it should follow the fullscreen", the same in all four directions, and again reusable. The four slides of the home bring a view each ([Home](linker_Home.md)); this page holds the rule that takes a view back, the rule that every direction is such a view, the full-screen button, the second slide that opens the page and the view that follows the finger to it, the swipe view as a component any screen can use, why they are built the way they are, and what was dropped.*

## The rule

A stationary hold opens the [background controls](background_Upgrades.md#where-a-gesture-goes), with a full-screen viewer for landscapes and a direct route to the picker otherwise. The hold observes touches after the controls have handled them. A swipe, a second finger, a system edge or an open overview rules it out. Free panning begins with a fresh drag inside the viewer. Reduced motion keeps the shortcut and skips the ring, the reveal and camera movement.

- **A finger that comes down on the bare home brings what the reader chose for its direction.** The first movement decides the direction and keeps it until the finger is lifted.
- **A finger that comes down while a view is open, or still gliding, takes that view back.** The way back is the opposite of the way in, in all four directions. It works anywhere: on the view, on its grip, on the dim area around it. A movement across the way moves nothing, and a finger that goes on the way the view came in leaves it open. A tap on the dim area and Back close it as before.
- **An open view never starts a new slide of the home under it.** A swipe over an open sheet takes the sheet back and opens nothing else.
- **A quick finger decides by its direction, a slow one by the position.** Faster than 1,200 px/s (`SlideDecision`, one number for the page sheets and the swipe views) opens or closes at once. Slower: a third of the way opens a view, and a third of the way back closes it, so an open view resists a little before it goes.
- **A new touch stops a glide where it is.** The finger goes on from there, so a flick in and an immediate flick back never fight the animation.

## What it is built from

- `OverviewSlides` (`core/design/components/overview`) is the one state. When a finger comes down it is either *bringing* (no view open) or *closing* (a view open or gliding), decided once and kept until the finger is lifted. In closing mode a movement is `-alongOf(direction, dx, dy)` of the view that is open, so back is the same number as forward with the other sign (`FingerDirection.along`, which serves positions and speeds alike).
- The one finger of a screen (`overviewFinger`, a modifier for the box that fills it) feeds it the finger and its speed (`VelocityTracker`), over the bare screen and over everything on it, so the dim area needs nothing of its own.
- **A scrolling child takes the whole touch.** A sheet's content is a vertical scroll, so the one finger never sees a drag that starts on it. `OverviewPull` is the sheet's share: the content scrolls first, what it cannot use closes the sheet, and a finger that goes on lets a half-closed sheet out again before the content moves. Panels scroll vertically only, so a horizontal drag on them reaches the one finger.
- **The frame has no gesture of its own.** The grip of a sheet is a picture of the way out and of the way on (hold it and pull, and the view follows the finger to the full screen, see below), and the panels have the same bar on their inner edge so both are seen on all four.
- **The sides are physical.** A finger has no start and end, so the panels are placed by `AbsoluteAlignment` and `AbsoluteRoundedCornerShape` and stand on the side they came from in a right-to-left layout too. (The mirrored *order* of what sits where is still open, H6 of the [Home](linker_Home.md).)

## Options dropped

| Option | Why not |
| --- | --- |
| A gesture handler on each view (as it was) | Three handlers that disagree about the direction and the dim area, and each missed a case. One rule in one state is testable with numbers |
| A swipe across the way jumps to the next view (left over the Quran panel brings the calendar) | Two things happen at once and the way back stops being the opposite of the way in. Closing first is calmer |
| Only a larger grip on the sheet | Does not help the panels or the dim area, and a reader should not have to find a bar |
| Position only, no speed | A quick flick that stops short springs back, which feels broken on a phone |

## Tests

The rules are tested with numbers, without a screen (`OverviewSlidesTest`, `OverviewSlidesFullPageTest`), the growth is laid out for real in a window of its own (`GrowingFrameTest`: the size, the grip's edge and the width of the content in all four directions, and a list that shows more as the sheet grows), and the whole is walked on the home (`HomeFlowTest`, `HomeSecondSlideFlowTest`). The pictures of a pull in all four directions come from `Flows/Home_Slides/pull_to_page.txt` of the driver ([look without a window](../../Setup/App_Skills/preview_Walkthroughs.md)). What a pull feels like under a thumb is for the phone: [on the phone](../../../Live_Working/Owner_Checks/on_The_Phone.md).

## Every direction is a swipe view

- **A slide always brings a view that follows the finger and is taken back by the opposite swipe**, whichever content the reader put on that direction. Nothing is the one content that brings no view.
- **All features is a view from the top by default**: the Quran's block and every line of the page of all features, drawn by the same `MenuBody` from the same `menuSections`, so the view and the page never disagree. The page stays the home of the gear and the Home pill, and the corner button of the home still opens it directly, so no gesture is the only way.

| All features as a view | Verdict |
| --- | --- |
| The page after a short pull (as it was) | Dropped: the one exception to the rule, and the finger had nothing to follow |
| A short sheet with the names of the sections | Dropped: a menu that needs one more tap to be a menu |
| The body of the page in a sheet (built) | One source for page and view; the sheet scrolls where the list is longer than it |

| Full page of Yours | Verdict |
| --- | --- |
| None, and no button (built) | The view already shows all four doors, and each door is a page of its own. A page that repeats the view is a button to the same thing |
| A Yours page with the same four lines | Dropped for the same reason; it can come when it has more to show than the view |
| The page of all features | Dropped: a different title and a longer list than what was open |

## The full-screen button

- `FullScreenButton` (`core/design/components/controls/SymbolButtons.kt`, beside `BackButton`) is Lucide `maximize-2`, two arrows moving apart, in a 48 dp target; a screen reader says "Open in full screen". It only says "bigger": the page is the caller's. Any sheet of the app that has a full page can use it.
- **One place, guaranteed by the frame.** The head of every view is `OverviewHeader` (in the package of `OverviewFrame`), which puts the button at the end of its row when the frame says the view has a page (`LocalOverviewFullScreen`). A view that uses the head cannot forget the button, and a test opens each view and finds exactly one. The home takes a map `fullScreen` from content to page: Prayer times, the Quran (the surah list), the calendar, all features (the main menu), and the duas (`DuaPage`) in a build that holds a duas file. A content that is not in the map, Yours, shows no button.
- The icon is 20 dp in a target of 48, and the row gives it only 24 dp, so a long title keeps its room (the month of the calendar stays on one line on a narrow phone) while the target still has a finger's width and the icon's edge stands on the edge of the content.
- **The rows at the foot of the prayer and calendar views stay.** "All prayer times" and "The calendar" open the same pages as the button, but an icon alone has no word (the bar of `mobile-app-quality`), and the rows say what the page holds.
- Back from a full page lands on the view the reader left, whichever way they went to the page (the button, a second slide, a row inside the view). The opposite swipe, or Back once more, then takes the view back home. See the next part.

## A second slide the same way opens the full page

*Owner, 2026-11-01: "swiping two times in one direction should give you also the fullscreen". The first slide brings the view, the second one the same way brings its page. Owner, 2026-11-02: the grip of the view can be held, and pulling on then makes the view follow the finger to the full screen, in all four directions.*

- **A finger that comes down on an open view and goes on the way the view came in pulls it on.** The view is fully open already, so what is left is a pull towards the page, and the view follows the finger (below). Lifting the finger opens the page when the view came a third of the way to the full screen (as it took a third to open the view), or when the finger was quick (faster than 1,200 px/s) and the view had come at least an eighth of the way. A shorter, slower pull lets go and the view settles open again. The grip is the place to hold, and anywhere on the view does the same.
- **One stroke is one view.** The finger that brought a view never opens its page, however far it goes: only the next finger does. So a long first slide cannot skip the view, and "two times" means two slides.
- **A touch that stops a glide counts as the second slide**, so two quick flicks in a row reach the page: the second finger carries the view to open and then on. A finger that goes back at the end, quickly, decides alone, as for every view: it takes the view back.
- **A sheet whose list scrolls the same way gives the list its share first.** The content scrolls, and only what it cannot use (it stands at its end) pulls the sheet on. A fling that the list has left over at its end opens nothing, because only a finger that is down can pull. Panels scroll vertically only, so their horizontal pull reaches the home's one finger directly.
- **A view without a page is not pulled on.** Yours stays open, and what the finger could not use is not taken from it.
- **The view follows the finger to the full screen, in all four directions** (`GrowingFrame`, `OverviewGrowth.kt`). The frame grows by what the finger pulls, one to one, so the grip stays under the finger: a sheet from below grows upwards with its grip on the top edge, a sheet from above grows downwards with its grip on the bottom edge, a panel grows towards the middle with its grip on the inner edge. It grows until it fills the screen (a sheet stops below the status bar, as the sheet from above starts below it) and no further. The content starts at the top or the left of the view, as text does, and keeps the width it had, so nothing reflows under the finger and the room that opens is paper at its end; a list in a sheet may use that room and shows more rows. The frame tells `OverviewSlides` how deep it is and how far it can still grow (`reportExtent`, `reportReach`), so the finger, the edge and "a third of the way" are all measured on the real view, a short sheet or a tall one.
- **The page comes over the view as the finger lifts.** On a lift that opens the page, the page is asked for at once, with the app's usual transition, and the view finishes growing to the full screen under it. It is back at its open size when the page covers it, so Back lands on the view as it was. A lift short of that lets the view settle back to its open size. With the device's remove-animations setting on, it all happens in one step.
- **The button and the phone answer while the finger pulls.** The arrows of the full-screen button grow by a third and take the accent colour as the pull nears the point where lifting opens the page, and the phone ticks once there (`Ticks.fullPageReached`, held to the reader's choice for touch feedback like every tick). Nothing of this is an animation of its own: it is the finger.
- **The view stays open under the page, and Back lands on it.** The home keeps the settled open view (direction and content) when it is left for a page and when the phone turns (`OverviewSlides.saver`, saved with the home's own state), so Back from the page of the button, of a second slide or of a row inside the view lands where the reader was. A home alone, or a view that is only being dragged, keeps nothing and comes back bare.
- **The hand teaches the first slide only** (owner, 2026-11-02). The second slide is a shortcut: the button in the head of the view always reaches the page, the sentence on the Home settings page names the second slide, and the pull answers while it happens (the view follows the finger, the arrows grow, one tick). A hand that showed two slides in a row would make the home busy, so that is dropped; it can come back if readers do not find the shortcut.

| Way to the page | Verdict |
| --- | --- |
| Lift decides: a third of the way to the full screen, or a quick finger that pulled at least an eighth of it (built) | Same rule as the first slide, measured on the room the view still has, so a reader who knows one knows the other; the finger can still change its mind until it lifts |
| The page opens the moment the finger passes the distance | Dropped: no way back for a finger that overshoots, and the first slide is decided by lifting too |
| Any movement of a second finger opens the page | Dropped: a touch that stops a glide, or a scroll that ends at the end of a list, would open pages |
| The view grows over the whole screen and stays as the page | Dropped: the page is another screen with its own title, Back and content, and a view that turns into it needs the two to match to the pixel. The view grows as far as the finger takes it, and the real page comes over it at the lift |
| Only the grip and the dim area count, lists never | Dropped: the one view whose sheet has a list would not have the gesture. List first, then the leftover, gives it everywhere |
| A fling that the list leaves over at its end counts | Dropped: flicking a long list to its end would open a page |
| Back from the page lands on the bare home (as before) | Dropped: two slides in, and one Back out of both. The stack of states is home, view, page |
| Back from the page lands on the view (built) | Home, view, page, and each Back is one step, like a bottom sheet that expands and folds in |

| The view while the finger pulls | Verdict |
| --- | --- |
| It stands out a little from its edge, a rubber band of 28 dp (as it was) | Dropped: the pull was felt but the view did not follow the finger, and the grip left the finger at once |
| It grows one to one with the finger up to the full screen, the content staying put (built) | The grip stays under the finger in all four directions, nothing reflows, and one layout serves a sheet from either side and a panel from either side |
| It is scaled up with the finger | Dropped: text and corners would stretch, and a view would be seen at a size it never has |
| The content is laid out again at every step | Dropped for a panel, whose lines would break differently under the finger. Built for the height of a sheet only, so a list shows more rows while a short content keeps its size |
| The content starts at the top or the left of the view and the room that opens is paper at its end (built) | The content ends where the content of the page begins, whichever side the view came from. It moves with the finger on a sheet from below and on a panel from the right, and stays on the other two |
| The content moves with the grip in all four | Dropped: on a sheet from above it would slide down from under the status bar and leave a blank band, and end far from where the page begins |
| The content stays at the edge the view came from | Dropped: on a sheet from below the grip would leave the content behind, with paper between them |

## The reader chooses where each swipe lands

*Owner, 2026-11-01: the same settings page should let the reader select where each swipe lands, and the duas should be an option, so a reader can prefer them on a slide to a place of their own.*

- The choice already lived on the Home page of the settings: the group "Slides" has a row for each direction, and a row opens the list of contents with the chosen one ticked (a content that another slide has swaps places, so no view is on two slides; Nothing may sit on any number).
- **Duas is one more content** (`HomeContent.Duas`), with a view of the categories, the same rows as the first page of the section, and the full-screen button to `DuaPage`.
- **The duas are offered only where the build holds a duas file.** The page of the choice takes the list of what the build offers (`HomeSlideScreen.offered`), so a public build, which carries no file until our own list is built and checked, never lists them. A saved choice that meets a build without the file is a bug of whoever carried the data over: it stops where the view would open, with a message that says so, and is not replaced by something else.

## The swipe view as a reusable component

*Owner, 2026-11-01: "this could become a reusable component". The home is the first screen that uses it, and nothing in the component names the home.*

- **Where it lives.** `core/design/components/overview/` holds the state (`OverviewSlides<K>`, generic in the screen's name for a view), the finger (`overviewFinger`, a modifier for the box that fills the screen), the host (`OverviewHost`: dim layer, view and Back), the frame (`OverviewFrame`: the sheet or the panel, and `GrowingFrame` in `OverviewGrowth.kt`, the layout that grows with the finger), the pull of a sheet's list (`OverviewPull`) and the head (`OverviewHeader`). `core/design/gestures/FingerDirection.kt` holds the four ways of a finger, which the settings of the home store by name, as the settings of the reader store the design's `AppTheme`.
- **What a screen brings to it.** What each way brings (a function from a way to a view, null where it brings nothing), the view itself (a composable per view, starting with `OverviewHeader`), the page of a view (a function from a view to what opens it, null where there is none) and the words a screen reader needs. The rest is the component's: how the view follows the finger, the way back, the second slide, the growth to the full screen and the tick, and keeping the open view across a page and a turn of the phone.
- **What stays on the home.** What each way brings is the reader's choice (`HomeSettings.bringing`), the arrows and the hand that teach the slides (`feature/home/slides`), the actions that name each view for a screen reader and the sentence on the settings page. The trails and the hand teach the home's own slides, so they stay with the home (owner, 2026-11-02).
- **Used by one screen today, on purpose.** `consumers.py` lists the folder as "probably belongs in feature/home", which is the rule of the [file tree plan](../../../Live_Working/file_Tree_Plan.md) for a piece that looks reusable; the owner's decision is the exception, and the plan says so.

```kotlin
val slides = rememberSaveable(saver = remember { OverviewSlides.saver(pageOf, { it.name }, { View.valueOf(it) }) }) { OverviewSlides(pageOf) }
Box(Modifier.fillMaxSize().overviewFinger(slides, spec, bringing = ::viewOfWay) { /* the reader found the slide */ }) {
    // the screen
    slides.slide?.let { open -> OverviewHost(slides, open.direction, spec, "Close", pageOf(open.content)) { ViewOf(open.content) } }
}
```

| Where the swipe view lives | Verdict |
| --- | --- |
| In `feature/home/slides`, as it was | Dropped: another screen could not use it (a feature never imports another feature), and the six views composed in `entries` already imported their head from a feature |
| `core/design/components/overview`, generic in the view (built) | What is not the home's has no word of the home in it; the home passes functions, as the sheets pass `onDismiss` to `SheetHost` |
| A new `core/swipe` subject beside `core/home` | Dropped: it is drawing and gesture with no data of its own, and the design components are sorted by their kind |
| `SheetHost` grown to four sides | Dropped: it is one sheet from the bottom behind a dim layer; the overview starts on the bare screen, comes from four sides and has a page behind it. They share two numbers (a third, 1,200 px/s), written once in `SlideDecision` (below) |

**Where the two shared numbers live.** The page sheets and the swipe views decide a lifted view the same way, so the two numbers (a third of the way, 1,200 px/s) are one object, `SlideDecision`, and the question is which folder holds it. Its two users are `core/design/components/pages` and `core/design/components/overview`, sibling folders.

| Where the numbers live | Verdict |
| --- | --- |
| `core/design/gestures/SlideDecision.kt`, beside `FingerDirection` (built) | The folder is how a finger is read (its four ways and what a lifted finger decides). Both users import down into it, so no component reaches into another one, and the one place says that the sheets and the swipe views feel the same on purpose |
| In `components/pages`, beside `SheetPull` | Dropped: `overview` would import from a sibling component folder, and `pages` holds the frames of pages, not fingers |
| In `motion/`, with `Motion` | Dropped: `Motion` is how long the app's movements take, and a finger's decision comes before any movement starts |
| A new `core/design/slides/` for the state of both | Dropped: the sheet has one way, a nested scroll and a host, the overview four ways and a page (the reasons of `SheetHost` grown to four sides above), and a folder for one small object holds nothing a file does not |
| Two private copies and a test that they are equal | Dropped: the fact stays written twice and a test guards a copy; they are equal on purpose, so one place says so |

If the sheets and the swipe views ever need to differ, the object splits into two constants and one import changes in each.
