# Decision: what each of the three repos owns

**Status (2026-11-01): the four steps are done. The provider copies are in `04_Quran_Provider_Copies` and the readers look in both folders (step 2). Quran_Assets is a git repo with its own docs, records, lists and scripts (step 3). The publication writer, the local server and the test publication are in Quran_Hosting, `Code/Publication/` (step 4). The owner narrowed what is hashed to what we host or make ourselves, so the Quran texts and the four translations in the app lose their hash too (`Project_Manag/Docs/Decisions/hash_Policy.md` in Quran_Assets; the sentences below that count the in-app texts as hashed are out of date).** The owner described the picture: the assets repo (`02_Quran_Assets`) is there to hold the assets, the hosting repo (`03_Quran_Hosting`) is there to hold the code that makes the hosting workable, and asked whether the separation was not clear or the wrong approach. What is hashed is already settled: the local copy (Quran_Assets, `Project_Manag/Docs/Descr/what_We_Hold.md`).

## The answer in short

The split into three jobs is right. It was never carried through, and "assets" meant two things.

- **Two kinds of files shared one folder.** `Quran_Assets` holds what we provide (98 files, 189 MB) and what other providers serve (50,238 files, 8.9 GB, 98% of the folder: the recitations, the 111 translations that readers download from tanzil.net, and 11 files held for study). Every tool treated them alike: one hash rule, one manifest, a store planned for all of it.
- **The assets repo had no knowledge of its own.** Where a file came from and its hash (the manifests), its licence (the provider pages and the permission register) and the scripts that fetch and check it are all in Quran_Code. `Quran_Assets` was bytes only: no git, no list of what is in it, no README until 2026-11-01.
- **Hosting code was in two places.** Quran_Code held a first local server, local TLS, a synthetic test publication and the publication writer, all from 2026-10-25, before the hosting repo existed. The boundary written on 2026-10-26 kept the publication producer in Quran_Code on purpose ([Asset delivery](asset_Delivery.md)); the owner's picture says it belongs in the hosting repo, and it is there now.

## Where each job lives

| Job | The owner's picture | Today |
| --- | --- | --- |
| The files we provide | Quran_Assets | Quran_Assets (the providers' files have left it) |
| What other providers serve: the recitations, the translations readers download, files held for study | not an asset of ours, a working copy | `04_Quran_Provider_Copies/` |
| What each file is: source, hash, licence | Quran_Assets | Quran_Assets: `Manifest/`, the provider pages, the permission register |
| Fetch and check scripts, the sync tool | Quran_Assets | Quran_Assets: `Code/` |
| Which files may be hosted: the reviewed selections (fonts, adhan voices, gallery portraits) | Quran_Hosting | Quran_Assets: `Code/Fonts/`, `Code/Adhan/`, `Code/Reciters/Pictures/` (facts about the media, so they stay with it) |
| The publication writer, the local server, the test publication | Quran_Hosting | Quran_Hosting: `Code/Publication/` |
| Server, releases, transfer to g12, preview checks | Quran_Hosting | Quran_Hosting |
| The app, its catalogs of addresses, the build checks | Quran_Code | Quran_Code |

The rows in the middle were where the picture and the folders disagreed. They follow from the owner's words: an assets repo with no facts about its assets is only a disk folder.

## Options

| Option | For | Against | Verdict |
| --- | --- | --- | --- |
| 1. Finish the split | Each repo has one job. "Hashed" becomes true of a whole repo, so nobody has to read a table to know. A fresh agent reads one repo and knows what it holds. The providers' recitations sit outside the folder Quran_Hosting could ever point at, so publishing other people's recordings by accident becomes impossible by construction. | Many files change in three repos and the build: 35 code files name `assets_manifest.json`, 10 name `audio_manifest.json`, 34 build a path under `Audio/`. Docs move with their code. Other sessions edit the same files today. | **recommended, in steps** |
| 2. Keep the places, only name things | No risk. It is what the README and the table of 2026-11-01 did. | The facts about the assets stay in the code repo and the hosting tools stay split. The blur returns with the next new kind of file. | not enough alone |
| 3. Fold the assets into Quran_Code and keep a folder for the bytes | Fewer repos. | It is today's state with a new name, and it contradicts the picture of an assets repo. | not recommended |

## The steps of option 1

Each step is a task of its own, ends where the owner can look, and leaves the build working.

1. **Name it (done, 2026-11-01).** README in the assets folder, the table in the local copy (Quran_Assets, `Project_Manag/Docs/Descr/inventory.md`), this page.
2. **Take what other providers serve out of Quran_Assets, and stop hashing it (done).** `Audio/`, the 111 translations that readers download and the 11 files held for study move to a folder of their own that is not a repo and not hashed (name to be chosen, for example `04_Quran_Provider_Copies`). The four translations in the app stay. The same readers change for the decision of 2026-11-01 that the app no longer checks these downloads by hash ([Downloads for the reader](downloads.md)), so the two belong together. Afterwards everything in Quran_Assets is ours and hashed, and the sync tool needs no list of folders: it takes the whole folder.
3. **Make Quran_Assets a repo that knows its assets (done).** Git tracks the README, the manifest tree (about 31 small files), the source and licence of each file, the fetch and check scripts and the sync tool. The bytes stay outside git, as the owner wants; whether 366 MB may go into git directly is a separate question. The provider pages and the permission register move with the scripts. The build reads the manifest from the sibling repo, as it already reads the files.
4. **Move the publication writer into Quran_Hosting (done).** `publication.py`, `publish.py`, the local server with its local TLS and the test publication are in Quran_Hosting, `Code/Publication/`. They read the records and the three reviewed selections from Quran_Assets, where the selections stay because they are facts about the media. Quran_Code keeps the app's own catalogs, the build checks that compare them with the manifest, and its own checks of a download against a local publication (`Code/Development/Downloads/`).

Cross-repo references use the shortcut names of [internal repo paths](../Setup/internal_Repo_Paths.md), never `../` paths.

## Where the files of other providers go (step 2)

The owner asked for at least three options, weighed with the `file-tree-optimization` rules: ownership first, then the consumers, the dependency direction and the lifecycle.

**What the evidence says.** The consumers are development scripts, tests and the offscreen desktop run (fetch, verify, catalog, install to the phone, timing and cross-checks); the app at runtime and Quran_Hosting read none of these files. The lifecycle is its own: kept, never edited, never published, re-fetchable (the recitations in about two hours), and the owner may delete it any time. One contract binds the layout: the relative path `Audio/<provider folder>/<SSSAAA>.mp3` is the same in `audio_manifest.json`, in the catalogs and in the installer's folder on the phone, so it must not change. The assets are found through a build property whose default is a sibling folder of the repos (`quran.assets.dir`). All three repos and the files are on one disk, so a move inside it is a rename and copies nothing.

| Option | For | Against | Verdict |
| --- | --- | --- | --- |
| 1. A sibling folder next to the three repos, layout unchanged: `04_Quran_Provider_Copies/` | Who owns the files is visible by location: not the assets repo, not the code, not the hosting. Same disk, so the move is instant. The relative paths stay, so catalogs, manifests and the phone's layout need no new keys. Same default-by-sibling pattern as the assets. | A fourth entry beside three repos can look like a fourth repo. The README and the word "copies" say it is not. Scripts get a second root. | **chosen** |
| 2. The same sibling, regrouped by provider (`Islamic_Network/`, `MP3Quran/`, `Tanzil/`, `QUL/`) | The folder says whose files they are, like the provider pages and the credits. | Every relative path changes, in the manifests, the catalogs and the phone's layout. `Audio/AlQuranCloud/` already names the provider one level down, so the gain is small. Option 1 does not block it later. | later, if wanted |
| 3. A subfolder inside Quran_Assets (`Quran_Assets/Provider_Copies/`) | Nothing new at the top level. | The assets repo would still hold 98% what is not ours: the exact blur that caused the question. Step 3 would have to ignore 8.9 GB inside the repo, and "serve the assets folder" or a backup of it would include other people's recordings. | dropped |
| 4. `Scratch/` of the code repo | Already ignored by git. | Scratch is disposable by rule and has a cleaner. A two-hour download should not sit where it is cleaned. The wrong lifecycle. | dropped |
| 5. The user cache (`~/.cache/quran/`) | The standard place for re-fetchable files, in no repo. | Hidden from the owner, tied to one home folder, cleaned by cache cleaners, and no sibling default on another machine. | dropped |

```text
Before                                      After
02_Quran/                                   02_Quran/
├── 01_Quran_Code/                          ├── 01_Quran_Code/
├── 02_Quran_Assets/        98 + 50,238     ├── 02_Quran_Assets/               98 files, all ours, all hashed
│   ├── Audio/              files           │   ├── Audio/  Duas/  Fonts/  Images/  Video/
│   ├── Translations/Tanzil/ (115)          │   ├── Text/{KFGQPC,Tanzil}/      (the shipped texts)
│   ├── Text/{KFGQPC,QUL,Tanzil}/           │   └── Translations/Tanzil/       (the 4 in the app)
│   ├── Fonts/{...,QUL,DigitalKhatt}/       ├── 03_Quran_Hosting/
│   └── Adhan/  Duas/  Images/  Models/     └── 04_Quran_Provider_Copies/      50,238 files, not hashed, not a repo
└── 03_Quran_Hosting/                           ├── README.md
                                                ├── Audio/{AlQuranCloud,MP3Quran}/
                                                ├── Translations/Tanzil/       (the 111 readers download)
                                                ├── Text/{QUL,Tanzil}/         (6 files held for study)
                                                └── Fonts/{QUL,DigitalKhatt}/  (5 files held for study)
```

The inside keeps the layout it has, so every key stays the same. A new provider copy gets a folder there; a file that starts to ship in the app or to be hosted moves into Quran_Assets and is hashed. The name is a proposal; renaming it is one folder and one property. The new property is `quran.providerCopies.dir`, with the sibling as its default.

## What stays true whatever is chosen

- The Quran text is never changed, and every file we provide is hashed, so a change is seen ([Quran text boundary](quran_Text_Boundary.md)).
- A file in the app, hosted by us, or existing only here has its hash in a list that the build or the app compares. A file that another provider serves to the reader has none. The one hash of someone else's file is that of an original that one of our files is made from.
- Nothing that other providers serve is hosted, mirrored or published by us.
