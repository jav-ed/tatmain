# The reciters pages (N11)

*Choosing a reciter, and the page of one reciter. The pack rows of the surahs on that page are drawn by [the downloads pages](downloads_Pages.md). What each page holds, why, and what to know when building ([Navigation N11](linker_Navigation.md)).*

## Choosing: faces in circles

The owner (2026-12-22) found the rows of the first design ugly: "maybe we should have 3 columns or even circles". The page is for choosing, so it shows the voices and nothing that belongs to downloading.

- **The stage** at the top holds the reader's voice: its face, "Your reciter", its name, where its recitation stands on the phone and the ring that lets it be heard. It stays in sight while the faces scroll, so a tap on any face is answered at once; in a low window and at large text it scrolls with them. A tap on it opens the page of the voice.
- **The faces** stand three side by side in circles (two at large text, five on a wide window), each with its whole name. **A tap takes the voice at once** (the rows needed three taps); a surah that plays goes on in the new voice at the same ayah, so nothing is lost by trying. While a short recitation is heard, a tap on another face lets that one be heard. A long press opens the page of a voice without taking it.
- **The order** is made once per visit and does not change under the finger: the voice the reader came with stays first, so the way back is one tap, then voices with a photograph, then those with a mark. Voices with more than one surah on the phone have a section of their own above the rest, once there is one besides the voice the reader came with (that one is on the stage already).
- Sizes, riwaya and the wording of the source are on the page of the voice. A line that is the same under most voices is not said in a list.

| Structure weighed | Verdict |
| --- | --- |
| **Circles, three columns, the reader's voice on top** | Twelve voices at a glance and whole names. **Chosen**, with the ground of the stage taken from the page of one voice. |
| Two columns of tall portraits with the name on them | Six voices at a glance. The photographs are 200 px wide and turn soft at that size. |
| One large face, swiped sideways, names below | Beautiful for five voices; a hundred of them hide behind a swipe. |
| Rows with a small face, two or three lines and a ring (2026-10-22 to 2026-12-22) | Six voices at a glance, mostly small print. |

## The page of one voice

The same stage, large and centred: the face with fine golden rings going out from it, the name, what the recording is, and side by side the two things a reader does here, "Hear" and "Use this reciter". Under it whose recording it is and who took the photograph (that credit stays above the 114 surahs), then "About this recording" as a row that opens (style, audio quality, following along), the photographs, and the recitation surah by surah. The photograph over the full width was weighed and dropped for the same reason as above: 200 px.

**What holds on both:** the stage is the dark glass of the theme (`hero`), so it is deep on light and dark pages alike; its rings fade out before the words begin; no face is drawn larger than its photograph carries.

## Gotchas

- **Figtree has no no-break hyphen** (U+2011; Newsreader has U+2010 only), so the no-break hyphen of `NoWidowText` is drawn by another font. A word joiner (U+2060) after the hyphen is invisible, takes no room and is honoured by the line breakers of Android and the desktop; `NameText` uses it. The text a test sees stays the name as it was made.
- **Compose does not deliver touches outside the bounds of the parent.** A layout that reports a smaller size than its target takes the touch area away.
- **A top-level `val` computed from two others must come after them:** Kotlin sets them in the order they are written.
