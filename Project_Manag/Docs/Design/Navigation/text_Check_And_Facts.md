# The text check and the surah facts (N11, 2026-10-22)

*Two pages that state what is known: "Check Arabic (Quran)" (feature SD8, called "Check the text" until 2026-12-11, which says whether the text in the app is whole) and the facts of a surah (S13, which says how long it is and where it stands). The versions drawn, the direction and the rules ([Navigation N11](linker_Navigation.md)).*

## Versions drawn

Both pages in three versions each, in the real palettes, light and Night (the Arabic name drawn as a bar; the text check also in its failing state).

Before, the text check gave its answer ("All 8 files match.") a fifth of the way down, after seven lines of explanation and at the size of the page title, and every file said "Matches the recorded fingerprint", so the one line that could ever differ was lost among seven that could not. The facts of a surah were a table of eight rows of one weight, with the label squeezed by weight (1 to 1.4) so that "Order of revelation" broke in two lines.

| Check the text | What it is | Verdict |
| --- | --- | --- |
| A. Seal card | The answer on the one deep card of the page (a ring with a tick, "All 8 files match.", one sentence, the version of the text), the files under a gold label with a tick at the end and the fingerprint under each name, how it is done at the foot. When a file differs the card becomes a plain one with a heavy frame, a filled ring with a cross and the words to follow | The answer first and with a sign; the page spends its one deep card on the thing it exists for; the proof stays on the page. The alarm needs a look of its own (see the gotchas). |
| B. Quiet seal | The same on the paper with no card: a ring and two lines, the version under them | Calmer and cheaper to build, but too light for the answer the whole page is for: it reads like any status line. |
| C. Folded proof | One line for the answer, the files in two groups with only a tick, the fingerprints behind "Show the fingerprints" | The quietest, but the proof is one tap away on the page that exists to show it, and it adds a state (open or shut) and a button to a page that has none. |

| Surah facts | What it is | Verdict |
| --- | --- | --- |
| A. The table, repaired | The rows as they are, the label no longer squeezed, the prostrations one to a line | The smallest change. Still eight rows of one weight. |
| B. One column | Each fact is its name in gold over its value in the voice face, a hairline between them | Calm, and it holds at any text size. Eight blocks tall, so the page no longer reads at a glance. |
| C. Figures and pairs | The counts as three large figures, then the facts in pairs (where and when it was revealed, juz and Mushaf pages), then the prostrations; every fact has its name over it | Says how long the surah is before anything else, in one pattern (the name over the value, as the calendar says its day), and fits the first screen. |

**Direction: A for the text check, C for the facts.** The rules that came out of it: **a page that gives an answer gives it first, with a sign, and says how it was reached after it**; **a sentence that repeats for every row is a sign waiting to be drawn**; **this palette has no colour for what is wrong, so a failure is told by a cross, the ink and the words, never by the accent**; **a string to be compared stands in a face of one width and in groups**; and **a fact is its name in gold over its value** (counts as figures of the voice face, with lining digits).

## Gotchas

- **A palette without a red.** `QuranColors` has no colour for something wrong, and the accent is the colour of what is well (the chosen row, the tick), so a failing check in the accent says "fine" to a glance and contradicts its own cross. The alarm is built in the ink, with a filled ring, a cross, a heavy frame and the words, which agree with each other. A colour for failure would be a token of the design system, one place; the page takes it in `DifferCard` and `DifferRow` only.
- **A fingerprint needs a face of one width.** The letters of Figtree have different widths, so two fingerprints can only be read against each other, digit under digit, in a monospace face. `FontFamily.Monospace` is the platform's own (nothing is bundled); it is used in one place, `Fingerprint`.
- **`LucideIcon` says nothing to a screen reader by design,** so the tick of a file that matches needs words of its own. It carries "Matches the recorded fingerprint" as a description, and the flow test asks for it by description.
- **A section spaces its children,** so the rows and the hairlines between them are one inner list (as on the collections sheet), or every hairline would stand 8 dp from its rows on both sides.
- **Three columns of figures break a number at a large text size.** A third of a line of 312 dp is about 100 dp, "1,274" at 32 sp is 76 dp wide and about 114 dp at 1.5 times the text size, so a `FlowRow` with the figures spread across the line wraps the third onto a second line instead.
- **A name is not given the no-widow glue.** "Translation: English · Saheeh International" leaves "International" alone on its second line at 360, and the glue would make it worse for "Translation: English · Transliteration": the last two words are "·" and the name, so the second line would begin with the dot. A break after the dot is the better fault.
