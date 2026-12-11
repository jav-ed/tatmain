# Decision: optional Latin fonts

**Implemented 2026-10-25, after checkpoint `a7832ff`:** System, Figtree, Newsreader and every existing Arabic/script font remain available offline in the package. Only the reviewed upright Atkinson Hyperlegible, Lora and Literata copies became explicit downloads with their unchanged OFL notices. The [asset delivery decision](asset_Delivery.md) owns the recovery and replaceable-host contract; [hosting setup](../Setup/asset_Hosting.md) owns publication and transport evidence.

## Structure

The existing typography folder keeps font choices and drawing rules. Shared installation and verified font loading belong together in `core/fonts/`, because the app shell, font settings and downloads all need them. Platform-specific font construction mirrors that package. The settings controls stay in their existing files; no source move or broad refactor is needed.

```text
Quran_Assets, Code/Fonts/              # reviewed selection, generated font catalogue
Quran_Hosting, Code/Publication/       # immutable copies of the reviewed files
buildSrc/.../quran/build/             # catalogue/manifest validation and resource import
shared/src/commonMain/.../quran/
  core/fonts/                        # catalogue, verified families and availability
  core/design/typography/            # existing font choices and type rules
  core/design/components/fonts/      # shared recovery/use controls
  viewmodel/                         # settings validation and download wiring
shared/src/{androidMain,iosMain,jvmMain}/.../core/fonts/
                                     # families from the same verified font bytes
```

## Delivery and recovery

The generated catalogue records original pinned source addresses, lengths, SHA-256 and immutable object paths from the existing manifest and reviewed selection. **Owner clarification, 2026-10-25: fonts are delivered exclusively by our own service. Direct Google/upstream hosting is not permitted, even as an interim default.** The build replaces every delivery URL with our HTTPS publication base and rejects the upstream Google/GitHub hosts. Local development defaults to the real Caddy simulation at `https://127.0.0.1:18470`; the production origin remains an operator configuration before release. Font requests do not follow redirects. No failed request switches origin.

Licensing is handled internally. The normal font UI shows the face, size, Get/use actions and availability; it shows no licence agreement, provider/source address or legal explanation. Reviewed rights, provenance and original OFL notices remain in the maintained asset records and the installed pack. This presentation exception is for fonts; it does not silently change the requirements of translations or recitations.

Load installed fonts off the main thread and verify the exact bytes passed to the platform, including the accompanying licence. A newly chosen optional face must already be verified. Preserve an older saved choice when its copy is missing: the app shows recovery in its declared bundled interface face before drawing any reading content in that choice. Get or an explicit bundled replacement resolves it. An active face cannot be removed through another download screen without first choosing its replacement.

## Built behavior

- Each family uses the existing `DownloadCenter`, `PackInstaller`, verified file receipts and resumable queue. Original font and OFL notice are one pack. The font UI shows its size and Get, with legal/provenance details handled internally; opening settings never starts a transfer.
- `FontLibrary` loads installed copies off the main thread, verifies the exact font/notice bytes and constructs synchronous platform families. Available rows preview the real face. Unavailable rows state the size and Get to preview in the current interface face. Downloading does not change a choice; the explicit Use action names interface or translations.
- The stored enum names remain unchanged. Missing/corrupt selected faces block reading in the declared Figtree recovery page. Get retains the old choice; Figtree/System buttons explicitly replace it. An incomplete recovery can still be cancelled offline.
- Active downloaded faces are protected centrally, including from the generic Downloads page. Choose a replacement in Fonts, wait for its saved settings, then remove the old family. The old saved face stays protected until persistence acknowledges the replacement. Bundled faces cannot be removed.
- Installed files remain under the platform's existing app-owned download root across app updates. Latin fonts receive no app thanks/credits entry or du'a; the original notices travel with the files. Source provider and delivery origin remain separate.

## Platform implementation and limits

Desktop and iOS use Compose's Skia byte-array font API with explicit variable weights. The cached `ui-text-desktop` **1.12.1** source supplied this signature; `FontVariation.Settings(FontVariation.weight(...))` is required, rather than passing a `FontWeight` as a setting. Android's [`AndroidFont` API](https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/ui/ui-text/src/androidMain/kotlin/androidx/compose/ui/text/font/AndroidFont.android.kt) provides the blocking loader. Android uses a disposable copy of the verified bytes in its **private cache**, never the original/downloaded path: API 26+ constructs a typeface from the open descriptor after unlinking its temporary name; API 24/25 uses the private file before its immediate deletion, matching Android's pre-variable-font compatibility path. Android's minimum is **24**, not 26. The initial attempt to pass a byte buffer to `Typeface.Builder` was rejected by compilation and replaced, without changing the minimum SDK.

Linux cannot prove Android typeface rendering or iOS bindings. iOS still has no download root wired in its existing app host; that platform explicitly offers bundled choices and recovery rather than claiming an unavailable download. Its font loader and the existing Darwin/root/backup integration need the first Mac build. Native checks are in [Owner checks](../../Live_Working/Owner_Checks/on_The_Phone.md); these limitations do not block the Android/desktop implementation.

## Reproduce the UI walkthroughs

Use the headless helper with `--script` pointing to `.agents/skills/app-skills/Code/Preview/Flows/font_Downloads.txt`, `font_Recovery.txt` or `font_Removal.txt`, and choose an output directory. Pass `--font-host <experiment>` for actual Caddy HTTPS font downloads, as shown in [hosting setup](../Setup/asset_Hosting.md); without it, held original bytes exercise the same installer locally. Originals are not changed. The removal flow installs the font before a fresh app/store starts, then uses an offline fetcher, covering startup reuse of persistent receipts and bytes. Hand-driven-clock scripts need `wait` to advance sheet/navigation animations; `sleep` lets background file/persistence work run.
