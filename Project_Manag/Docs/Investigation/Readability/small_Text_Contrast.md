# The contrast of small text: the measurement

*The numbers behind [the contrast of small text](../../Design/Navigation/theme_Contrast.md), the design record that holds the versions drawn, the direction and the rules. This is the first measurement, taken before the second gold (`ornamentText`) existed, and it is not kept up to date, because a palette changes it. `ThemeContrastTest` guards the limits for every theme, and `.agents/skills/app-skills/Code/Preview/theme_contrast.py` prints the current table of every theme and role (`--fails` for the weak rows only, `--md` for a Markdown table).*

## Method

All nine themes and every colour role, each on the surface the role sits on (a translucent role is laid over it first). The limits are the WCAG ones: **4.5** for text under 24 sp (18.7 sp when bold, the strict reading of "large text", so a 14 sp Medium label is **not** large) and **3** for large text and for the parts of a control that tell what it is or what state it is in (1.4.11). Decoration (hairlines, the lattice, the frame of a card) needs nothing.

## What failed

Only the rows that failed are listed, and the bold numbers are the ones under the limit.

| Role | Needs | Light | Sepia | Olive | Sand | Contrast |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Gold label or caption (14 and 13 sp) on the page | 4.5 | **3.35** | **3.43** | **3.64** | **4.12** | 8.06 |
| the same on a raised card | 4.5 | **3.58** | **3.72** | **3.96** | **4.41** | 7.20 |
| the same on the highlighted ayah (the line name, today in the calendar) | 4.5 | **2.90** | **2.97** | **3.13** | **3.49** | 6.04 |
| Gold label on the deep card, lighter end | 4.5 | **3.77** | **3.56** | **3.09** | **2.59** | **3.46** |
| Quiet line on the deep card (78%), lighter end | 4.5 | 4.61 | **4.11** | **3.85** | **3.43** | 5.89 |
| Ring of a row that is not chosen (40% ink) | 3 | **2.38** | **2.29** | **2.30** | **2.27** | **2.85** |
| Outline of a field (the hairline of the dividers) | 3 | **1.27** | **1.28** | **1.29** | **1.31** | 3.57 |

## What it showed

- **The four light themes and the Contrast theme failed; the four dark themes and Contrast dark passed everywhere** (gold on a dark page is 8.8 to 14.6). The gold was chosen to look right as an ornament, where 3 is enough, and then used as the letters of about forty labels.
- **The deep card was the worst place.** Its gold is a lighter gold on a green, brown, olive, terracotta or blue card, and the card is lighter at its start, where the labels sit: on Sand the gold label was 2.59, below even what a line needs. On Sand even the paper title was only 4.56 there, so no opacity could make a quiet line read (99% was needed).
- **The field outline was nearly not there:** 1.27 against its own card and 1.2 against the page, in every theme but the high contrast pair. The raised card of a field is white on ivory (1.07), so the outline was all there was.
- **What held:** the ink (12.4 and up), secondary text and unchosen tab names (4.76 and up), accent text and button labels (5.18 and up), the outline of a switch that is off (3.31 and up), the gold lines and icons (3.35 and up, 3 is the limit) and the 34 sp Bismillah in gold (large text, 3.35 and up).
