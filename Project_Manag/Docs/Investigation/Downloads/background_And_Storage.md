# Downloads: running in the background, and where the files live

*Checked on 2026-10-10 with the Android docs (`android docs fetch`). Two questions: can a download go on when the app is closed, and where do the files go.*

## Running when the app is closed (Android)

| # | Option | Facts from the docs | Verdict |
| --- | --- | --- | --- |
| 1 | **In the app only** (the queue lives in an app-level scope, the reader keeps the app open) | no permission, no notification, nothing to explain. The reader must stay. | **First version.** Most packs are small (a translation 1 to 2.5 MB, a surah 0.05 to 30 MB at 64 kbps). |
| 2 | A foreground service of type `dataSync` | for apps that target Android 15 or higher the system lets such a service run 6 hours in 24 while the app is in the background, then calls `onTimeout` and the service has seconds to stop or the app crashes with a `RemoteServiceException`. Start it only from a tap and the six hours start when the app leaves the screen. | Not by hand. WorkManager does this for us. |
| 3 | **WorkManager long-running worker** (`CoroutineWorker` with `setForeground()`) | made for "bulk uploads or downloads (that cannot be chunked)" and tasks important to the user; WorkManager runs and shows a foreground service for us with a notification and a cancel action; it can run longer than 10 minutes. The docs add a note that from Android 16 the long-running workers are subject to quotas of the foreground service types. | **Second version**, for "download a whole reciter" (hundreds of MB). It only calls "continue the queue", the stage marks make that safe. |
| 4 | Android `DownloadManager` | the Android docs list it as insecure and it has no hash check | Drop, see [Transfer](transfer_Options.md) |

iOS: a background `URLSession` is the system's way and needs native code and a device; it waits for the Mac. Until then the iOS app downloads while it is open.

## Mobile data and room

- **Size first, then the action.** Every offer shows the size from the catalog. On a metered connection anything over 20 MB asks again, with the size. The platform says whether the connection is metered (a parameter of `App`, like the other platform services).
- **Wi-Fi only** is a setting of the Downloads page (default on for packs over 20 MB).
- **Room.** Before the first byte the installer asks the platform for the free space and needs the pack size plus a tenth. Without it the flow ends at once with "There is not enough room on the phone" and the size it needs. Nothing is started and nothing is left behind.

## Where the files live

| # | Option | Verdict |
| --- | --- | --- |
| 1 | **The app's own folder on external storage** (`getExternalFilesDir`, the place `install_audio.py` already fills for the player and `FolderAudioLibrary` reads) | **Chosen** on Android: no permission, removed with the app, large files fit, and a person can look at it with a file manager. |
| 2 | The app's internal storage | small and private but limited, and the system can clear it under pressure on some phones. For files the reader asked for it is the wrong end. |
| 3 | The shared Downloads folder | needs the system picker or a permission, files outlive the app, and other apps can touch them. Wrong for files whose bytes we prove. |
| iOS | Application Support with the "exclude from backup" flag set on the downloads folder | the same idea, to be written on the Mac |

The folder tree under the root: `Audio/`, `translations/`, `Pictures/`, `Adhan/`, `Fonts/`, and `.staging/` for what is not finished. The Android backup rules leave out the whole root (audio is out of the backup already, see [backup rules](../../Decisions/local_Database.md)): every file can be fetched again, and the reader's own data is what a backup is for.
