# Downloads: how the bytes travel

*Checked on 2026-10-10 (`gh`, Maven metadata, the Android docs, the Ktor docs). The question: what moves a file from the provider's server to a folder on the phone, with progress and cancel, on Android and iOS from one code.*

## What the transfer layer has to do

Fetch one address into a file, report bytes as they arrive, stop at once when cancelled, say what went wrong in a few kinds (no connection, timeout, server answered with a number, no room), follow redirects over https only, send our identifying User-Agent (the providers are volunteers, see fetch scripts (Quran_Resources, `Project_Manag/Docs/Descr/inventory.md`)), and continue a cut transfer from the byte where it stopped when the server allows it.

## The options

| # | Option | Android + iOS from shared code | Dependency and licence | State on 2026-10-10 | Verdict |
| --- | --- | --- | --- | --- | --- |
| A | **Ktor client** (`ktor-client-core`, OkHttp engine on Android and desktop, Darwin engine on iOS) | yes, one common code | Apache-2.0, one family of libraries | 3.6.0 published 2026-09-16, 14.5k stars, built with Kotlin 2.3.21 (we use 2.4.21, a newer compiler reads older libraries). Open issues on Darwin are a certificate pinning bug (#5871) and flaky tests on CI, none about downloads. | **Chosen**, behind our own `FileFetcher` |
| B | Our own `FileFetcher` with `HttpURLConnection` (JVM, Android, desktop) and `NSURLSession` written by hand in `iosMain` | Android yes, iOS only by code we cannot run here | none | n/a | The way back. Ruled out as the first choice because iOS is half the readers and this machine cannot run a line of the iOS part |
| C | OkHttp on Android, `NSURLSession` by hand on iOS | two code paths | Apache-2.0, 47k stars, active | same problem as B plus a dependency | Drop |
| D | Android `DownloadManager` | Android only | system | Google's own page lists it as an insecure choice: three CVEs in the Download Provider in 2018, a dangerous permission before API 29, reliance on `Uri.parse()`. No hash check, a system notification we do not control. | Drop |
| E | Media3 `DownloadManager` and `DownloadService` with `SimpleCache` | Android only | part of Media3 which we use | made for offline playback with its own cache format | Not for packs. Possible later for streaming and cache of audio (A7) on Android |
| F | A KMP download library | n/a | n/a | `gh search` finds `OneXeor/KDownloader` with 4 stars (2026-01). `tonyofrancis/Fetch` is Android only, 1.8k stars, last push 2024-12 | Drop |
| G | Do not download, bundle everything | n/a | n/a | the package would carry hundreds of MB and be re-sent with every code change ([Audio route](../../Decisions/audio_Route.md), Q7) | Drop |

WorkManager is not a transfer option but a way to run one after the app is closed. It is judged in [Background and storage](background_And_Storage.md).

## Why A

- The decisive point is what we cannot see. iOS code cannot be built or run here (checklist item 2 in [UI helpers](../../Decisions/ui_Helpers.md)). With B the whole iOS side is our own delegate and continuation code that nobody here can watch. With A the iOS engine is written and tested by the library's maintainers, and our code above it is common code that the desktop tests and the Android build run every day. What stays unseen is only the engine, and it gets an iOS check item.
- Ktor documents exactly what we need: `prepareGet().execute { }` streams the body as a channel so a 100 MB file never sits in memory, `contentLength()` gives the size, `onDownload { sent, total }` reports progress.
- Cancellation is the coroutine's own: cancelling the job stops the transfer.
- A new dependency is a cost, and the rule is to carry only what is used. Here the only use is this one call, so it is hidden behind `FileFetcher`: one small interface, two methods. If the cost proves too high (the size of the package before and after is measured on the first build and written into the decision), B is a drop-in with the same tests.

## The interface

```kotlin
interface FileFetcher {
    /** Fetches [url] into [target] from byte [resumeFrom], and says how many bytes arrived so far. */
    suspend fun fetch(url: String, target: Path, resumeFrom: Long, onBytes: (Long) -> Unit): FetchResult
}
```

`FetchResult` carries the size, the `ETag` or `Last-Modified` the server gave (so a resume can prove it continues the same file), and whether the server honoured the range. The failures are a small sealed set the install flow turns into words.

## Resume, measured

Range requests on 2026-10-10 (`curl -r 0-99`):

| Provider | Answer | So |
| --- | --- | --- |
| tanzil.net translations | 200 (the whole file, no `Accept-Ranges`) | resume per file: the files are 0.9 to 2.5 MB |
| cdn.islamic.network ayah files | 206 with `Content-Range`, `ETag`, `Last-Modified` | byte resume works, the files are 30 to 100 KB so per file is enough |
| cdn.mp3quran.net surah files | 206 with `Content-Range`, `ETag`, `Last-Modified` | byte resume matters: one surah file is 137 MB (surah 2). Development source only for now |

The rule: a partly fetched file is kept as `<name>.part` with the `ETag` next to it; the next try sends `Range` and `If-Range`, and a server that answers 200 instead gets the file again from the start. Nothing is assumed.
