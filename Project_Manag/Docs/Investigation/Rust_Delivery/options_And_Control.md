# Delivery options and control

Primary sources checked 2026-10-27. Hosting, executable format, trust and distribution are separate choices. A Rust crate becomes a device-compatible artifact through our build; a link to a crate is not an Android installer. The owner has authorised local experiments, not publishing releases or provisioning a service.

## Which kind of download fits?

| Payload | What the base app needs | Control and cost | Verdict for this project |
| --- | --- | --- | --- |
| Translation identities and derived index-input data | Existing search/verified parser, or an already installed native engine | Ordinary data download; exact originals remain authoritative. Build the disposable index on the target device. | Keep; useful regardless of engine delivery. |
| Android `.so` plus its native dependencies | A fixed adapter/loader compiled into the base app | Our server, signing keys, manifest and code; separate artifacts per ABI and compatible app/protocol version. Loaded native code has the app's privileges. | Keep as the direct-distribution prototype; not a general sandbox or a Play delivery route. |
| Signed full APK update | Android's package installer | We host/sign the APK. The OS owns installation, compatibility and user interaction. The entire app version is updated. | Keep as the conventional self-hosted release alternative. |
| Signed split APK | Android package sessions and compatible base/split packaging | Our hosting can replace a Play transport, but package/version/signing consistency and OS install UI remain. More moving parts than a fixed native pack. | Shelve until a split requirement justifies another proof. |
| Wasm module | A bundled Wasm runtime and explicit host interface | Portable compute and controlled imports are attractive; runtime overhead/size and crate compatibility need measurement. | Investigate for pure calculation plugins; not an established milli port. |
| Rust source/Cargo project | Compiler, Android toolchain, dependencies and an execution boundary | Useful for audit/reproducibility. Downloading source does not execute it; building on each phone adds a substantial toolchain and reliability burden. | Keep source availability; shelve compilation on the phone. Build Android artifacts on our build host. |

Android's [dynamic loading guidance](https://developer.android.com/privacy-and-security/risks/dynamic-code-loading) describes private/trusted storage and integrity checks, and recommends owning the infrastructure for remote code. [`System.load`](https://developer.android.com/reference/java/lang/System#load(java.lang.String)) accepts an absolute native-library path. Compatibility still depends on the crate, dependency, OS version and device. The [installed-app proof](native_Pack_Proof.md) establishes only the tested combination.

The Android 10 [execution restriction](https://developer.android.com/about/versions/10/behavior-changes-10#execute-permission) concerns `execve()` from writable app home directories. It must not be misread as proof that `System.load` is universally prohibited or universally allowed. The experiment loads a library in the existing app process; it does not download a CLI and launch it as a child executable.

Android documents [sessions](https://developer.android.com/reference/android/content/pm/PackageInstaller) and [`MODE_INHERIT_EXISTING`](https://developer.android.com/reference/android/content/pm/PackageInstaller.SessionParams#MODE_INHERIT_EXISTING) for adding splits. Its user-action rules are conditional: a normal installer cannot assume silent background APK installation simply by requesting it. We have not implemented this route. Our probe APK is installed by developer ADB; that step does not prove a production APK installer.

## Our host and GitHub

Our HTTPS server can distribute the artifacts and metadata. GitHub [releases](https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases) can carry binary assets and source archives, so they can be an optional mirror rather than our only installation authority. App execution format and ABI requirements do not change with the host.

Trust must come from our verified build and a trusted key/metadata root shipped with the app. A binary plus an unsigned hash from the same compromised endpoint does not establish authenticity. Pin release identity and payload hashes through authenticated metadata; never execute arbitrary upstream crate releases or treat a `latest` URL as an update decision. GitHub redirects and mirror failover require an explicit HTTPS transport policy; the existing-preview HTTPS proof (Quran_Resources, `Project_Manag/Docs/Investigation/Compression/compressed_Pack_Proof.md`) establishes neither.

No new hosting account, external release or production signing key was created. The follow-up uses the already configured protected preview and removes its temporary objects afterwards. Existing upstream clones remain reference inputs. A desktop Meilisearch server release is not the Android milli library we built.

## Which reusable tool belongs where?

| Tool | Documented role | What remains to prove | Verdict |
| --- | --- | --- | --- |
| Android loader + our narrow manifest | Load our known native ABI from an authenticated pack | Physical ARM64 device, current Android versions, release build, resilient installation/update lifecycle | Use for this bounded proof; keep small. |
| TUF, with Rust `tough` and `tuftool` | Authenticate update metadata and targets independently of transport | Android build/runtime, clock and offline policy, root bootstrapping, rotation/revocation and integration | Leading candidate for production update verification; not yet adopted. |
| Wasmi | Rust Wasm interpreter with fuel metering and support for constrained environments | Our Android integration, workload costs, allowed host imports and mobile crate fit | Candidate for a later small pure-compute experiment. |
| Extism / Chicory SDK | Wasm plugin host API; Extism points Android users to a Java runtime route | The linked SDK describes itself as experimental; no device or milli proof here | Shelve for this native milli delivery task. |

The [TUF specification](https://theupdateframework.github.io/specification/latest/) separates root, targets, snapshot and timestamp authority to resist update attacks, including rollback/freeze and key compromise. It authenticates files; it does not define our native loader or install format. [`tough`](https://github.com/awslabs/tough/blob/develop/README.md) is a Rust TUF client; `tuftool` generates/signs repositories (MIT or Apache-2.0). Despite its repository owner, it does not imply that our files must be hosted on AWS. The probe's single development key is not full TUF.

Verification must already exist in the base before the first optional native download. Our probe uses Android JCA for that bootstrap. Choosing Rust `tough` for the client would mean bundling an always-available verifier or proving another compatible bootstrap; it cannot safely verify its own first untrusted download. Select the client implementation after evaluating that base-size and maintenance tradeoff.

[`wasmi`](https://github.com/wasmi-labs/wasmi/blob/main/README.md) documents an interpreter, fuel and optional WASI support, with threads still tracked separately. [`Extism`](https://github.com/extism/extism/blob/main/README.md) points Android users to its [Chicory SDK](https://github.com/extism/chicory-sdk/blob/main/README.md), whose README calls it experimental and uses snapshot examples. These are upstream descriptions, not verified Android dependencies of this app.

Our milli build uses native LMDB mapping/locking and native dependencies. A `.so` cannot be fed to a Wasm interpreter. Porting the engine/storage to an appropriate Wasm environment is a separate feasibility and performance project; portable plugin technology alone does not establish that this engine works there.

## Distribution boundaries

Our loader/hosting can be independent of Play Feature Delivery. A build distributed through Play still has [Play's executable-code restriction](https://support.google.com/googleplay/android-developer/answer/16559646); serving the same `.so` ourselves does not change it. Preserve a bundled-engine/data-only or Play-delivered-code variant if Play remains a channel. This is independent of whether the UI uses Compose or Rust.

[F-Droid's inclusion policy](https://f-droid.org/en/docs/Inclusion_Policy/) requires FLOSS/build transparency and conditions executable downloads on explicit informed opt-in. Our own F-Droid repository is another distribution option, not automatic acceptance into its main repository or a replacement for our verification. No F-Droid submission is part of this experiment.

Outside-Play distribution also remains subject to the device OS. Google's [developer verification page](https://developer.android.com/developer-verification) currently describes a regional rollout on certified devices and wider expansion in 2027. It provides an outside-Play registration path and links an advanced sideload flow. The Android 14 emulator proof establishes neither that rollout's installer behavior nor complete independence from every Google component on certified phones.

For normal iOS App Store delivery, [guideline 2.5.2](https://developer.apple.com/app-store/review/guidelines/#software-requirements) restricts downloaded code that adds features. Bundled native code with optional content is the appropriate baseline; this Android investigation proves no iOS plugin exception.

## Selection after the proof

Keep Kotlin as default. For direct Android distribution, evaluate our signed native pack with TUF as the authentication layer before making a broader module catalog. Keep data packs compatible with either hosting path. Do not add Wasm, Extism, an on-phone compiler or APK split machinery merely to deliver the already working native engine. Engine quality, update trust, hosting and UI framework migration each need their own evidence, inshallah.
