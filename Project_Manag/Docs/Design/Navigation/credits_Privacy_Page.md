# The credits and privacy pages (N11, 2026-10-22)

*The design pass of 2026-10-22 over the credits and "Privacy" (route `privacy`). The first page of the credits is "Thanks" since 2026-12-24 ([the spec](../../Thanks/target_Spec.md)); the source blocks and the privacy page keep what is written here. The versions drawn, the direction and what to know when building ([Navigation N11](linker_Navigation.md)); the owner's spec of the credits is in [the thanks spec](../../Thanks/target_Spec.md).*

## Versions drawn

Both pages in three versions with the real palettes, light and Night (the Arabic as bars, never typed; the deep card drawn flat).

**Privacy**

| Version | What it is | Verdict |
| --- | --- | --- |
| A. Before | Semibold title, caption lines, one block per part, "What stays" first | Sound and complete. The answer is second: "What stays on your phone" opens with a sentence of fifteen lines, and "What leaves your phone" (nothing on its own: no account, no tracking, no ads), the answer a reader looks for first, comes under all of it. Every part is a semibold title over caption lines (13 sp, secondary ink), a wall of grey, and unlike the gold label of the credits and the other pages. |
| B. Rows | The gold label of `PageSection` for every part (as on the other pages), the claims at body size in the ink, one claim to a paragraph, the sentence as twelve rows with a small gold dot; the order as it was | Scannable, one language with the other pages, no new rule. The answer is still second. |
| C. Verdict first | B, and "What leaves your phone" first, on the one deep card of the page (the gold label, the two short sentences in the serif of the entries, the rest in the card's quiet ink); "When you download" follows at once because the card says "as the next part says"; then "What stays" | The answer is the first thing a reader sees and the card is the one deep thing of the page, as the goal card is of its page. **Direction: C.** |

**Credits**

| Version | What it is | Verdict |
| --- | --- | --- |
| A. Before | A semibold name, the thanks at body size, caption facts, a link, 24 dp between blocks; the name block and the thanks to everyone as plain lines | Sound and complete. A group is as weak as a block (the gold group label at 14 sp is smaller than the 16 sp semibold block names under it, and the room above a group is about the room between two blocks), nothing to scan by (14 blocks of one anatomy at nearly one weight, so the names do not stand out from the sentences), and a stray top (the line the page exists for, the thanks to everyone, set like a caption). |
| B. Names lead | The thanks to everyone as the lead line in the serif, a centred masthead (the Arabic word, the name, what it means), every source named by an entry of 22 sp, 32 dp between blocks and one more step above a group | Scannable by name, cheap, no new part. The masthead is still a loose paragraph under a sentence. |
| C. Thanks lead | The masthead as the deep card (the Arabic word, the name in gold, the thanks to everyone in the serif); in each block a small quiet name over the thanks set in the serif at 22 sp | "Thanks leads" taken literally, and a strong top. But the du'a is one long sentence six times, and at 22 sp it is four or five lines each: heavier than before, the page the longest of the three, and loud where the owner asked for calm. |

**Direction for the credits: B with the deep card of C for the top.** The page opens on the one deep card, which carries the thanks to everyone (so the line the page exists for is the first and the largest thing on it); the sources are found by their names; the thanks stay in the size of the text, as the owner's spec says.

## Source links

Keep the attribution and destination in the credit record. For the timing data, **Read the licence** opens the recorded address and **Show address** exposes the same destination for inspection or selection without launching a browser. Keep the URL left to right. The external-link mark needs its own space even when a label wraps. The heading and licence notice stay visible.

## Gotchas

- **A heading and a plain text on one node.** `Modifier.semantics { heading() }` before `clearAndSetSemantics { text = ... }` keeps both: Compose applies the modifiers of a node from the inside out and a clearing modifier drops only what lies inside it. That is why `hasText(group) and heading` still finds the block names.
- **Collapsing was weighed and left.** Putting each source's facts behind a tap would shorten the credits page by half, but the owner's [spec](../../Thanks/target_Spec.md) says the short terms are always shown, the tests scroll to every block, and the page exists to be read. A way to jump between the seven groups was left for the same reason: the groups are a flick apart and the labels are headings for a screen reader.
