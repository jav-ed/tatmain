# Downloads: the Quran text from Tanzil, what can be known and what a check can catch

*The question: the app downloads the Quran text from tanzil.net on the first start and holds no hash for it ([the plan](../../First_Run/first_Run_Plan.md)). What can the app learn about a change at the source, and what can a check on the phone catch? Measured on the held copies and with `curl` on 2026-11-01; the verdict is at the end.*

## What the endpoint tells

- The text endpoint makes the file when it is asked for: it gzips on request, sends no `ETag` and no `Last-Modified`, and says `cache-control: private`. So the app cannot ask whether the text changed, and the gzip answer has no length.
- `quran-data.xml` (the surah, juz and page tables) is static: 77,234 bytes, `Last-Modified` 2010. It ships with the app.
- Tanzil does not answer byte ranges ([transfer options](transfer_Options.md)), so a cut file is fetched whole. The app asks for no content encoding today (no Ktor `ContentEncoding` in the source). If one is ever added for a provider that does answer ranges, a resumed part must ask for the identity encoding: a resume that mixes a gzip body and a plain one corrupts the file.

## What a content check can catch

A check that finds a changed letter needs a second copy to compare with, and the three editions we hold are not a second copy of one text. On the held files the word count of an ayah differs between the Uthmani and the clean edition in 2,708 of 6,236 ayahs (Uthmani against simple in 363), and a rough letter-level fold of Uthmani against clean differs in 3,777, because the editions spell words differently (for example which long vowels are written). That was a quick Python measure, not the app's own fold.

The line that can be held is the shape: 6,236 lines `sura|aya|text`, 114 surahs, the per-surah counts of the shipped tables, ayah numbers 1 to n in order, and the 28-line notice of Tanzil at the end. All three editions pass it ([the final checks](../../First_Run/reading_Pack.md#the-final-checks)). What it cannot catch is a changed letter that keeps the structure intact.

## The address and the terms

The download address carries `agree=true`, which Tanzil reads as accepting its Terms of Use. The app keeps what the terms ask for (the text unchanged, the notice, the credit and the link; `License.kt`), but nobody agreed by hand. The licence itself is read: any app may use the text if Tanzil is named and linked and the notice is kept. Not known: the capacity of tanzil.net, its terms for an app that fetches on every install, and an outage plan. The translation downloads already use the same host.

## Verdict

- No pin, no hash and no cross-edition content rule for what Tanzil sends. The structural checks are the line, and the price (a changed letter with intact structure passes) was accepted by the owner on 2026-11-01.
- The single door and `agree=true` go to Tanzil in the owner's letter ([open gaps](../../First_Run/first_Run_Gaps.md)). Until Tanzil answers, a stop shows a plain card with a retry, and the app has no copy of ours to fall back to.
