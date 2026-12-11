# Azan: the muezzin on the adhan screen

**Dropped (owner, 2026-12-03).** The owner saw the head in the first pictures of the adhan screen and found it ugly: "I don't get why we need even that head." The screen shows the phrase being called in its place (Arabic and transliteration, the meaning as a choice, [screens](../screens.md)). What follows is the earlier plan, kept as what was weighed.

The owner's drawing (2026-10-10): on the adhan screen a muezzin is drawn with **only a head and a nose**. No eyes, no eyebrows, no mouth. The head **turns to the right and to the left as in the call** (the owner described the turns, not which phrase each belongs to: the common practice is the right at "hayya 'ala-s-salah" and the left at "hayya 'ala-l-falah", the owner confirms it in [to decide](../../../Live_Working/Owner_Checks/to_Decide.md) before it is built). It is in Compose's own animation, with no added library, and when the reader wants less motion the head is **still**.

## Design

- **Form:** a head as one calm shape in the colours of the theme, a nose as one stroke or a small shape, nothing else, so it can never read as a portrait of a person. Not a star, not a building ([Design system](../../Architecture/design_System.md)). A turban or a cap only if the owner asks later.
- **Motion:** a turn of the head about the vertical axis, shown flat as a slide and a squeeze of the shape (the nose moves to the side of the head and the head narrows, as a head does when it turns), eased, at the pace of the recording while it plays, and at rest when the call is over. A turn is triggered by the **phrase in the recording**: that needs the time of "hayya 'ala-s-salah" and "hayya 'ala-l-falah" in the voice that plays. Those times are a data file of the voice, made for each recording and checked by the owner's ear, because the recordings differ. Until a voice has them, the head turns at an even pace through the call and says nothing about the words.
- **Reduce motion:** the head does not move. The words of the screen stay, so nothing is lost.
- **Where:** on the screen the call opens (the notification's tap, or the player of the adhan), and in the page of a voice next to its hearing.

## Built

Nothing yet. The drawing waits for the first adhan voice and for the player of the call, so the animation can be seen working with a real sound. The [animation polish plan](../../Design/Polish/Animations/current_Animations.md) lists the muezzin as open.

Related: the [prayer figure](../../Prayer_Figure/linker_Prayer_Figure.md) (2026-10-12) follows the same rule of the face (a head and a small tiny nose, no eyes, no eyebrows, no mouth, no ears, no beard) and is the picture of the line "Prayer times" on the main menu.
