# Investigation: where the reader's own data is stored

**Date 2026-10-10.** The question from [Local database](../Decisions/local_Database.md): the first features that need real storage are next (collections P2, notes P4, highlights P5, reading goals P6, backup P10). Which storage should they use, and when does a SQL database come in? All numbers below were read on 2026-10-10 from GitHub (`gh`), Google's Maven metadata and the release notes, not from memory. Verdict at the end. The standing rule for adding any library is the checklist in [UI helpers](../Decisions/ui_Helpers.md) (both platforms, judgeable here, alive, licence, cost, testable), reused here because the same constraints apply.

**Decided 2026-10-10 (owner): SQLDelight now.** The owner's rule: what we know we need later we start with right away. So the recommendation of typed documents as a first step below was not taken, and the lean towards SQLDelight became the decision. How it is built and why: [Local database](../Decisions/local_Database.md). The page below stays as the evidence.

## What has to be stored, and how much

| Feature | Records | Size at the most |
| --- | --- | --- |
| P5 highlights | one colour per ayah | 6,236 ayahs, about 200 KB as JSON |
| P4 notes | text per ayah, searchable | a few thousand notes of a few hundred bytes, under 1 MB |
| P2 collections and tags | names, and which ayahs sit in which (an ayah may be in several) | a few hundred rows |
| P6 reading goals | one goal and the days read | tiny |
| P10 backup and restore | all of the above and the settings in one file | the sum |

The data is small enough to sit in memory whole. Nothing here needs an index to be fast. What a database would add is queries ("all notes containing this word"), merging two copies (P11 sync) and growth to data that is large (word by word S5, grammar S6, tafsir S8, the downloads table A6). The first group is the reason to decide now, the second group is the reason a database comes later.

## The options

### 1. Typed documents in DataStore (kotlinx-serialization JSON)

- **What it is:** the DataStore we already use for the settings, but with its typed form: one serializable Kotlin class per kind of data (notes, highlights, collections) written as one JSON document, atomically, with a `Flow` to read it. `datastore-core-okio` is already in our build (Gradle resolved it for iOS and the JVM as a part of `datastore-preferences-core 1.2.1`), and `kotlinx-serialization-json 1.11.0` is already a dependency.
- **Pros:** no new library, no new Gradle plugin, no code generation, no native SQLite on iOS (which we cannot build or watch from this machine). Atomic write, one writer, corruption-safe (it writes a temporary file and renames). The backup file for P10 is the document itself. Tests run on the desktop target like every other test. A schema change is a version number in the document and a Kotlin function.
- **Cons:** no queries, so filtering and searching happen in Kotlin over the whole list (milliseconds at this size). Every change rewrites the whole document (200 KB to 1 MB, so notes typing must be saved after a pause, like the settings already are). Several processes cannot share the file (we have one). Merging two copies is ours to write, so P11 sync would be written from nothing. Not made for data in the hundreds of thousands of rows.
- **State:** `androidx.datastore` 1.2.1 stable is in use. The latest on Maven is `1.3.0-alpha11` (not used, we stay on stable).

### 2. SQLDelight

- **What it is:** SQL first. The tables and queries are written in `.sq` files and a Gradle plugin generates the typed Kotlin API. Drivers: Android (system SQLite), iOS (a native driver built on Touchlab's SQLiter) and the JVM.
- **Pros:** Apache-2.0, alive (release `2.4.1` on 2026-10-06, `2.4.0` on 2026-09-18, pushes this week, 6.9k stars). Migrations are checked at build time. SQL is plain and portable (the SQLite dialect knows `STRICT` tables and newer aggregate functions since 2.4.0). Compatibility with our toolchain is named in its changelog: the new Android Gradle Plugin 9 DSL ("full compatibility", 2.3.2, 2026-03-16) and AGP's built-in Kotlin (fix #6139). No annotation processor: only its own Gradle plugin, so no KSP.
- **Cons:** 371 open issues, among them an unresolved iOS crash in the native driver's pool lock (#6155, seen on 2.1.0 by one team in Crashlytics, no answer yet). That is the kind of thing we cannot reproduce here, because iOS cannot be built on this machine. A second language (SQL) and generated code in the repo's build. The native SQLite on iOS is the system one, so the version of SQLite is whatever the phone has, which matters for newer SQL features.
- **State:** `sqldelight/sqldelight` `2.4.1`, minimum Gradle 8.2.1 (we run Gradle 9.7.1).

### 3. Room (Kotlin Multiplatform)

- **What it is:** Google's annotation-based database layer, now on Android, iOS and the JVM. Entities and DAOs are Kotlin classes, KSP generates the code.
- **Pros:** Apache-2.0, backed by Google (`2.8.5` on 2026-09-09, with a fix made that month). Same API on all targets, and it can run on one bundled SQLite (`androidx.sqlite:sqlite-bundled`), so the SQLite is the same on every platform. Familiar to Android developers, a lot of documentation.
- **Cons:** needs KSP (`2.3.12`, 2026-09-09) per target and the Room Gradle plugin (its minimum AGP is 8.4, we have 9.3.3, fine). KSP with AGP 9's built-in Kotlin still shows friction: google/ksp#3053 (Room with `@Parcelize` fails under built-in Kotlin, still failing on 2.3.10, last updated 2026-07-20). We do not use `@Parcelize`, but it shows the combination is not yet smooth. The bundled SQLite, if used, adds a native library to the app on iOS and the desktop. Minimum Android SDK 23 (we are on 24, fine). `androidx.sqlite` is at `2.7.1` stable and `2.8.0-alpha01`, Room still depends on `2.6.2`.
- **State:** `androidx.room:room-*:2.8.5`.

### 4. Plain `androidx.sqlite` without Room or SQLDelight

- **What it is:** the small driver interface Room itself sits on, used directly with hand-written SQL.
- **Pros:** the smallest library of the three SQL ways, no code generation, no annotation processor.
- **Cons:** every mapping from rows to our classes and every migration is hand-written, which is the work SQLDelight and Room exist to remove. It would still need a driver on iOS.

### 5. Not taken

- **Realm Kotlin:** MongoDB announced the deprecation of Atlas Device Sync and the Realm SDKs in September 2024. The last push to the repo is 2025-10-31 and it has no release listed as latest. Out.
- **Exposed (JetBrains):** JVM only (no iOS), `1.5.1`. Out for an app that ships on iOS.
- **SurrealDB (the owner asked, 2026-10-10):** cannot run inside our app. Its [embedding page](https://surrealdb.com/docs/surrealdb/embedding) names five languages with a real embedded mode (.NET, Go, JavaScript, Python, Rust) and says that the Swift and Kotlin SDKs, which cover iOS and Android apps, connect to a SurrealDB server over HTTP or WebSocket and do not run a database inside the app. The [Kotlin SDK](https://surrealdb.com/docs/reference/kotlin) is `0.1.0-SNAPSHOT`, not on Maven Central, and leaves embedded databases out on purpose; the Java SDK has an embedded mode through JNI, which is no help on iOS. Using it would mean a SurrealDB server somewhere that every phone talks to: an internet permission, an account and a server to run, which is the sync decision of item 12(c) of Needs from the owner (Quran_Resources, `Project_Manag/Live_Working/needs_Owner.md`) and not a place to keep notes offline. The engine itself is under the Business Source License 1.1 (embedding it in an app is allowed, it turns Apache 2.0 four years after each release), the SDKs under Apache 2.0 or MIT ([license page](https://surrealdb.com/license)). GitHub says the same (checked with `gh` on 2026-10-10): the one issue about it, [surrealdb/surrealdb#1714](https://github.com/surrealdb/surrealdb/issues/1714) "Support for iOS and Android", is open since 2023-03 and was turned into a discussion. Its only answer is a reader's note that a Rust app on Android can open a SurrealKV store in its own files folder (tried on Android only, not official, no Kotlin or Swift in it), and its own request names SQLite as the alternative. The Kotlin SDK repo ([surrealdb/surrealdb.kotlin](https://github.com/surrealdb/surrealdb.kotlin), Apache 2.0, last push 2026-09-07) has no issue about an embedded mode. It could come back as the server side of sync (P11) if the owner ever chooses to run a server, and the backup text would still be what moves the data between the phone and that server.
- **klibs.io for more candidates:** its API answers 401 without a key, so its list could not be read from this machine. The three real KMP SQL candidates above are the ones the documentation of Kotlin Multiplatform names.

## Comparison in one table

| | Typed DataStore | SQLDelight 2.4.1 | Room 2.8.5 |
| --- | --- | --- | --- |
| New dependencies | none | plugin, runtime, 3 drivers | KSP, plugin, runtime, bundled SQLite |
| Native SQLite on iOS | none | system SQLite through SQLiter | bundled (or the system one), shipped in the app |
| Judgeable here without a Mac | yes, all in Kotlin | the iOS driver part is not | the iOS driver part is not |
| Queries, indexes, full text | no | yes | yes |
| Migrations | a version number and a function | build-time checked | exported schemas, checked |
| Open risk found | none | iOS pool crash #6155 | KSP with AGP 9 #3053 |
| Backup (P10) | the file itself | export to JSON ourselves | export to JSON ourselves |
| Sync (P11) | to write from nothing | to write on top of rows | to write on top of rows |

## Verdict (a recommendation, the owner decides)

- **Now, for the personal data (P2, P4, P5, P6, P10): typed DataStore documents.** The data is small, nothing is queried at a scale that needs an index, nothing in it needs native code on iOS, and everything can be tested and trusted from this machine. Its backup is a file. Writing the documents behind one small interface per kind of data (notes, highlights, collections) keeps the way open: the day a database is wanted, one implementation is swapped and the data is imported once.
- **A SQL database comes with the first feature that needs it for real:** the downloads state (A6, A7), the word-by-word and tafsir data (S5, S8, derived data too big to read at every launch), search over notes with full text, or sync (P11). When that day comes, the lean is **SQLDelight**: no KSP, its AGP 9 compatibility is in its changelog, and migrations are checked at build time. That lean is re-checked then against the live issues of both, with an iOS check item, because the state changes every month.
- **Backup and the rest, a recommendation:** keep the phone's own backup for the small settings file but leave the audio out and correct the privacy page (option 1), build the reader's own backup file as the real P10 (option 2, starting with option 3 if the file dialogs are not ready), give every record an id, a time of change and a deleted mark from the first version, and leave sync (option 5) for a time when the owner decides that the app may ever reach the internet. The downloads state stays in the folder, the large read-only study data (S5 to S8) is where SQL comes in, as a file the reader never writes.
- **What would change this verdict now:** a note count in the tens of thousands, a need for search inside notes in the first version of P4, or the owner's wish for sync (P11) early. Any of the three moves the database up.

## Backup, restore and sync (P10, P11)

Added 2026-10-10 after the owner asked for the options for backup and for everything around it. The facts about the platforms were read from their own pages that day (links in the text), the three marked "not checked" are from memory and have to be read before anyone builds on them.

### What happens today, without any work: the phone's own backup

- **Android Auto Backup is on.** `androidApp/src/main/AndroidManifest.xml` has `android:allowBackup="true"` and there is no backup rules file. The settings file (`filesDir/reading.preferences_pb`: settings, last place, history of places, saved ayahs, recent searches) goes to a private, end-to-end encrypted backup in the reader's Google Drive when the phone's backup is on (roughly once a night on Wi-Fi), and comes back when the app is installed again on a phone of the same Google account ([Android: Auto Backup](https://developer.android.com/identity/data/autobackup)). So a reader who loses their phone already gets their saved ayahs back, without any feature of ours.
- **Two things about it are wrong for us today.** First, the limit is 25 MB per app and the default scope includes `getExternalFilesDir()`, where the audio lives on Android (`Android/data/com.example.quran/files/Audio`): once a reciter is on the phone the backup is over its quota, and then no backup is made at all, silently. It needs a rules file that leaves the audio out (`dataExtractionRules` for Android 12 and up and `fullBackupContent` for 11 and lower). Second, the privacy page says that the one way something leaves the phone is a text the reader hands to another app, and that is not exactly true while Auto Backup is on: the system uploads the settings file to the reader's Google account. Either the page says so, or the backup is switched off. Both are small, neither is done yet, the choice is the owner's.
- **iOS has the same in its own way.** The iCloud device backup takes the app's data by default, including everything in `Documents` (our iOS settings file is `Documents/reading.preferences_pb`, the audio folder `Documents/Audio` is in the same place). Apple asks that downloaded files the reader can fetch again are marked as excluded from backup ([Apple: iCloud Backup](https://developer.apple.com/documentation/foundation/optimizing-your-app-s-data-for-icloud-backup)). The iOS part is not written yet and cannot be tried on this machine.
- **Limits of the phone's own backup:** it only restores on the same platform, apart from a one-time Android to iOS transfer when switching phones that Android 16 QPR2 adds to the same rules file; the reader cannot see it, choose from it, merge two copies or keep a copy of their own; and a reader who never turned backup on has nothing.

### The options for a backup of the reader's own

| Option | What the reader does | New platform code | Internet and account | Across Android and iOS | Notes |
| --- | --- | --- | --- | --- | --- |
| **1. Keep the phone's backup** | nothing | one rules file (Android), one flag (iOS) | none from us (the system does it) | no | zero effort, already running on Android. Needs the audio left out and the privacy page corrected. |
| **2. A backup file the reader saves** | "Back up" writes one file, "Restore" opens one | Android: the system's create and open document dialogs. iOS: the document picker. Both handed in to the app like `shareText` | none | yes, it is a plain file | the reader owns it and can keep it anywhere (Drive, iCloud, USB, e-mail). Manual, so it only helps a reader who remembers. This is P10 as the catalogue describes it. |
| **3. The same as text through the share sheet** | "Share my backup" sends the text to a notes app or mail, "Restore" pastes it | none on Android (`shareText` exists), the iOS share is written and not built | none | yes | the cheapest first step. Size is bounded by the system's limits for shared text and the clipboard (about a megabyte, not checked), enough for years of notes, awkward to restore. |
| **4. A folder the reader picks, written on every change** | picks a folder once (their Drive, iCloud Drive, Nextcloud app, a USB folder) | Android: folder access through the system. iOS: a security-scoped bookmark | none: their cloud app does the upload | yes | automatic like option 1 and the reader's own like option 2. Harder to get right on iOS, and a file shared by two phones needs a merge rule. Not checked in detail. |
| **5. The app talks to a cloud itself** | signs in once | the cloud's own library on each platform | needs the internet permission and an account | only with a service that has both | this is sync (P11). Google Drive's hidden app folder needs the `drive.appdata` scope and a Google sign-in ([Google Drive: application data folder](https://developers.google.com/workspace/drive/api/guides/appdata)) and is invisible to the reader. iCloud's key-value store holds at most 1 MB and 1,024 keys in total, is stored unencrypted on disk, and needs the App Store build and an entitlement ([Apple: key-value store](https://developer.apple.com/documentation/foundation/nsubiquitouskeyvaluestore)); it is iOS only. CloudKit is iOS only (not checked). A server of our own, WebDAV or Firebase work on both and bring an account, a cost and a promise to keep (not checked). |

Options 1 and 2 (or 3 as the first step of 2) fit the principles of the personal space page: local first, no sign-in, the reader's data is the reader's. Option 5 breaks a promise the app makes today (it cannot reach the internet at all, see the privacy page), so it is a decision of its own and has to include rewriting that page.

### What every option wants from the data from the start

Whatever the owner picks, each record of notes, highlights and collections carries a stable id, a time of last change and a deleted mark (a record that is taken out stays as a mark for a while). Costs nothing now, and it is what a restore that merges (option 2 onto a phone that has some data) and later a sync (option 5) need. A backup file also carries a format version, so an old file can be read by a newer app and the app can refuse a file from a newer one with a clear message.

## The other things that need storage, and what fits each

| Thing | Size | Fits | Why |
| --- | --- | --- | --- |
| Settings, last place, history of places, saved ayahs, recent searches | tiny | what it is now (DataStore preferences) | works, tested, and has its migrations. Moves into the typed documents only if a reason shows up. |
| P2 collections and tags, P4 notes, P5 highlights | under 1 MB | typed documents | see the verdict above |
| P6 reading goals | tiny | a typed document: the goal and the days read (a date and how many ayahs) | what counts as read is a product decision (the ayah was in view for a while? the reader pressed "done"?). A reminder needs notifications (permission and scheduling on both platforms), so a first version could leave the reminder out. |
| Search inside notes | in memory | a scan over the documents | thousands of short notes search in milliseconds. Full text only if notes ever reach tens of thousands. |
| Arabic and translation search (N4) | 6,236 ayahs per text | an index built in memory at launch from the imported files, or written next to them | no database needed. If the reader's own notes and many translations are searched together one day, a SQLite full-text index becomes worth its weight. |
| Downloads (A6, A7, SD3, SD4) | tens of files per reciter | the folder itself: a file is there and its size is right or it is not, a part file for a download that is not finished | what the player does today. A table only adds a second truth that can disagree with the folder. |
| Word by word (S5), roots and grammar (S6, S7), tafsir (S8) | 77,000 words with several fields, a commentary per ayah | a read-only file read by key: either our own per-surah files, or a ready-made SQLite file opened read-only | this is where a SQL database earns its place, as a file shipped or downloaded and never written by the reader. It does not touch the reader's own data. |
| Audio files | hundreds of MB | the device's files folder, left out of the phone's backup | see the backup section |
| Image cards (P9) | a picture per share | the cache folder, deleted by the system | needs a file share hook on both platforms (the share we have is text only) |

## Where the decision lives

The owner's answer goes into [Local database](../Decisions/local_Database.md) with its date. Until then the status on that page stays "open". The question is in Needs from the owner (Quran_Resources, `Project_Manag/Live_Working/needs_Owner.md`).
