# Setup: the app's local hosting checks and package measurements

The [asset delivery decision](../Decisions/asset_Delivery.md) compares layouts and records the owner's small-app goal. The publication writer and the local test server (Caddy, a replaceable adapter) are Quran_Resources's: `Code/Publication/` there, described in its `Project_Manag/Docs/Setup/local_Publication.md`. This page holds the app's side: the checks that run the real download code against that server, and the package measurements. They change no original or production service, and none opens an app window, except the emulator walk.

For shared SHA-256 guidance see Hosting (`Project_Manag/Docs/Architecture/file_Verification.md`). For Tatmain’s export, timing uploads and access decisions see Quran_Resources (`Project_Manag/Docs/Delivery/linker_Delivery.md`). Web_Runtime owns Caddy, DNS and TLS. Resolve these [repository shortcuts](internal_Repo_Paths.md) on the current machine.

Quran_Resources owns selections and permissions. This repo owns download checks, package measurements and installation. The app carries no preview credentials. See the [downloads center](../Design/Navigation/downloads_Center.md#open) for test access.

## Where the app gets the expected bytes

The source of the expected values depends on the asset.

- [Reciter faces](../../../shared/src/commonMain/kotlin/com/example/quran/core/audio/faces/ReciterFaces.kt) use the sizes and SHA-256 values in a downloaded manifest. The app validates it before building the pack.
- [Illustrated adhan backgrounds](../Azan/Adhan/listening_Player.md#illustrated-backgrounds) use portrait and wide WebPs from a live HTTPS manifest. The player downloads each scene on demand. Check the packaged resources with `uv run Code/Development/Assets/Adhan/backgrounds.py APK`.
- [Painted landscapes](../../../shared/src/commonMain/kotlin/com/example/quran/core/scene/painted/PaintedLandscape.kt) use addresses, sizes and hashes compiled into the app. The hosted fonts, Commons adhan recordings and gallery photographs use bundled catalogues. [Direct AlAdhan recordings](../../../shared/src/commonMain/kotlin/com/example/quran/core/prayer/adhan/AlAdhanVoices.kt) come from the provider with a size check.
- [Timing playback](../Azan/Adhan/listening_Player.md) uses the offline snapshot. For the signed download contract see Quran_Resources, `Project_Manag/Docs/Setup/static_Hosting.md` under App handoff.

[PackInstaller](../../../shared/src/commonMain/kotlin/com/example/quran/core/download/install/PackInstaller.kt) checks an exact length when one is known. When the catalogue also supplies a SHA-256, it uses [DownloadStore](../../../shared/src/commonMain/kotlin/com/example/quran/core/download/install/DownloadStore.kt) to check the staged or reusable file before installation. The readiness check alone does not reread every byte. A mismatch fails installation. The phone compares locally and sends no hash to the server.

Run the commands from this repository. Replace `<Quran_Resources>` with its checkout path from [internal repo paths](internal_Repo_Paths.md).

## Local Brotli review

In the [Android and JVM review implementation](../../../shared/src/androidJvmMain/kotlin/com/example/quran/core/download/brotli/BrotliDelivery.kt), opening a batch fetches `brotli.json` once. The same catalogue covers the timing index and individual drafts. A matching local file under the requested name passes through the caller’s validation without a file request. A missing or mismatched copy requires a download. This describes the review tool. The listening player still uses its bundled snapshot.

Run `uv run Code/Development/Downloads/brotli_review.py` with Caddy, OpenSSL, the JDK, the Rust Compressor and the Brotli CLI. The selected local stage and its trust boundary are documented in Quran_Resources, `Project_Manag/Docs/Delivery/audio_And_Compression.md`. This check starts Caddy on loopback with temporary TLS trust and stops it on exit. It checks browser negotiation, original JSON and explicit compressed files. The JVM then uses the app’s policy-aware transport for a single voice followed by the full set, comparing installed bytes with every original.

The [shared Android and JVM implementation](../../../shared/src/androidJvmMain/kotlin/com/example/quran/core/download/brotli) verifies the signed catalogue before trusting any entry. It installs one checked file at a time in a private directory. A consumer supplies its trusted key, scope, maximum size and content validation. The app uses the Maven Java decoder pinned in [the version catalogue](../../../gradle/libs.versions.toml). The earlier native-pack probe used a different build of the decoder, so its APK cost is only an estimate.

The local check uses a disposable verification key. The server publishes the signed drafts. The [Android review app](../Azan/Adhan/listening_Player.md#timing-updates) uses the independently pinned production verification key and checks the signed release on the phone.

## Check the app's download against a local server

Choose a new experiment folder; `fixture.py` refuses to overwrite one:

```bash
uv run "<Quran_Resources>/Code/Publication/fixture.py" --into Scratch/Audit/Asset_Host/My_Trial
uv run "<Quran_Resources>/Code/Publication/serve.py" --experiment Scratch/Audit/Asset_Host/My_Trial
```

The second command validates the publication and the Caddy configuration, then runs in the foreground at `http://127.0.0.1:18469`. Use another terminal for the inspection; Ctrl-C stops the server. `--port` selects another unprivileged port, and the inspection must use the same number. The fixture is 2 MiB of deterministic binary values including NUL, unrelated to any Quran text, translation or font.

```bash
uv run Code/Development/Downloads/hosted_asset.py --experiment Scratch/Audit/Asset_Host/My_Trial
```

This bounded Gradle entry point runs `:desktopApp:assetTransferProbe` without UI. Its output defaults to a new unique folder under `Scratch/Audit/Asset_Host`, or use `--output-dir` with a new folder. It exercises the actual common `KtorFileFetcher`, owns/closes its own client, reports progress, deliberately interrupts, resumes by ETag/range, verifies the completed hash, tries a stale validator and rejects an incorrect expected size. It does not execute the JVM regression suite. The HTTP exception is confined to this synthetic loopback tool: the app's `PackFile` still requires HTTPS and no Android/iOS transport setting changes. The script finds the publication check of Quran_Resources through `hosting.publication_code` in `app_skills.toml`.

## The combined publication and the app

One publication (`licensed-optional-assets`) holds the reviewed fonts with their notices, the adhan voices and the optional reciter photographs. The combined export is live in the static g12 store (Quran_Resources, `Project_Manag/Docs/Setup/preview_Hosting.md#current-preview`). Validation checks the complete combined set; an older export must be regenerated into a new experiment, not mutated. All three runtime catalogues use the `-Pquran.assets.fontBaseUrl` HTTPS origin. This is a legacy flag name for the current own-service base, not a separate Google/Commons delivery option.

The maintained flows `Adhan_Voices/download.txt`, `Adhan_Voices/expanded.txt` and `Reciter_Galleries/download.txt` `Code/Development/Preview/Flows/`, run with `offscreen.py --font-host <experiment>`, use the actual common HTTPS fetcher and installer for the adhan audio and the images (the flag keeps its older font-specific name). [Adhan playback](../Azan/Adhan/adhan_Playback.md) owns the dated evidence and the remaining native limits; [Adhan selection](../Azan/Adhan/adhan_Voices.md) and the portrait evidence (Quran_Resources, `Project_Manag/Docs/Internal/Categories/Reciter_Pictures/linker_Reciter_Pictures.md`) own the exact bytes and capture limits. No audio enters the APK and there is no upstream-host fallback. Production DNS/origin, TLS and retention remain operator work.

After a completed build, run both package audits; they refuse missing or changed metadata and accidentally bundled optional binaries:

```bash
uv run "<Quran_Resources>/Code/Adhan/check_apk.py" APK
uv run "<Quran_Resources>/Code/Reciters/Pictures/Gallery/check_apk.py" APK
```

The font portion contains only the selected upright Atkinson Hyperlegible regular/bold, Lora and Literata originals and each family's original `OFL.txt`. The selection links the exact pinned upstream licence (permission register: Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`). The writer fetches no new resource; expected hashes, sizes and original URLs come from the tracked manifest, never from a copied file. Original source/licence and delivery address remain separate.

```bash
uv run Code/Development/Downloads/hosted_asset.py --experiment Scratch/Audit/Asset_Host/My_Font_Trial --resource Fonts/Latin/Literata/Literata.ttf
```

The explicit `--resource` must match a selected font; there is no automatic font choice. The same bounded common-fetcher inspection requests that local copy, interrupts/resumes, verifies its hash, checks stale-validator restart and rejects a wrong size before writing. The developer entry point accepts only immutable synthetic/font paths on explicit loopback HTTP, up to 2 MiB; the app retains HTTPS. For smaller fonts the interruption threshold is a quarter of the file, capped at 64 KiB. The separate [runtime font implementation](../Decisions/font_Downloads.md) installs the matching notice and governs package exclusions; a font licence does not become the app's code licence.

Generate the internal font catalogue with `uv run "<Quran_Resources>/Code/Fonts/catalog.py"` after reviewing a selection change, or use `--check` to refuse stale generated identities. The build validates it against the original manifest and reviewed selection, then replaces **every** font/notice delivery address with our own HTTPS publication base. `-Pquran.assets.fontBaseUrl=https://<publication-base>` selects that service; local development defaults to the Caddy HTTPS simulation below. No direct upstream delivery or redirect is allowed. Source URLs and licences remain internal provenance, not normal font UI.

## Run actual app font downloads from local Caddy

```bash
uv run "<Quran_Resources>/Code/Publication/publish.py" --into Scratch/Audit/Asset_Host/My_Font_Trial
uv run "<Quran_Resources>/Code/Publication/serve.py" --experiment Scratch/Audit/Asset_Host/My_Font_Trial --https
uv run .agents/skills/app-skills/Code/Preview/offscreen.py --font-host Scratch/Audit/Asset_Host/My_Font_Trial --script Code/Development/Preview/Flows/font_Downloads.txt --output-dir Scratch/Screenshots/My_Font_Trial
```

The HTTPS server defaults to `127.0.0.1:18470`; its disposable certificate and truststore are described in Quran_Resources's local publication page. `--font-host` validates the publication and endpoint, configures the app catalogue and **only that offscreen JVM's** truststore, then uses the real common fetcher for fonts, adhan and optional portraits through Caddy. Recitation/translation kinds remain local fixtures in that UI adapter. The font UI shows no legal gate or Google address, while the installer still verifies and stores the original notice. Android/iOS local trust/addressing and production HTTPS remain separate platform/deployment work.

## End to end on an emulator, behind a throwaway password (verified 2026-10-30)

For the test build's "Test access" row ([downloads center, Block 4](../Design/Navigation/downloads_Center.md)) the whole path can be walked on the machine without the real preview password, which only the owner types: the same Caddy serves over HTTPS and asks for the login `preview`, a **throwaway** password made for the experiment.

```bash
uv run "<Quran_Resources>/Code/Publication/publish.py" --into Scratch/Audit/Asset_Host/E2E_Gate
uv run "<Quran_Resources>/Code/Publication/serve.py" --experiment Scratch/Audit/Asset_Host/E2E_Gate --https --gate   # foreground, 127.0.0.1:18470
python3 .agents/skills/app-skills/Code/Build/compile.py --apk --wait-lock 240      # default origin https://127.0.0.1:18470; runs beside an emulator since 2026-11-06, within the memory budget of machine.py
uv run .agents/skills/app-skills/Code/Device/emulator.py start --wait-lock 240 Tatmain_A8_Root
uv run .agents/skills/app-skills/Code/Device/trust_cert.py Scratch/Audit/Asset_Host/E2E_Gate/runtime/tls/localhost.crt   # once per boot
uv run Code/Development/Downloads/gated_download_e2e.py --experiment Scratch/Audit/Asset_Host/E2E_Gate
```

What each part is:

- **`serve.py --gate`** (needs `--https`; how it works is in Quran_Resources's local publication page) asks for the login `preview` and a throwaway password kept in `runtime/gate/password.txt` of the experiment. It is never the real preview password.
- **`Tatmain_A8_Root`** is an `android-34` **`google_apis`** image (not `google_apis_playstore`: a Play Store image refuses `adb root`), made with `avdmanager create avd --name Tatmain_A8_Root --package 'system-images;android-34;google_apis;x86_64' --device pixel_8a` and `hw.ramSize=2G`. The phone's own `Tatmain_A8` stays untouched.
- **`trust_cert.py`** makes this emulator trust the experiment's disposable certificate **in memory only**: a tmpfs over `/system/etc/security/cacerts`, bound into the conscrypt APEX folder in init's and the zygotes' mount namespaces, the file named by `openssl x509 -subject_hash_old` plus `.0`. A restart forgets it and the APK is unchanged. Trusting the certificate inside the APK instead (a network-security config) was refused on purpose: the owner's phone would trust it too, and the key sits on this machine.
- **`adb reverse tcp:18470 tcp:18470`** (done by the e2e script) lets the emulator reach the host's loopback server at the app's default origin, so no build flag is needed. The e2e script then installs with `adb install -r`, wipes the app's data (`pm clear`: that also wipes the vault and the downloads), skips the welcome, and walks Settings → Downloads → Test access → Add → types the password from the experiment's file → Save → Photographs → Select → Select all → Get 3 → Get 3 and waits for "3 of 3 on this phone".
- Stop the server, remove its mapping with `adb -s "$SERIAL" reverse --remove tcp:18470`, then use `emulator.py stop --session "$SESSION"` with the handle printed at startup.

**Gotchas:** the first boot after installing a 27 MB debug APK may show "Process system isn't responding" while the host is busy (another chat's test run held a core); stopping and restarting the emulator helped, waiting did not (the page "Drive an Android device" of the `app-skills` skill). A build made with the default origin points at the loopback server, so it must not be the one installed on the owner's phone: that one is built with `--origin https://tatmain.javedab.com` ([Android setup](android_Setup.md)).

## Measure the package before changing it

```bash
uv run .agents/skills/app-skills/Code/Build/bounded_gradle.py :androidApp:assembleReleaseCheck
uv run Code/Development/Package_Size/package_sizes.py androidApp/build/outputs/apk/releaseCheck/androidApp-releaseCheck.apk --json Scratch/Audit/Asset_Host/package_Baseline.json
uv run Code/Development/Package_Size/package_sizes.py androidApp/build/outputs/apk/releaseCheck/androidApp-releaseCheck.apk --font-root shared/build/generated/appResources/font --compare Scratch/Audit/Asset_Host/package_Baseline.json --json Scratch/Audit/Asset_Host/package_After.json
```

`package_sizes.py` reads APK entries without printing their content: total APK bytes/hash/timestamp, raw and ZIP-compressed bytes by kind, and the 15 largest font/image entries. It reports an existing artifact exactly as found, so an older timestamp is not current-build proof. Compressed entry sums exclude ZIP/signing overhead and are not exact removal savings; compare rebuilt APKs after a change. Build the same variant for before/after, keep the first JSON and pass `--compare <first-json> --json <new-json>` on the second measurement. `releaseCheck` is a local shrunk development variant, not a signed store release or a promise of store download size. The tools measure the result; package choices belong to the importer/runtime consumer change.

**Packaging gotcha, verified 2026-10-25:** the first font after-build still packaged ten fonts although the verified import contained six. Compose 1.12.1's `CopyResourcesToAndroidAssetsTask.action()` uses `FileSystemOperations.copy`, which retains obsolete destination files (confirmed in the locally held plugin source and installed bytecode). `shared/build.gradle.kts` now clears only that task's declared generated output immediately before its full copy, after checking the expected build-directory path and refusing a symlink. It never cleans original/source folders. Use `--font-root` above to compare the APK's exact font set and SHA-256 values with the generated import; the corrected warm APK passed with six files. A Gradle script's `java` DSL name shadows a fully qualified `java.nio` reference, so this guard imports `java.nio.file.Files` explicitly. Measure the sizes again with the helper above when they matter; the figures of an earlier run are not kept here.

## Transport facts

- The common fetcher resumes after a cancel with the server's strong ETag. A stale validator makes a full 200 restart (the old prefix is truncated before the new validator is published), and a size mismatch is rejected from Content-Length before the existing target changes. These are local transport observations, not native background, installer publication or content-licence proof.
- Images stay a lower size priority than fonts: moving every image would save at most about 0.30 MiB of entry data while adding first-load availability work. Keep the default interface and essential reading fonts available offline and never silently substitute a missing selected face.
- The facts of the local server itself (loopback binding, no directory listing, the certificate, the gate) are in Quran_Resources's local publication page.

The originals and their manifests remain untouched. Further resource kinds, release baseline, native production-origin integration and public download launch remain in the [central backlog](../Descr/Features/Open/downloads_And_Settings.md). The font runtime kind, package exclusions and desktop offline recovery are built. [Asset delivery](../Decisions/asset_Delivery.md) owns the recovery contract; the [native download check](../../Live_Working/Owner_Checks/on_The_Phone.md) owns platform proof.
