# First run: Arabic (Quran) and the fonts arrive after install

*The app ships small and shows the home view at once. Arabic (Quran), the Arabic fonts and a default translation come as downloads that the app starts by itself on the first start, with a visible loader. This folder holds the decisions, how the first start works and what is still to build.*

For new assets, follow [the app size requirement (Q7)](../Descr/Features/design_And_Quality.md). It also covers assets we make ourselves.

## Decided by the owner (2026-11-01)

- **Everything from another provider is downloaded**: Arabic (Quran), the Arabic fonts "and co". The reason: "we keep the initial app small", "no need to bloat the apk". The shipped texts, translations and Arabic fonts (about 10 MB of the 21 shipped files) leave the app; what stays is what we made or what the first frame cannot do without.
- **The home view comes first.** The reading pack is checked at start; if it is missing, the app installs it in the background and shows a calm progress bar at the bottom of the home view.
- **We cannot tell whether Tanzil changes anything, so we pretend it may change anything.** No pin, no hash, no "same as last time". The app downloads the content, checks it for sanity (structure and metadata), and only then adds it ([the evidence](../Investigation/Downloads/tanzil_Text_Evidence.md)).
- **The loader says what it does, in three steps:** downloaded, final checks, inclusion.
- **The app keeps the code, not the content.** Each item that arrives after install either is hosted by us or is reached through a link we already hold. Which one is decided in Quran_Resources, never here; the app reads one catalog entry per item and the generic installer does the rest.

## Pages

- [How the app starts](first_Run_Plan.md): what ships and what downloads, the first start, the network and failure rules, what happens after the first run, and the options that were weighed and dropped. Read it before touching the loading, the Quran model or the text files.
- [The reading pack](reading_Pack.md): the one pack that carries Arabic (Quran): where its addresses come from, why its size is only a hint, the final checks, how the app starts with it and asks for it, and what was weighed and dropped. Read it before touching the pack, its checks or the start of the app.
- [The loader](loader.md): the bar at the foot of the page with its three steps, a stop and its one action, what the pages that need the text say meanwhile, and what was weighed and dropped. Read it before touching the bar, its words or the way the state of the install is shown.
- [The model split](model_Split.md): the tables and the text as two parts of the app state, who needs which, the gate that draws a screen from the text, what was weighed and dropped, and the rule for new code. Read it before adding a screen that shows the Quran text.
- [Decided and still open](first_Run_Gaps.md): the six small questions that were answered, and what is still unknown or unproven (Tanzil's load and terms, restore and low storage on a device, the Indo-Pak source, the hosting of the King Fahd fonts), each with what to do.

## Still to build

| Block | What it is | Needs first |
| --- | --- | --- |
| FR5 | Arabic fonts as downloads: host the two OFL/unchanged families ourselves, hashed, and load them from memory like the optional Latin fonts | the reading pack |
| FR7 | Take out the shipped text, the in-app text check against build hashes, `checksums.txt` and the build's text checks; move the files to the provider copies; ask for the default translation `en.sahih` with the reading pack (the other three translations that ship today become ordinary downloads); update [the pages that change](first_Run_Gaps.md#pages-that-change-with-fr7) | FR5, FR8 |
| FR8 | The Indo-Pak texts and their fonts (King Fahd, and QuranWBW, which has no link we hold and may be hosted by us only if they say so) as packs of their own, from the link Quran_Resources holds (the app keeps the code and one catalog entry; the Indo-Pak text then leaves `Quran` too and becomes a state of its own) | FR5 |

The folder home of the bundled text, translations and Arabic fonts is decided by FR7, since they leave the assets folder for the provider copies.

## Where this touches other pages

- Quran_Resources (`Project_Manag/Docs/Decisions/hash_Policy.md`) decides which files get hashes. Hosting (`Project_Manag/Docs/Architecture/file_Verification.md`) explains verification. See [the app checks](../Setup/asset_Hosting.md#where-the-app-gets-the-expected-bytes) for the installer.
- The text rule: [Quran text boundary](../Decisions/quran_Text_Boundary.md). It names the build as the place where the text is verified; FR7 changes that sentence to the install check.
- The downloads: [Downloads decision](../Decisions/downloads.md) and [how it is built](../Architecture/downloads.md). The installer has the stages fetch, check, process and place, and a marker written last.
- The words of every sentence about the Quran: [honoring the words of Ar-Rahman](../Brand/honoring_The_Quran.md).
