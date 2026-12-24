# Azan: adhan voices

Readers can hear each recording, choose a voice per prayer or keep a quiet notice. This page covers source selection. See [playback](adhan_Playback.md) for scheduling and device checks.

**Owner, 2026-12-03:** the search is open again: the Commons voices sound poor, and the reader should have good adhans to choose from, with the phrase shown while it is called and a moving background. The sources found are in [The search of 2026-12-03](#the-search-of-2026-12-03).

**Current selection, 2026-12-15.** Six hosted recordings and [three from AlAdhan](#voices-from-aladhan-2026-12-02). Malmö is the only one reviewed for Fajr. The other eight are standard recordings. See [default and per-prayer choices](adhan_Playback.md#default-and-per-prayer-choices) for Ahmad’s optional use at Fajr.

**Retired on 2026-12-15.** Makkah 2013 ends during the first closing takbir. The source and extraction stay in the archive. See Quran_Resources, `Project_Manag/Docs/Internal/Categories/Adhan/recordings.md`.

## Current licence check, 2026-10-26

**Earlier owner expansion request, 2026-10-26:** two voices were the starting catalogue, not a product cap. Further unchanged recordings needed clear reusable terms, source identity and completeness. The verified Fajr requirement and existing per-file memory bound remained; neither an unclear licence nor a partial field recording became a usable voice merely to increase the count. That expansion also covered Quran reciters and reviewed portrait galleries (Quran_Resources, `Project_Manag/Docs/Internal/Categories/Reciter_Pictures/linker_Reciter_Pictures.md`); the owner's scope update above now pauses further acquisition.

The original file pages for [Beautiful adhan.ogg](https://commons.wikimedia.org/wiki/File:Beautiful_adhan.ogg) and [Adhan.ogg](https://commons.wikimedia.org/wiki/File:Adhan.ogg) still identify **own work** and **CC0 1.0**. The first names Adam-synagda as author and reports 154 seconds / 1,229,032 bytes. The second names Aishatu98 and reports 42 seconds / 331 KB. These are uploader/author credits, not verified identities of famous muezzins. Do not advertise a complete call, a Fajr version or a named mosque from those descriptions alone.

The [CC0 deed](https://creativecommons.org/publicdomain/zero/1.0/deed.en) permits copying, distribution and performance, including commercial uses, without a personal reply; it does not warrant other parties' rights or endorsement. Under the owner's current policy (Quran_Resources, `Project_Manag/Docs/External/Permissions/linker_Permissions.md`), these published terms support acquisition and unchanged delivery of the candidates. A blanket email or download-approval gate is not the blocker for these two files. Their contents, completeness and listening quality remain unreviewed. No file was downloaded, adopted, edited or installed by this check.

That paragraph records the earlier investigation, before acquisition. The table below is the older candidate inventory, not a fresh acceptance of every recording.

## Adopted originals, 2026-10-26

| In-app name | Commons author | Exact original | Terms | Verified size / duration |
| --- | --- | --- | --- | --- |
| Muezzin | Adam-synagda | [Beautiful adhan.ogg](https://commons.wikimedia.org/wiki/File:Beautiful_adhan.ogg) | CC0 1.0 | 1,229,032 bytes / 154.018 seconds |
| Aaqib Azeez | Atcovi | [The Adhan - Muslim Call to Prayer - Aaqib Azeez.mp3](https://commons.wikimedia.org/wiki/File:The_Adhan_-_Muslim_Call_to_Prayer_-_Aaqib_Azeez.mp3) | CC BY-SA 4.0 | 1,448,294 bytes / 86.544 seconds |
| Muezzin, with dua | Andrewler | [Azan.ogg](https://commons.wikimedia.org/wiki/File:Azan.ogg) | CC BY-SA 4.0 | 1,473,809 bytes / 183.484 seconds |
| Al-Masjid an-Nabawi | ejaz215 | [33937 ejaz215 call-to-prayer-from-the-prophet-s-mo.ogg](https://commons.wikimedia.org/wiki/File:33937_ejaz215_call-to-prayer-from-the-prophet-s-mo.ogg) | CC BY 3.0 | 2,974,689 bytes / 186.553 seconds |

The original Commons API evidence and unchanged files live in Quran_Resources, `Audio/Adhan` (the source videos in `Video/Adhan`), with SHA-256 entries in the code repository's asset manifest. The fetcher also matched the API's SHA-1 and fully decoded each file with FFmpeg. Atcovi's current original was replaced in December 2025; the older 235-second revision is not the adopted 87-second file. The name a reader sees is what the source itself says about the recording, and the uploader stays the credited author, as the licence asks (owner, 2026-12-17: account names as voice names read as noise). Atcovi's file is titled with the muezzin, Aaqib Azeez; ejaz215's page describes a call from the Prophet's Mosque. The pages of Adam-synagda and Andrewler say only "Adhan", and neither the Wikipedia pages that use them nor the web names the muezzin, so they are named "Muezzin" and "Muezzin, with dua" (a spoken dua follows that call); the owner chose this over a guessed name. Both accounts are marked on Commons as sockpuppets of one blocked user (Hadysylmy), so their "own work" claim is weaker than the other files'. The names live in Quran_Resources `Code/Adhan/selection.json`; the app's catalogue and the website's player list both read them from there.

[CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/deed.en) supports unchanged redistribution with attribution, a licence link and the change statement; the original remains under that licence without extra restrictions. The permission register (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`) records the selected sources and their delivery conditions. The app's code licence is separate. All four recordings are self-hosted as immutable objects; the catalogue, download receipt and player require the same exact hashes. The APK contains metadata, not this audio.

None of these four audio originals has a verified Fajr variant. Dhuhr, Asr, Maghrib and Isha can use them; the additional Malmö source below is Fajr-only. `Adhan.ogg` by Aishatu98 remains unadopted because its 42-second contents may be partial. These four originals were not trimmed, synthesized or substituted. The [owner's ear](../../../Live_Working/Owner_Checks/to_Hear.md) still decides their public-release quality; published terms alone do not establish that quality.

The two new sources' file pages were checked on 2026-10-26. Andrewler states own work and CC BY-SA 4.0. The ejaz215 page names its Freesound source and CC BY 3.0; its author credit is retained without claiming a famous performer or independently verifying its mosque title. Both original size/SHA-1 checks, SHA-256 recording and full FFmpeg decoding passed. The four recordings total **7,125,824 bytes**. The shared publication and installer keep each exact licence distinct; ejaz215 does not acquire a share-alike requirement from another file's grant. No Fajr variant or content-completeness claim is inferred from duration or a filename.

The maintained app-skills `Code/Development/Preview/Flows/Adhan_Voices/expanded.txt` takes both new recordings through actual local Caddy HTTPS (1,473,809 and 2,974,689 bytes), plays them, uses them for a prayer and checks the choice after a restart. Its scheduler assertions check exact voice identities through silent adapters; they do not deliver a native alarm. The final Android/desktop and regression-source compilation plus debug APK assembly passed; the APK audit found four metadata entries and zero adopted adhan audio files. The [catalogue verification record](../../Assets/Reciters/catalogue_Verification.md) owns the combined build identity. Automated regression execution remains paused and native evidence stays with [playback](adhan_Playback.md).

## What exists under a licence we can read

Searched on Wikimedia Commons (the file pages state the licence, and the API gives it exactly). The audio-only recordings of the call to prayer:

| File on Commons | Size | Licence | Made by (as Commons states) |
| --- | --- | --- | --- |
| `Adhan.ogg` | 339 KB | CC0 | Aishatu98 |
| `Beautiful adhan.ogg` | 1.2 MB | CC0 | Adam-synagda |
| `Islamic call to worship.oga` | 1.3 MB | CC BY-SA 4.0 | Mahfoudou |
| `The Adhan - Muslim Call to Prayer - Aaqib Azeez.mp3` | 1.4 MB | CC BY-SA 4.0 | Atcovi |
| `Azan.ogg` | 1.5 MB | CC BY-SA 4.0 | Andrewler |
| `Adhan wiki.oga` | 198 KB | CC BY-SA 3.0 | Jarih |
| `Call to prayer by Sabah Fakhry.mp3` | 2.5 MB | "Public domain" on Commons | Sabah Fakhri (a doubtful claim for a recording of a known singer: **not used**) |
| `Llamada a oración Mezquita Hassan II.wav` | 31 MB | CC BY-SA 4.0 | Fraguando (a recording of Hassan II Mosque, a large wav) |

Videos with sound of the call in Makkah, Istanbul and elsewhere (CC BY 3.0 and CC0) exist too; their audio would have to be cut from the video, which is a change of the file and a decision for later.

This older inventory contains a handful of recordings, mostly under CC BY-SA. The four originals in the adopted table above have the current acquisition/provenance check. No clear reusable original for the requested well-known mosque voices was established by the older investigation; request source-specific permission where terms remain unclear (Permissions (Quran_Resources, `Project_Manag/Docs/External/Permissions/linker_Permissions.md`)). The MP3Quran.net API read on 2026-10-11 had no adhan section.

## Further source review, 2026-10-26

The shared source discovery tool (Quran_Resources, `Project_Manag/Docs/Architecture/source_Intake.md`) now retains bounded title-only API searches and their receipts. The first adhan/azan audio searches include dictionary pronunciations and unrelated same-word matches; they do not establish a complete source inventory or a usable performance.

- [Islamic call to worship.oga](https://commons.wikimedia.org/wiki/File:Islamic_call_to_worship.oga): Mahfoudou's CC BY-SA 4.0 grant is explicit, but its Arabic description identifies an explanation of adhan and its legitimacy. It remains outside the selectable recordings; its 210-second duration does not make it a call to play at prayer time.
- [Adhan wiki.oga](https://commons.wikimedia.org/wiki/File:Adhan_wiki.oga): Jarih describes a simple spoken reading, 27 seconds, with a choice including CC BY-SA 3.0. It is not selected as a muezzin performance. No new codec/licence support was added just to increase the count.
- [Hassan II Mosque WAV](https://commons.wikimedia.org/wiki/File:Llamada_a_oraci%C3%B3n_Mezquita_Hassan_II.wav): Fraguando's own-work CC BY-SA 4.0 grant is explicit. The source describes an ambient recording with sea, wind and nearby conversations. Its current original is also outside the 8 MB intake bound. It remains a research candidate on quality grounds as well as size; a larger transfer allowance alone would not make it suitable.
- [Malmö Fajr video](https://commons.wikimedia.org/wiki/File:Eid_al-Fitr_Fajr_azan_at_Malm%C3%B6_Mosque_-_19_August_2012.webm): the page explicitly labels Fajr, credits Islamic Center Malmö and records a reviewed YouTube CC BY 3.0 source. Its original is about 75 MB, WebM VP9/Opus, 248 seconds. The grant permits attributed audio extraction with a change notice. The later technical review, owner acceptance and native proof below led to its Fajr-only selection.
- [Makkah video, 21 January 2013](https://commons.wikimedia.org/wiki/File:Adhan,_Great_Mosque_of_Mecca_-_Jan_21,_2013.webm) by Seyfula Islam, CC BY 3.0. Excluded because the ending is incomplete.

[AlAdhan's current download page](https://aladhan.com/download-adhans) lists seven recordings, including three Alafasy variants and Ahmad Al Nufais (written "Ahmad al-Nafees" there; the app has one spelling of his name everywhere, owner, 2026-12-22), Hafiz Mustafa Özcan and Mansour Al-Zahrani. Its [current terms](https://aladhan.com/credits-and-terms) retain the audio's respective copyrights. A provider [forum reply](https://community.islamic.network/d/293-request-for-permission-to-use-adhan-recordings) says the ultimate copyright remains with the reciter and recommends direct contact for commercial use. Another [reply](https://community.islamic.network/d/296-adhan-audio-licensing-inquiry-following-your-quran-recitation-licensing-model) says it can supply no further legal information. These statements do not establish a per-file own-hosting/public-app grant. The source-specific unsent question (Quran_Resources, `Project_Manag/Docs/External/Communication/Drafts/aladhan_Recordings.md`) keeps this separate from the Quran CDN's terms. None of these seven files was downloaded or added to the app.

**After any change to a voice in the lists** (also only its name) run `TimingStoreTest` and `ListeningTest`, and update a phone or emulator that already holds the adhan. Its word times lie on the phone and are held against the list at every start: a difference stops the app there, and a fresh installation does not show it. A name is no longer compared since 2026-12-23; address, size, length and start still are.

These are recorded decisions and next steps, not a claim that all possible sources have been exhausted. Four selected originals remain available through the existing download path; further clearly granted, suitable recordings can follow without waiting for an unrelated permission reply.

## Full video-audio review, 2026-10-26

The reusable source workflow (Quran_Resources, `Project_Manag/Docs/Architecture/source_Intake.md#large-source-review-without-adoption`) now fetches a bounded original with resumable transfer and explicit progress, matches Commons' complete SHA-1, and preserves it read-only. Each extraction copies the entire audio stream without filters, time cuts or re-encoding. The [CC BY 3.0 deed](https://creativecommons.org/licenses/by/3.0/) permits attributed adaptation/distribution with the original title, author, source, licence and processing notice retained; the app code keeps its separate licence. These two technical records do not adopt media or infer a named performer.

| Source | Verified extraction | Full decoded-signal identity | State |
| --- | --- | --- | --- |
| Makkah 2013, Seyfula Islam | Vorbis in Ogg, **3,823,918 bytes**, SHA-256 `d58af0505f8b6f6a7c38ae6b9a2f705fa97782b9180e7d5946815a6429fd9840` | Original and extraction PCM SHA-256 `f89a8ba2147af839bccbe611434c469c3cf84337d681626208c0cb25d55b32b6` | Technical record (Quran_Resources, `Code/Adhan/Preparation/Reviews/Makkah/stream.json`); the opening was accepted, but the incomplete ending rules this copy out. |
| Malmö 2012, Islamic Center Malmö | Opus in audio-only WebM, **4,221,111 bytes**, SHA-256 `8ee2efcf5b81cb45c4b2550c1fc098407f6e771d165877760f54096bd9657d5f` | Original and extraction PCM SHA-256 `a9d7421d54de9f9d5a2b4a784e6209ea07349cb64f152cb8a98d125fe25a34ec` | Technical record (Quran_Resources, `Code/Adhan/Preparation/Reviews/Malmo/stream.json`); source labels Fajr. Owner accepted the full candidate and measured opening; native seek/Stop passed and Fajr-only selection is recorded below. |

**Observed conversion failure:** Malmö Opus copied into Ogg retained all **12,378 encoded packets / 4,132,477 payload bytes**, yet its full decoded hash differed (`3b07f1fa7eba4773a400fbc354fe9c58835f8a9864fa2a767616b1654ddbdf33`). The Ogg dump added 312 initial skip samples and omitted the original last packet's 267 discard-padding samples. Equal codec packets alone therefore did not establish equal playback samples. That output was rejected and retained for diagnosis. Choosing **WebM explicitly**, rather than an automatic fallback or a relaxed gate, reused the same checked 78,385,315-byte original and preserved the decoded signal. Its container duration is 247.568 seconds versus the original video's 247.561; neither container clock replaces the full PCM check or audible review.

Both original source/provenance and derived-file hashes remained unchanged on a repeat review. Technical JSON exports live with `Adhan/Preparation/Reviews/`, grouped by source. The subsequent checked intake retained both originals, their exact provenance and full compact audio in the held asset tree with manifest identities; local inventory (Quran_Resources, `Project_Manag/Docs/Descr/inventory.md`). Scratch now holds only temporary review/comparison copies. That intake did not yet change the four-voice selection. The later acceptance/native proof below adopts the compact streams without transcoding.

**Earlier owner reply, 2026-10-26:** after the two full candidates were presented for listening, the owner described them as good apart from starting emptiness and requested Python/NumPy tooling. The next clarification distinguishes clean-start delivery copies on our own service from a reviewed start offset when using a provider's original directly. Keep exact originals and measured processing provenance. This was conditional listening acceptance; the explicit opening acceptance below resolves that condition. Source-specific Fajr and native-format evidence remain separate.

The measured candidate starts are **7,000 ms** (Makkah) and **3,900 ms** (Malmö), about one second before sustained voice detections. The preparation workflow and full evidence (Quran_Resources, `Project_Manag/Docs/Architecture/source_Intake.md#reviewing-an-opening-before-a-clean-start`) describe the detectors and retained-sample checks. Lossless trimmed comparison copies are much larger than the compact full streams, so the intended app delivery keeps the compact bytes and applies an approved start cue before playback. It does not discard or silently replace the original.

**Opening acceptance, 2026-10-26:** asked whether each comparison's first ten seconds sounded complete and natural, without clipping an opening word, the owner replied **"Both openings sound good"**. Separate `approval.json` records in each source's preparation evidence pin this reply to the exact source/preparation hashes and start cue. Technical records remain unchanged. Native decoding/seek/Stop subsequently passed as documented below; owner listening and platform proof remain distinct.

## Playback of the Malmö recording

| In-app name | Compact download | Reviewed playback start | Supported prayers |
| --- | --- | --- | --- |
| Malmö Fajr | 4,221,111 bytes; full Opus stream in audio-only WebM | 3,900 ms | Fajr only |

The credits identify the original title, author, CC BY 3.0 grant and processing. The reviewed source identifies the recording as Fajr. Playback uses the accepted start cue and leaves the audio intact.

Android 14 reached both starts exactly and released both advancing players on Stop. The four earlier audio identities/zero starts remain unchanged; Andrewler's zero-start path also passed. [Playback and its remaining limits](adhan_Playback.md#proof-still-owed). Actual prayer-time delivery/focus/Doze on hardware, API 24/25 seek precision and iOS remain separate work.

## Further full-stream candidate review, 2026-10-26

Two further original file pages give explicit grants: [Makkah Maghrib, 25 February 2012](https://commons.wikimedia.org/wiki/File:Maghrib_Adhan_at_the_Masjid_al_Haram,_Mecca_-_25_Feb,_2012.webm), credited to 3omar Faruq under reviewed YouTube CC BY 3.0, and [Shalqar mosque](https://commons.wikimedia.org/wiki/File:Adhan_in_Shalqar_mosque.webm), Esetok's own work under CC BY-SA 4.0. The source descriptions identify places; neither establishes a named muezzin or a Fajr version.

Both bounded originals matched Commons' SHA-1. Full audio stream copy in WebM retained exact decoded PCM: Makkah's candidate is **2,458,863 bytes**, Shalqar's **6,980,210 bytes**. The technical evidence of both (Quran_Resources, `Code/Adhan/Preparation/Reviews/Makkah2012/stream.json` and `Shalqar/stream.json`) pins the source, grant, hashes, format and processing notice. Neither entered selection or held assets at that technical-review stage. Their opening analyses propose no conservative silence cut and explicitly establish no verified word boundary.

Copying these Vorbis streams to Ogg changed their full decoded PCM even though no audio filter or re-encoding was requested. Both Ogg candidates were rejected; the explicitly reviewed WebM extractions matched the originals. This extends the earlier Opus finding: codec-packet equality alone does not prove sample-preserving playback. The diagnostics remain in the disposable research copies; successful pinned technical records are retained above.

Asked whether each full candidate is a complete, correct, clear ordinary adhan with a natural opening, the owner replied **"Only Shalqar is suitable"** on 2026-10-26. That accepts Shalqar's unchanged opening at zero and rejects Makkah 2012 for selection. Separate approval records pin the response to each exact stream/analysis. The full source players remain the durable comparison route. Shalqar's native Vorbis-in-WebM start/Stop subsequently passed on Android 14 on 2026-10-27; [playback limits](adhan_Playback.md#proof-still-owed). No audible or native approval follows from FFmpeg or VAD.

Shalqar's original video, provenance and full audio are held in Quran_Resources. The owner withdrew Shalqar for sound quality on 2026-12-15. The app and the published [timing catalogue](listening_Player.md#timing-updates) exclude Shalqar and both Makkah recordings. On upgrade, the app removes Shalqar’s cached recording, receipt and unfinished transfer. The earlier acceptance remains historical evidence.

## Voices from AlAdhan, 2026-12-02

The active [AlAdhan list](../../../../shared/src/commonMain/composeResources/files/downloads/adhan_aladhan.txt) holds Ahmad Al Nufais, Hafiz Mustafa Özcan and Mansour Al-Zahrani. Run `uv run Code/Development/Assets/Adhan/aladhan.py` to check the selected files against their expected size, length and reviewed opening. The phone fetches each unchanged file from the provider. See the AlAdhan entry in Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`. [Offering a download](https://aladhan.com/download-adhans) does not establish a right to rehost or make excerpts. The [provider](https://community.islamic.network/d/337-permission-and-credit-for-bundling-adhan-audio) refers those rights to the recording owners.

The owner described Mansour Al-Zahrani as very good on 2026-12-15. Keep this voice available.

## Retired recordings

The three withdrawn Alafasy recordings and Makkah 2013 stay out of the catalogue, favourites and download queue. Active assignments and saved alarms become quiet notices until a replacement is chosen. Disabled prayers stay off. A retired default resets to Ahmad Al Nufais for future choices only. Existing audio files stay on the device and cannot be selected. Keep the retired IDs for upgrades.

- **Credits:** each voice with its muezzin and AlAdhan's title, and AlAdhan thanked with the du'a, as part of the Islamic Network ([Thanks and du'a](../../Brand/thanks_And_Dua.md)). After a download: "JazakAllahu khairan, AlAdhan and Ahmad Al Nufais. May Ar-Rahman ...".

## The search of 2026-12-03

What each source offers, its terms and how to reach it are on its provider page in Quran_Resources (`Project_Manag/Docs/External/Providers/`), in the fact block a website of ours can publish later; this page keeps only what the app makes of them.

- **Islamweb.** The 117 recordings include Fajr. See correspondence (Quran_Resources, `Project_Manag/Docs/External/Communication/linker_Communication.md`) for the direct CDN request. [Terms covering audio](https://www.islamweb.net/amp/ar/article/226933/) require prior written approval for public distribution. See Quran_Resources, `Project_Manag/Docs/External/Providers/Collections/islamweb.md`. Keep further automated collection and app inclusion on hold.
- **AlAdhan** is covered above.
- **TvQuran**: a small "Adhan and Takbir" selection (Quran_Resources, `External/Providers/Recitations/tv_Quran.md`), asked about its recitations on 2026-12-03.
- **Not taken up:** a GitHub collection of 14 adhans (`abodehq/Athan-MP3`, a project of mos7af.com) names no licence; Islamicity's "adhan from around the world" was not read.
- **Other Fajr leads, 2026-12-15.** [TvQuran](https://www.tvquran.com/en/selections/category/9) lists Fajr performances and [Assabile](https://www.assabile.com/adhan-call-prayer) lists a large collection. No public redistribution grant was established for either. Prioritize a recording made for Tatmain with the muezzin’s consent, or a separately licensed complete call, over another uncertain copy.
- **Phrase times and the moving background** come after the voices are chosen and may be a task of their own (owner, 2026-12-03). A pause count near 15 says a voice's phrases can be timed from its pauses; the phrase words are not typed by us.

## How a voice enters the app

Follow [Adding an adhan voice](add_A_Voice.md) for the working procedure, including what to record if we decline a copy.

- Each voice is a **download kind of its own**, like a recitation. A voice we host has its SHA-256 in our manifest and the app accepts only that file ([Downloads](../../Decisions/downloads.md)); a voice from AlAdhan is held by its exact size (above). One file for each prayer where the voice has one, one file for all of them where it has not (a single adhan).
- The provider and the maker are credited with their licence on the credits page, and thanked after the download: **plainly** for a person or a platform ("Thank you, X."), with the du'a **only** for an Islamic institution ([Thanks and du'a](../../Brand/thanks_And_Dua.md)). A CC BY-SA file is passed on unchanged under the same licence, with the maker's name, the licence and the link.
- A hearing of each voice before it is chosen, in the [adhan voices sheet](../../Design/Navigation/adhan_Voices_Sheet.md): every voice with how long it is, a player with a track, and the choice of the prayers as a step of its own. The length is `duration_ms` of the catalogue (the whole recording, measured on the held file); the reader hears it from the reviewed opening, so the list shows `duration - start`.

## What needs the owner's ear or an external answer

- **Listen** to the exact candidate recordings and say which are complete, correct and good enough ([to hear](../../../Live_Working/Owner_Checks/to_Hear.md)). Published reuse terms do not establish listening quality.
- For a requested famous muezzin whose exact recording has no clear reuse terms, prepare the source-specific question in the permission register (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`). The owner sends any letter through letters (Quran_Resources, `Project_Manag/Docs/External/Communication/linker_Communication.md`). This does not block work with clearly permitted candidates.
