# The downloads center (2026-10-29)

*The owner asked on 2026-10-29 for one menu that is the center of all downloading: the reader picks what to get and what not, and sees the room used, what is downloaded, the state of each and more. This page keeps why the hub became a center, the layouts drawn, the direction and what to know about how it works. `Reference/Download_Center/layouts.py` draws versions A, B and C and the chosen version again (`uv run layouts.py` for all, `uv run layouts.py D dark` for one; needs chromium and ImageMagick). The owner's standard is in [DESIGN.md](../../../../DESIGN.md); this is a task of the surface brief [Downloads overview](../../../../.impeccable/surfaces/uran-feature-downloads-downloadsscreen-kt-b0c507b9.md), Operate mode.*

## Why a center

The Downloads page was a front door: the active downloads, two large cards (Translations, Recitations), plain rows for Fonts and Photographs, one "Extra downloads" size, the Wi-Fi-only switch and the removal of everything ([download controls](../../Decisions/download_Controls.md)). The list of one kind has search, the filter All, On this phone and To get, and a sheet per pack ([downloads pages](downloads_Pages.md)). What a center needs and the door lacked:

- **The room as more than one number**: a split by kind and the free space of the phone (Android already read it, only to refuse an install that would not fit).
- **Kinds that are equal**: the two big kinds had cards, two had rows, and the adhan voices (`AssetKind.Adhan`) had none.
- **The listening cache seen and cleared by the reader**: the temporary streaming audio, bounded to 256 MiB ([streaming decision](../../Decisions/recitation_Streaming.md)).
- **One view of what is on the phone across the kinds**, and a way to take several packs at once with the total size before.
- **A screen that says what it is missing**: the reciter list did not know that photographs were not on the phone.

## Versions drawn

One believable state in every version (a recitation running, translations and recitations on the phone, photographs not yet), drawn with the real palettes, fonts and Lucide icons. The sizes are for the look, not measured.

| Version | What it is | Verdict |
| --- | --- | --- |
| A. Ledger | The storage figure large in the serif with its split in one bar, what is on its way, then one list in which every kind looks the same | Calm, scannable, one strong moment (the figure). The caption touched the numeral, the cache was mixed in with what you can add, and nothing says what the app noticed. |
| B. Tiles | A deep-green hero with the figure and a grid of two-column tiles, a running download pinned at the bottom like the player | The most expressive and the least useful: names collided with icons, lines wrapped, six kinds cannot say their state in a tile. The legend dots vanished on the green. Tiles were dropped for the menu already ([findings](findings_And_Options.md)). |
| C. Needs first | Small storage line, then cards of what the app noticed, each with one action, then a short list | The invitation is the right idea and the plainest way to ask. The bar had no legend (color alone), the kinds repeated what the cards said, and the first run would be all invitations. |
| **D. The mix** | A's figure and uniform list, C's "For you" block only when the app noticed something, the cache apart as a temporary file | **Chosen.** |

D was corrected where the pictures showed it: the legend is names only in one line (the rows carry the sizes, so the list starts higher), the first run leads with the hub's own line "Read. Listen. Even offline." and not a zero, the progress line spans the whole row, and the offline state says "waiting for a connection" in words with the actions quiet, not an action that looks live.

## Direction

**D, in three states** (drawn light and Night): normal, first run (nothing yet), no connection. The rules that came out of it:

1. **One look for every kind.** The same row (icon, name, a line that says the state in words, the size or the word that acts at the end). A word that acts ends the row on the margin and has no chevron; a size with a chevron opens the list of that kind. This continues the decision of [the downloads pages](downloads_Pages.md).
2. **The room is the one strong moment.** The figure is the only large thing, with the split in one bar and the color names under it. Color is never the only signal.
3. **The list starts high.** What is running and what the app noticed appear only when they exist, so a quiet center starts its list a third of the way down.
4. **The temporary stays apart.** The listening cache has its own group and a word that clears it; it is not something you add.
5. **Honest states, in our words.** No connection and an origin that is not ready say what still works and what is waiting. Our own words follow the [natural voice](../../Brand/natural_Voice.md); a wait carries the Bismillah like every loading banner.

## Smart capture, the rules

A screen declares what it uses and the app notices what is missing. It asks, it never downloads by itself ([asset delivery](../../Decisions/asset_Delivery.md): no invisible download from opening a screen).

- One quiet ask per screen and visit, with the size, and one way out ("Not now"), which is remembered. Never on top of the content the reader came for.
- Only when the file can really be fetched. A prompt that leads to an unavailable origin is a dead end; it shows the honest state instead ("Not yet" at the end of the row, never a Get that leads nowhere).
- It respects the Wi-Fi-only choice, and "Open Downloads" always leads to the center.
- Where it goes: a card in "For you" in the center, and on the page of the reciter who has photographs. **Changed 2026-10-30 by the owner:** the reciters page tells about the missing photographs by itself, as a quiet card in the page (a banner on the whole list for 218 KB of photographs would be too loud). It does not go yet to the page of one reciter, a card in the hub or the recitation list; those are the same need on another screen.

## How it works

The code tree shows the files; `feature/downloads` splits when it passes nine files, not before. Moves use the Refac skill and the scripts in `Code/Tree` of app-skills.

**Storage facts.** `storageByKind` splits the reader's downloads by kind. A file shared by two packs is counted once, under the first kind in `AssetKind`, so the kinds always add up to the unique total (a mismatch is a hard error). A fact the platform cannot give is left out and the screen says nothing about it. On Android the cache size adds up the audio files of the recitation cache (the `.v3.exo` files) and does not start Media3's cache, which opens a database; Media3 also leaves an index file after Clear, so counting the whole folder would never say "Empty". `RecitationCache` carries `@UnstableApi`, so the folder and its size live in `androidApp/.../audio/streaming/ListeningCacheFolder.kt`.

**The hub.** One row for every kind. What changed from the drawn version, and why:

- **The bar shows the downloads only, not the listening cache**, because the figure and the bar disagreed when the cache was added to the bar. The cache is temporary and has its own row, "Temporary", with its size and the word Clear (a recording being played keeps what it holds). The bar names the two kinds that take most room and puts the rest under "Everything else", unless that is one kind, which keeps its name.
- **Photographs end with "Browse", not "Get".** "Get" would download all three galleries at once, which is the pick-several bar; a word that acts has to ask first.
- **"Remove downloads" sits under its own label, "Clean up"**, so it is never read as one more kind; the Wi-Fi switch sits under "How it downloads".
- **At 1.3 times text and above the end of a row (the size or the word) goes under its line**, because at 2.0 the size beside the name left the name six letters of room. A dot between two facts stays with the fact after it, so a wrapped line never ends in a lone dot.
- **The page spaces its children by 16 dp**, so a list of rows with dividers has to be one child (a `Column`), otherwise every divider gets 32 dp of air.
- **The recitation packs are read last** (40 to 60 s after a cold start on the emulator), so a first read would show a figure that is too low and no Recitations row. The card therefore says "Checking your downloads" at the height of the finished card, a kind whose list is not ready keeps its row ("Getting the list ready", nothing to tap), and a kind that really has nothing is left out only after the catalogue is complete.
- **Every background is one kind** (`AssetKind.Background`, the row "Backgrounds", owner 2026-12-18): our paintings (ids `landscape:…`) and the website's backgrounds (ids `background:…`) are one list in the app, so they are one row here, never counted as a reciter's photograph; their way on is the picture page of the home ([painted landscapes](../Home/painted_Landscapes.md)). The kind "Drawings" left with the drawn scenes the same day.
- **A count of photographs counts the photographs**, not the galleries (`List<DownloadPack>.countWords()`: "5 photographs"; the hub row still counts reciters), because "3 photographs" for three galleries read as "only 3 images".
- **With no network at all when the app starts**, Android's default-network callback never fires, so `AndroidDownloadNetwork` starts as `Offline` when `activeNetwork` is null; otherwise the state stays `Unknown`, with no "No connection" notice and a card that still asks.
- **A listed gap:** at 2.0 text "4 included · 1 downloaded" breaks as "· 1" / "downloaded"; readable, not tidy. `NoWidowText` does not hold a one-word last line here yet.

**Pick several.** The two-column bar (what is chosen and the total size on the left, the button on the right) was chosen over one wide button, which had to carry the count and the size in its label and had no place for "Tap the ones you want". In the list of a kind: the word **Select** at the end of the header (only while something can still be got), then **Cancel**; every row gets the app's square `ChosenRing` (a choice of one is a circle, a choice among many a square); **Select all** first, for what is in view (a search narrows it); a row that is here or on its way keeps the place of the ring and reads quieter. With nothing chosen the bar says "Nothing chosen yet · Tap the ones you want" and the button waits, so the bar never vanishes and the list never jumps. "Get 2" opens **one ask** (`PickSheetLayer`, the same `AskBody` as the sheet of a pack, with one terms line per licence): how many, the size in total, the providers by name, the terms, "Get 2" and "Not now"; only then is `center.get` called for each, so Wi-Fi only is respected by the same code as a single pack. "Not now" keeps the ticks; leaving the mode (Cancel, or the system Back, which leaves the mode before the page) forgets them, and the state is saved across rotation. A pack that started meanwhile is dropped from the ticks, so nothing is asked for twice. Fonts get the short ask a single font gets and do not use Select. For photographs, "get all three" is Select, Select all, Get 3. Under a forced right-to-left layout the English lines ("2 chosen", "1.9 MB in total") come out in a scrambled word order, as the existing count line already did; the layout itself mirrors correctly.

**Test access.** Under "For testers", at the end of the hub, the row **Test access** (the word Add; once saved "Password saved on this phone", the word Change) opens a sheet that says in one plain sentence where a password goes ("Type it once. It stays on this phone and goes only to that server."), with one obscured field and an eye, **Save** (waits until something is typed) and **Not now**; once saved it says so with a tick and the quiet button is **Forget it**. What was typed is in memory only and is gone when the sheet closes. A download that the server refuses with 401 says "Needs the test password" on its row and, in its sheet, where to add it. The sheet rises above the keyboard (`avoidKeyboard`).

**What guards the password** (the policy is `Decisions/object_Access.md` in Quran_Resources): `OriginCredential` (in `core/download/access/`) answers with the Basic header only for an https address with the same host and port as our own origin (`ownOrigin()`, read from `origin.txt`), so a recitation provider, a look-alike name, a user-name trick, another port and plain http all get none. `KtorFileFetcher` is the one place that adds the header, through `authorize(url)`, and **a request that gets the header never follows a redirect** (a 3xx is an error), so it cannot be forwarded to another host. The password lives in one file in `noBackupFilesDir` (`AndroidCredentialVault`), which the system leaves out of every backup and of a phone-to-phone transfer; it is a plain file on purpose (a shared test password, sent only to our own origin). `BuildConfig.TEST_ACCESS` is true for `debug` and `releaseCheck` and false for `release`, so a release build has neither the row nor any code path that sends a password. The offscreen driver gets the row with the setup line `testAccess: empty|saved`. The whole path with a throwaway password is walked in [asset hosting](../../Setup/asset_Hosting.md#end-to-end-on-an-emulator-behind-a-throwaway-password-verified-2026-10-30). A download that succeeds with the real password is not seen by agents: the owner types it.

**The smart ask on the reciters page.** A screen names its packs (`ResourceNeed`) and only those still `NotYet` are asked for, never one that is here, on its way, stopped or failed, because that was already the reader's choice. `NeedMemory` keeps what the reader declined as need and pack together, so a pack added in a later version asks once and one need never silences another. The card (`NeedBanner`: icon, one question, one fact line, "Get them" and "Not now"; at large text the buttons stand one under the other) sits under the intro line and above the chosen reciter, and shares **one ask** with the pick bar (`PickSheet.kt`): nothing starts from the card itself. It is quiet when nothing is missing, when everything missing was declined, on a platform that cannot download, and while the phone is offline (an ask would be a dead end). In a test build with no password saved, it says to add the test password in Downloads and leads there.

## Open

- **The owner's run on a phone:** build with `compile.py --apk --origin https://tatmain.javedab.com` ([Android setup](../../Setup/android_Setup.md)), install, type the password once, get a photograph. The offline start has not been looked at on the phone since the fix above.
- **Not yet looked at in the real app:** a failed download, an unavailable origin, loading while the catalogue is read, large text, right-to-left and reduced motion.
- **Before the public launch, not now:** the list (public read-only path, edge limits, a public credits and licence page, retention) and why a login does not fit are in the hosting page ([`Quran_Resources`](../../Setup/internal_Repo_Paths.md): `Project_Manag/Docs/Decisions/object_Access.md`), not copied here.
- **Image optimisation** of the hosted photographs: the recipe stays and the slot is measured (nothing to re-encode); the quality comparison waits for a gallery with many more photographs (reciter pictures (Quran_Resources, `Project_Manag/Docs/Internal/Categories/Reciter_Pictures/linker_Reciter_Pictures.md#how-a-photograph-gets-in`)).
