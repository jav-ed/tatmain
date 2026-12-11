# The contrast of small text (N11, 2026-10-22)

*The colours behind the small words: the gold of the labels, the quiet lines on the deep card and the edges of rings, switches and fields. The finding in short, the versions drawn, the direction and what to know when working out a ratio ([Navigation N11](linker_Navigation.md)). The measurement of every theme and role is in [the study](../../Investigation/Readability/small_Text_Contrast.md).*

## The finding in short

The limits are the WCAG ones: 4.5 for text under 24 sp (18.7 sp when bold, so a 14 sp Medium label is not large text) and 3 for large text and for the parts of a control that tell what it is or what state it is in. The gold was chosen to look right as an ornament, where 3 is enough, and then used as the letters of about forty labels. In the four light themes it read 2.9 to 4.4 on the page, on a raised card and on a highlighted ayah. The lighter start of the deep card, where its labels sit, was worse (2.59 on Sand), and the outline of a field was about 1.3 against the 3 it needs. The four dark themes passed everywhere.

## Versions drawn

Drawn on the real palettes of Light, Sepia and Sand, with the ratios computed from the colours in each cell.

| Version | What it is | Verdict |
| --- | --- | --- |
| A. A second gold for text | `ornamentText`: the gold darkened toward the ink only as far as its theme needs (Light 4.5 on the page, a card and a highlighted ayah); lines, rings and icons keep the gold. The deep card brightens its gold the same way | Keeps the gold as the signature, every call site is a one-word change, a theme that already reads (every dark one) does not move at all. The share card already does this: its Paper look has its own darker gold for text. |
| B. One gold, larger and bolder | The labels at 18.7 sp bold count as large text and need 3 | Rejected. It breaks the hierarchy of the page (a label would be as loud as a title), still fails on the highlighted ayah (Light 2.90) and on the Sand card (2.59), and does nothing for the rings. |
| C. Labels in ink with a gold mark | The label in the quiet ink (4.76 and up), the gold only as a small dot before it | Passes everywhere, but the gold shrinks to a dot, the labels become the same grey as the captions under them, and about forty call sites gain a mark and a layout. The most change for the same numbers. |

**Direction: A.** It is the version that changes the look least. The Contrast theme and the dark ones are untouched where the numbers allow it. The rules that came out of it: **a gold that is a line and a gold that is a letter are two roles**, **a role is derived to the contrast it needs and the app stops where a palette cannot reach it**, **the edge of a thing that is chosen or written in reads at 3:1**. The roles (`ornamentText`, `edge`, `heroOrnament`, `heroQuiet`) are derived in `Contrast.kt`; [the design system](../../Architecture/design_System.md) lists them with the limits.

## Gotchas

- **Compose mixes colours in Oklab,** not in sRGB (`lerp`), so a script that wants the numbers of a palette has to mix the same way. `theme_contrast.py` does and reads the palettes from the source.
- **`Color.copy(alpha = x)` sets the opacity, it does not multiply.** The ring `textSecondary.copy(alpha = 0.4f)` is 40% ink, not 40% of the 68% of the secondary text. Easy to misread when working a ratio out by hand.
- **A pale gold on a mid-dark colour is the same brightness twice.** On the terracotta card of Sand the gold has to be nearly cream (F2E2B1) to read: there a gold label is mostly a warm light, and the gold stays in the frame and the lattice.
