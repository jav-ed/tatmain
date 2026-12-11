# Short duas: screens and experience

*For a reader with little schooling who glances instead of reading ([the bar](../../Decisions/Mobile_App_Quality/linker_Mobile_App_Quality.md), [PRODUCT.md](../../../../PRODUCT.md), [DESIGN.md](../../../../DESIGN.md)). The aim: from the first page of the duas to the first count in three taps, with nothing to read and nothing to learn. Options per part, a pick, and what is left to the owner. Nothing is built; the pages of the redesign that this joins are in [the pages as chosen](../Redesign/pages.md).*

## What the reader can do on the first try

Five things, with no help: find the section; see how a phrase is said; read what it means in one line; count it with a thumb; leave without losing the count when a call comes in. The first glance at each screen tells the reader what it is: its title, its main mark and its one button.

## The way in

| Option | What | For | Against | Verdict |
| --- | --- | --- | --- | --- |
| **P1. A wide card above the nine tiles on the first page of the duas** | title, a line, three Latin names as a taste | the reader of the duas finds it where the duas are; it may look different from the topic tiles, which is true (it is ours, and it is a page to do something on, not a page to read) | one more thing on a page that already has search, today's dua and nine tiles | **Recommended** |
| P2. A tenth tile among the topic tiles | the same look as the others | consistent | it hides the difference (the nine are Quran.com's topics, this one is a counter); the nine emblems are a set and a tenth needs one more drawing | Second choice |
| P3. A slide of the home ("Say today") | a counter on the home | daily use without a tap into a section | the home is the owner's and already has four slides | Later, as a choice of the home settings |
| P4. Only the line on the page of all features | | free | nobody finds it | Kept as a way in, dropped as the only one |

**The name of the card: "Short duas"** (the owner's words, plain). Dropped: "Powerful duas" (it claims a ranking, and Quran.com has a row of that name), "Dhikr" (a reader with little schooling may not know the word; it can stand under the title as a second line later) and "Words to say" (vague). The line under it, for the owner to read: "Short words to say any time, each with where it comes from."

## The list

| Option | What | Verdict |
| --- | --- | --- |
| **L1. A calm list** | a row per phrase: the Latin name large, the plain meaning in one line; the first four rows may sit under a small label "The four words dearest to Allah" if the owner wants the group | **Recommended.** Ten rows need no navigation aid; it is the quickest to read and the easiest to hit. |
| L2. Cards in a pager, a swipe between phrases | one card at a time with the counter inside | Fewer taps, but the others are hidden, a swipe needs a visible alternative, and a counter inside a pager is swiped by mistake. |
| L3. Groups by moment (after the prayer, morning, evening) | | Needs sets we do not have (Z-D6). |

The search of the duas page finds these too, by the Latin name as well as the title (typing "astag" finds Astaghfirullah). Today's dua draws from all duas; a rotation that shows "Subhanallah" as the dua of the day teaches little, so the owner may prefer it to skip these. That is a small decision for the block of the first page.

## One phrase: the page of saying it

In this order, from the top:

1. The Latin name, large: the title of the page.
2. The Arabic, the largest text on the page, the owner's pasted wording, set right to left.
3. The plain meaning, one line.
4. The worth line and its source: "The Prophet, peace be upon him, named it among the words dearest to Allah." and, as a small tappable line, "Sahih Muslim 2137". The wording of the line is the owner's.
5. The counter, in the lower part of the screen where the thumb rests.

**The counter**

| Option | What | Verdict |
| --- | --- | --- |
| **C1. A tap pad: the whole lower part of the screen is the button** | the number large in its middle, "Tap to count" under it before the first tap | **Recommended.** No aim is needed; it works with one hand and with a tremor; the target is the largest the screen can give. |
| C2. A round button | | A small target for the main act; harder with a wet or shaking thumb. |
| C3. A ring of beads that fills | decorative | Only as the target ring below, never as the counter itself. |
| C4. No counter, a "Done" button | | Loses what the owner asked for. |

Rules of the counter, each from the bar:

- **One tap, one count, answered at once.** The number changes within a frame, with a short soft tick (the system's haptic, none where the phone's own setting is off) and no sound.
- **A mistake is cheap.** A small "Back one" beside the number. "Start again" asks nothing and offers Undo for a few seconds: the bar prefers undo to asking.
- **No hidden gesture.** No long press and no swipe; everything is a visible button.
- **A target only where a hadith names one.** The ring closes at 100 for Subhanallahi wa bihamdihi (Bukhari 6405); the other phrases count up without end. At the target: one stronger tick, the ring complete and the line "Done." A dhikr is not used as an interface reaction, so the phrase itself keeps its place.
- **Nothing lost by accident.** The count survives rotation, a call and the app being sent away (`rememberSaveable`). It does not survive leaving the page on purpose, and nothing of it is kept for tomorrow.
- **No streak, no daily goal, no score, no sharing of numbers, no notice.** The app is calm and nothing is pressed ([PRODUCT.md](../../../../PRODUCT.md)); a counter that scolds is the opposite of this section.
- **The screen stays on while the page is open and the pad was touched in the last minutes** (decision 7), so the reader does not have to touch the phone to keep it awake.
- **The reader's text size is honoured.** At 1.5 the Arabic and the number wrap, and the pad stays the largest thing.
- **Screen reader.** The pad is one button named "Count, 12" (or "Count, 12 of 100"), and the number is announced every tenth tap and at the target, so the phone does not chatter.

## The wording and the Quran: telling them apart

The words of Ar-Rahman stand at the highest place ([honoring the words of Ar-Rahman](../../Brand/honoring_The_Quran.md)). The wording of a hadith must never look like them by accident.

| Option | What | Verdict |
| --- | --- | --- |
| X1. The reader's chosen Quran script, no sign | simplest | Dropped: the Quran and a hadith would look the same. |
| **X2. A label and a different treatment** | the reader's script, a quiet label "Taught by the Prophet, peace be upon him" on the page, and none of the Quran's marks (no ayah ends, no gold frame) | **Recommended now.** Free, and it tells. |
| X3. A second, plain Naskh font for the wording | Noto Naskh Arabic or the plain Amiri, both OFL and free to use (the Fonts page of Quran_Assets) | After pictures, if X2 is not clear enough. One more font to download and to credit, as a Quranic font is credited. |

Gap: the app holds only the three Quran fonts (Amiri Quran, King Fahd Uthmanic Hafs, King Fahd Hafs Nastaleeq); no plain Arabic font is in it. The Arabic here needs the installed Arabic (Quran) pack like every Arabic text of the app.

## Our words, for the owner to read word by word

| Where | Words |
| --- | --- |
| The card | Short duas. Short words to say any time, each with where it comes from. |
| A row | the Latin name; the plain meaning |
| The label of the wording | Taught by the Prophet, peace be upon him |
| The counter | Tap to count. Back one. Start again. Done. |
| The worth line | The Prophet, peace be upon him, named it … (one sentence, then its source) |
| A draft (test builds only) | Draft |

The voice rules apply: Allah, ayat, JazakAllahu khairan for readers, no "verse", no slang. Every sentence about a phrase is the owner's to read.

## States and conditions

- **Content.** The list is a file of the app, so there is no loading, empty or offline state. A broken file stops the load with the row named (no soft fallback).
- **Large text, wide window, right to left, dark, reduced motion.** The list stacks at large text. A wide window may show list and page side by side. The pad is symmetrical, so mirroring changes only the order of the small buttons. Dark follows the theme. With remove-animations on, the ring jumps to its value and the number just changes.
- **Interruptions.** Rotation and a call keep the count. The app killed in the background loses it, and the page does not promise otherwise.
- **Motion.** The number changes with a short cross-fade; the ring uses the durations the app already has; the card's emblem uses the draw-on of the others. Nothing moves that the reader did not touch.

## Proof owed before the owner is told it is done

Pictures at real size in light and dark, at 360 dp, at text size 1.5, in a wide window and mirrored: the card, the list, one phrase and the counter at zero, mid-count and at the target. A filmstrip of one tap (the tick) and of the arrival ([look at the app without a window](../../../../.agents/skills/app-skills/Operations/look_Without_A_Window.md)). A walk on the emulator with a thumb, then breaking it on purpose: rotate, send the app away and back, the largest text, remove-animations. The screen-reader run only when the owner asks.

## What the screens must never become

A score, a streak, a leaderboard, a notice that nags, a ranking of the phrases, a number invented by us, or a wording that looks like the Quran.
