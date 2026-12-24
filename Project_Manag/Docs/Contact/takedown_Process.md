# Contact: the take-down process

What happens after a letter arrives at the support address: the steps, what each kind of material needs, what already exists and what is still missing. Read it when a letter about a picture, a recording, a text or a credit has come, and before you change how the app or the hosting holds a file. The reasons for this shape (a calm, quick answer instead of a dispute, and no prompt next to a credit) are in the [contact plan](contact_Plan.md), part 6. Facts below were checked on 2026-10-30; a line marked **Gap** is not known or not built, and nothing may promise it before it is.

## The steps

1. **Read and answer by hand.** The letter lands in the owner's mailbox (the address is on the [linker](linker_Contact.md)). The answer is short and in the natural voice: thanks for writing, what we do, and when it takes effect. A person is thanked plainly; the du'a goes only to an Islamic institution ([Thanks and du'a](../Brand/thanks_And_Dua.md)). No automatic reply: the app sends nothing and runs no server for this.
2. **Look at what is asked.** A correction of a credit, a removal, or both. Is the sender the named maker or rights holder (the name on the credit page, the page it came from, the domain of their address)? A doubt does not stop step 3 for something we can put back; it only shapes the answer.
3. **Take it out first when the request is credible and the item can be replaced** (a photograph, a recording, a font or a notice), then verify and talk. The owner decided this on 2026-10-30 (below). A Creative Commons licence cannot be taken back, and we do not hold anyone to it: the owner already decided that a reciter who asks gets his picture removed (reciter pictures (Quran_Resources, `Project_Manag/Docs/Internal/Categories/Reciter_Pictures/linker_Reciter_Pictures.md`), "What using them asks of us"); this extends the same calm to a photographer.
4. **File it.** The letter and the answer stay in the mailbox and are never copied into git, the register (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`) gets what was decided in our own words, and the item is marked so it is not adopted again by accident.
5. **Tell the sender what was done and when it is effective**, as the table says.

A letter that says the **Quran text** has a mistake is not a take-down: the text is shown exactly as imported from its verified source and is never edited by us ([Quran text boundary](../Decisions/quran_Text_Boundary.md)). The owner checks the claim against the source, tells the sender what the source says, and tells the source if it is the source that is wrong.

## By kind of material

How a file reaches a phone decides how it is taken out: from our own file service, from inside the app, or from the provider's own address. The file names below are in Quran_Resources, `Code/` (`gallery_selection.json` is `Reciters/Pictures/gallery_selection.json`, `primary.py` is `Reciters/Pictures/primary.py`, `font_selection.json` is `Fonts/selection.json`), except `publish.py`, which is Quran_Resources's (`Code/Publication/publish.py`).

| Kind | How it reaches the phone | To take it out | Effective | Gap |
| --- | --- | --- | --- | --- |
| Reciter photograph, optional | Our file service, an explicit download | Take the row out of `gallery_selection.json`, make the publication again with `publish.py`, cut a release of [Quran_Resources](../Setup/internal_Repo_Paths.md) without the object. The credit page is built from the same catalogue, so it goes with the row | Downloads stop with the release. A phone that already has the file keeps it (see the gap below) | Retention and backups of released objects (hosting gate, below) |
| Reciter portrait that ships in the app (five) | Inside the app | Delete the reciter in `PICTURES` of `primary.py`, run `make`, take the lines out of `QuranAssetImports`; the build says which is missing | The next app release | A release is the only way; none can be reached sooner |
| Adhan recording | Our file service | Take it out of `Adhan/selection.json`, make the publication again, cut a release | As the photograph | As the photograph |
| Optional font or notice | Our file service | Take it out of `font_selection.json`, make the publication again, cut a release | As the photograph | As the photograph |
| Recitation | The reader's phone downloads each file from the provider's own address; we host nothing | Take the reciter or the files out of `Reciters/Catalogue/selection.json` in the next release. If the provider deletes the file, the download fails and says so | Next app release; at once for the reader if the provider removes the file | **Gap:** what the reader sees when a provider has removed a file we still list is the ordinary failure state, not a message that explains it |
| Translation or other text from a source | The reader's phone downloads from the source shown before the download | As the recitation | As the recitation | As the recitation |
| A credit line (a name, a licence, a link) | Built from the catalogues | Correct the catalogue row; the credit page and the draft pages follow, a missing credit stays a hard error | The next app release | None |

Everything that ships inside the app waits for an app release. That is why the plan puts the carefulness first: what is not in the app cannot be asked to leave it.

## What is not built or not known

- **Gap: phones that already hold the file.** A search of `core/download/install` on 2026-10-30 found nothing that looks at a downloaded file whose pack has left the catalogue, so such a file stays on the phone, takes its space and no longer appears in the hub, where the reader could have removed it. A removal that must also reach phones needs a rule, for example a sweep at start that removes receipts and files of packs that are no longer listed. Not built; the owner decides, because deleting files the reader chose to get is a decision. The rule must be tested before it exists, since a wrong sweep would delete good files.
- **Gap: retention against removal.** The hosting repository keeps released objects immutable and has an open gate "immutable retention and backups". A take-down must be able to remove an object from the active release, from older releases on the server and from backups, or the old bytes stay downloadable at their old path. This is a hosting fact: it is written as a launch gate in [Quran_Resources open work](../Setup/internal_Repo_Paths.md) (the `Project_Manag/Live_Working/open_Issues.md` there), and nothing here repeats it.
- **Not decided: an answer time.** The app promises none. If the owner wants one, the Contact page can say it, and it must be a time he can keep.
- **Not decided: the public credits and licence page.** A website page that names the same sources and takes the same address is also a gate of the hosting repository; it reads the address from the same place as the app.

## Decided by the owner (2026-10-30, "i like your recommendations")

1. **Take out first on a credible request:** yes, for what we host or bundle and can put back. This is step 3 above.
2. **Finish and send the provider letters before the public launch:** yes, or drop a letter on purpose. Which are sent: letters (Quran_Resources, `Project_Manag/Docs/External/Communication/linker_Communication.md`).
3. **Say how we choose, in two sentences on the credits hub:** yes, in the owner's words, with a test that the claim holds.
4. **A promised answer time:** no.
5. **The address in the store listing, the website and the README** when each exists: yes, the same one, from the same place.

What is still to do before the launch is noted once in [open issues](../../Live_Working/open_Issues.md#before-the-public-launch).
