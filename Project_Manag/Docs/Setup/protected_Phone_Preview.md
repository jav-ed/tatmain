# Phone preview of the timing drafts

*A read-only page for the unapproved drafts of one recording, served on this machine so the owner can follow along in a browser (on g12 it was served to the phone until 2026-12-18). It is not the review player and not an approved timing pack: the listening workflow, the durable decisions and the export are in [Reviewed ayah timing](reviewed_Ayah_Timing.md).*

The read-only phone preview is a separate evaluation artifact, never an approved timing pack. `Timing/Preview/` owns provider identity checking, the immutable bundle builder, focused `Web/` player, `Verification/` browser proof. The static resource selection does not change.

The bundle includes the entire unchanged Tanzil file (including its original copyright footer), exact byte-span references, original recognized strings, agent draft intervals and explicit **0/120 listening approval**. It contains no audio or credentials. The browser verifies source/data size and SHA-256 before display, shows the exact source slice, leaves unresolved starts empty and follows only complete draft intervals. An explicit publisher-reference button helps locate a missing passage; it does not fill its draft. The full recitation streams directly from the selected MP3Quran HTTPS URI.

**Verified 2026-10-29:** the current provider's 67,164,895 bytes match the pinned recording hash exactly. The retained receipt is `Local_Data/Audio_Timing/Previews/provider_20261029.json`; it confirms identity at that time, not a guarantee against future provider changes. Mobile playback checks the duration and stops on a mismatch. The current immutable bundle revision is `350bbb6933890de5f6089c84ae4f9a65698e1397a90ffbb0513835ba89dfe3ba`, 1,315,052 bytes including its manifest, below `Local_Data/Audio_Timing/Previews/Maidah/`. The native app remains unchanged.

```sh
just timing-preview-provider Local_Data/Audio_Timing/Previews/new_provider_receipt.json
just timing-preview-build Local_Data/Audio_Timing/Previews/new_provider_receipt.json Local_Data/Audio_Timing/Previews/Maidah
just timing-preview-serve Local_Data/Audio_Timing/Previews/Maidah/REVISION
playwright-cli -s=maidah-preview open http://127.0.0.1:18480/
playwright-cli -s=maidah-preview run-code --filename Code/Development/Assets/Timing/Preview/Verification/browser.js
```

Provider verification performs one bounded public read without saving audio; do not rerun an existing recent verification unnecessarily. Building requires a receipt checked within one day, refuses overwriting a bundle, and makes no inference call. The local serving command accepts only an exact checksum-verified revision, whitelists filenames, applies the same restrictive resource CSP and binds loopback only.

**Browser proof, 2026-10-29:** real provider playback advances with duration 4196.336313 seconds, source spans and machine strings match exactly, unresolved starts 1/65 disable draft audition, and a deliberately changed data payload hard-errors before playback. Desktop 1400 px and phone 375 px light/dark views have no horizontal overflow; visual review rates the inherited internal-tool layout 8/10. Console has zero errors/warnings. Captures are in `Scratch/Screenshots/Timing_Preview_20261029/`. This targeted check protects source integrity, playback and access boundaries (benefit 8/10); it records no listening approval.

**On g12 from 2026-10-29 to 2026-12-18.** The page was served at `tatmain.javedab.com/review/maidah/` behind the preview password. The owner removed it on 2026-12-18, together with its staging tools (`Delivery/`, `just timing-preview-stage` and `timing-preview-activate`) and its HTTPS check (`Verification/https.py`); the store on g12 is deleted. The HTTPS proofs of that time stay in `Investigation/Audio_Timing/Reference/Phone_Preview_20261029/`.
