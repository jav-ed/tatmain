# Home settings page: the home in small, with the slides round it (2026-11-06)

*The owner, looking at the Home page of the settings on the phone: "it's called Home, it looks okay, but I think you can do it better as well", and left the direction to the agent. The page was a list of nine rows about a picture the reader could not see. This page keeps the options weighed and what is built. The decisions behind the choices it holds are in [Contents and pictures](brainstorm_Directions_And_Scenes.md), [Backdrop layers](backdrop_Layers.md) and [Home arrows](home_Arrows.md); what the reader meets is in [Settings and the start](built_Settings_And_Start.md).*

## What was wrong

A page called Home that shows no home. The four slides were four rows of words ("Slide up: Prayer times") that the reader had to picture on a phone, the thumbnail of the picture was 36 dp wide, and the switches ("The next prayer", the arrows at the edges) changed things the page did not show. The list is clear, so this was not a fix of a fault: it was a page that could say more with the same room.

## Options weighed

| Option | Verdict |
| --- | --- |
| 0. The list as it was: a picture row, four slide rows, three switches | Clear and quiet, but it is words about a picture. Dropped as the first thing the reader sees; its rows stay as the answer for large text (below). |
| A. A bigger picture row, a wide card of the picture on top, the rest as before | One picture, but the slides stay a list and the home is still not shown whole. Dropped. |
| B. **The home in small, with the four slides standing round it at the side they come from** | The reader sees the model (a side, a view) instead of reading it, every choice of the page shows in the small home at once, and the small home is the real one (same code), so nothing is a second drawing to keep right. **Chosen.** |
| C. Tabs: Picture, Slides, Extras | Three taps to see what ten controls would show in two screens. Dropped. |
| D. The small home pinned under the header while the rows scroll (`PageScaffold.pinned`) | Always in sight, but it keeps 300 dp of a phone for a picture while three switches are changed. Dropped. |
| E. The names of the slides written over the small home, on its edges | At a third of the size the words are unreadable and they cover the picture. Dropped: the chips stand outside it. |

## What is built

- **The small home** ([HomeMiniature.kt](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/home/settings/HomeMiniature.kt)) is `HomeFace`, the code the home is drawn with, laid out on a phone of 360 x 640 dp and drawn at the scale that makes the phone 150 dp wide. It takes the moment of the home (its sky, its date, its pill), stands still (no movement layer), and answers no touch. `HomeFace` has an `insets` parameter for this: the copy uses the strips of a typical phone (28 dp at the top, 16 dp at the foot) so it looks the same on every device and in every offscreen picture. It is no node for a screen reader (the rows of the page are), and a tap on it opens the page of the starting picture.
- **The map** ([HomeMap.kt](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/home/settings/HomeMap.kt)) puts a chip at each side of the small home: what comes up from the bottom is under it, what comes down from the top is over it, the two sides at its sides (the slide right comes from the left edge, as its trail on the home does). A chip is an arrow in a gold ring that points at the home (the way of the finger), the way in words ("Slide up") and what it brings now ("Prayer times", "Nothing"); a tap opens the choice of that slide. The map does not turn round in a right-to-left layout, as the marks of the home do not. The names of what the slides bring wrap inside the side chips ("The / Quran", "Prayer / times"): at 84 dp they hold nothing longer than one word, and wider chips would take the room of the small home, which is the first thing the page shows. The top and bottom chips are as wide as the small home and hold a name on one line.
- **Large text.** The side chips are 84 dp wide and hold "Prayer times" on two lines. With text above 1.2 times, or a window too narrow to leave 110 dp for the small home, the chips cannot hold their words, so the small home stands alone over the four rows of the list of old (option 0). The rows say the same, so nothing is lost and no text is cut.
- **Direction in the list.** Mirror the rows and their navigation chevrons with the interface. The miniature, the physical positions around it and the arrows that name a swipe keep their real directions. A rightward swipe still opens the choice for Slide right.
- **Under the map:** the Starting picture row (its small thumbnail is gone, the small home above it is the picture) and the three switches, whose words follow what the home shows now ("The prayer to come and the time left, at the bottom").

## Open

- How the page reads on the phone (the size of the small home against the chips, the touch size of the chips at arm's length) is in [On the phone](../../../Live_Working/Owner_Checks/on_The_Phone.md).
