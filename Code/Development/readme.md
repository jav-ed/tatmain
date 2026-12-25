# Code/Development

Tools and studies for developing the app; none of it is part of the app. **Live** is used today, **resting** waits for work that was paused, **closed** is a finished study kept for its evidence. Each pipeline's commands are in the page that owns it ([doc_Start](../../Project_Manag/Docs/doc_Start.md)).

| Folder | What it is for | State |
| --- | --- | --- |
| [Preview/](../../Project_Manag/Docs/Setup/App_Skills/preview_Walkthroughs.md) | Tatmain page lists, walkthroughs, fixtures and design checks | live |
| `Assets/` | reciter catalogue checks and the records the build reads (`Reciters/Verified/`), adhan acquisition, ayah timing (`Timing/`) | live; `Timing/` resting |
| `Brand/` | draws the app icons, checks the wordmark and [previews the public README](../../Project_Manag/Docs/Design/public_Readme.md) | live |
| `Calendar_Check/` | checks the Hijri tables against other sources and writes the Umm al-Qura table | live |
| `Cloudflare/` | account usage of the Cloudflare tools | live |
| `Credits/` | exports the credit data | live |
| `Design/` | saved walkthrough for the desktop component catalogue | live |
| `Device_Checks/` | checks of the app on a phone or emulator | live |
| `Downloads/` | tries downloads against a local publication, measures the catalogue | live |
| `Duas/` | imports and checks the duas, ours marked | live |
| `Languages/` | lists the texts that are still in the code instead of the word files | live |
| `Features/` | where the website's features page and the feature catalogue disagree | live |
| `Icons/` | turns the used Lucide icons and the Quran book into Kotlin | live |
| `Milli_Delivery/` | study: delivering the milli search engine as a native pack; the app's search stays Kotlin | resting (the phone test is deferred) |
| `Milli_Prototype/` | study: the milli engine against the Kotlin search; not adopted | closed |
| `Models/` | Blender scripts of the prayer figure | resting (the animation is parked) |
| `Package_Size/` | measures what resources cost in an APK | live |
| `Performance/` | seek bar timing and Compose compiler reports | live |
| `Places/` | makes the city list of the prayer times | live |
| `Prayer_Check/` | compares our prayer times with Aladhan and published timetables | live |
| `Scratch/` | `just scratch-clean` | live |
| `Search_Investigation/` | study: search engines and embeddings | resting (work on a shared index) |
| `Search_Profiling/` | profiles of the translation search; the fix is in the app | closed |
| `Speech/` | spoken translations | resting |
| `Testing/` | runs the fast, UI and full tests | live |
