# Known mistakes and newer versions of a translation

*A translation on the phone can have a mistake we know of, and its publisher can make a newer version. This page owns how the app knows both, what it tells the reader, and how a new kind of content joins the place for updates. The words belong to those who translated them and are never changed by us: [Quran text boundary](../Decisions/quran_Text_Boundary.md). How a download works: [Downloads](downloads.md).*

## Decided (owner, 2026-12-24)

- **A text with known mistakes stays on offer, and the reader is told at the ayah.** One line above the words, so it is read first, and "Why?" beside it. Dropped: a line below (read too late), a card (too loud where many ayat of a page have one), fading the words (harder to read), taking the text away (far more in it is sound and beneficial).
- **Always "mistakes we know of"**, never as if we had found all, and no percentage. The app says that mistakes we find are inshallah reported, without a state for each one.
- **One central place for updates**, on top of Downloads. Nothing is replaced silently: the reader takes a newer version, and what they have stays in use until the new one is here and checked. Dropped: a page of its own (hidden), cards with buttons (loud from two on).
- **The reader is told while they read**, because somebody who only reads never opens Downloads. A card over the foot of the reader says that the translation they read with was corrected, with "Get the latest version", and follows it until it is in place. At an ayah it corrects, "Why?" becomes "Get the corrected text". The card stands aside while the reader reads on, listens or has chosen an ayah. Closed, it stays closed for that version, and the update still waits in Downloads. Dropped: only at the ayah (few come there), a line on the overview (missed by whoever goes straight to reading), a sheet at the start (it stands before the reading), a notification of the phone (too loud).
- **We look for corrected texts by hand, once a week** ([regular tasks](../../Live_Working/regular_Tasks.md)), and not with a timer.
- **One small list of ours says what is current and what is wrong.** The app ships it, and a newer one can come from our address without a new app. The texts still come from their publisher. Dropped: only with a new app (too slow), and every phone asking each publisher (Tanzil gives no version in advance, and nobody would have looked at the new text).

## The list

Quran_Resources, `Code/Translations/app_list.txt`, written by `app_list.py` there (its header explains every line) from the download catalog and `Known_Mistakes/`. It holds no word of a translation. The build checks that it has every line of the catalog and ships it as `files/downloads/translations.txt`.

- **A mistake belongs to one version.** The notice is found by the version the text itself names, so it goes away with a corrected text and never stands at an ayah that was mended.
- **A mended entry stays in the list** as long as phones may hold that version. It also tells "26:50 to 26:75 are corrected."
- **A list never drops a text.** A phone can hold every translation the app ever listed. One that lacks a text is refused on the phone.
- **A new kind of mistake needs the app first**, because an older app refuses a kind it does not know and keeps the list it has.
- **The version of a text is read from the file on the phone**, never from our list, because a reader may hold an older one: Tanzil writes a date at the end, QuranEnc a number at the beginning (`TranslationVersion`).
- **The shape of the list has a number, which is part of its address** (`TranslationListFiles`). It is 2 since 0.17.0: an app before that would take a text of QuranEnc for a file of Tanzil. No list of shape 1 was ever published.
- **A newer list** is looked for at most once a day (`TranslationListUpdate`) and used from the next start, because the center cannot swap a pack it holds.

## In the app

| Part | Where |
| --- | --- |
| The list and the newer one on the phone | `core/translations/list/` |
| A mistake, where it stands and our words for it | `core/translations/mistakes/` |
| The line at the ayah (`MistakeNotice`) | `core/design/components/text/` |
| What opens behind "Why?" | `feature/reader/ayah/notice/` |
| The page "Known mistakes" | `feature/settings/about/mistakes/` |
| What has a newer version, of whatever kind | `core/updates/`, for translations `core/translations/updates/` |
| The place for updates | `feature/downloads/updates/` |
| The card in the reader and what it follows | `feature/reader/correction/` |
| Which offers the reader closed (`ClosedUpdates`) | `core/updates/` |

- The notice also stands in the comparison, at a search result, at a found ayah and in the player, and goes with a copied text and a shared picture.
- **A held older version** counts as here although our list names another size (`PackFile.olderStays`): the size in its receipt decides. Without this a new list would take the text away from the reader who has it.
- **A new kind** (a recitation, a font) brings an `UpdateSource` and joins the list in `AppViewModel`; the page does not change. What the app keeps current by itself and without a choice, the faces of the reciters and the times of the adhan words, does not wait there.

## When a publisher has a corrected text

1. See that there is one: Quran_Resources, `Code/Translations/newer_versions.py`, once a week by hand ([regular tasks](../../Live_Working/regular_Tasks.md)). It asks QuranEnc for its versions, and Tanzil for the date on the small change page of every text (all 115 agreed with the dates inside the files on 2026-12-24), so no whole text is fetched only to look.
2. Fetch it and run `known_mistakes.py check` in Quran_Resources: which mistakes are gone, and is anything new wrong?
3. Run `download_catalog.py`, then `app_list.py`.
4. The next app ships the list. Publishing it at our address, so that phones learn of it sooner, needs the owner's word (the `hosting` skill).
