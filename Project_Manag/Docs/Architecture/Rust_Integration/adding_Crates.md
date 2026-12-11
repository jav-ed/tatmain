# Adding another Rust crate through JNI

Use this guide when an assigned app capability could reuse a Rust crate. The owner [kept handwritten JNI](../../Decisions/rust_Interop.md) on 2026-10-29; UniFFI is deferred. Reuse the existing approach while proving each new crate independently. This project-specific guide does not make every crate mobile-compatible or authorise unrelated feature migrations.

Normal evaluation is covered here. Read [JNI boundary detail](Detail/jni_Boundary.md) only when implementing/debugging signatures, resource ownership, error conversion or source ranges. Read [owned delivery](owned_Delivery.md) only when the capability needs an optional native pack.

## Repeatable path

1. **Define the capability and baseline.** Name the existing Kotlin/platform contract or missing behavior the crate supplies. Preserve the working path while evaluating. Identify which work stays with platform UI, audio, sensors, permissions and lifecycle. Existing feature contracts and the central backlog remain authoritative.
2. **Inspect and pin the dependency.** Record the crate/version or source revision, licence, chosen features and Cargo lock. Check actual Android/NDK/API/ABI support, filesystem/threading assumptions, C/C++ dependencies and any runtime network/model requirements. Start with the smallest useful features. The [Android build guide](android_Builds.md) owns the exact toolchain/target commands and learned dependency failures; a desktop compile is not mobile support.
3. **Build a capability-specific adapter.** Keep the crate's core API behind a small Rust `cdylib` and matching Kotlin bridge. Give the library and Kotlin classes their own capability names; do not register a new crate against `quran/milli/JniBridge`. A Rust adapter can link multiple crates; do not model every Cargo dependency as a separately downloaded app. Inventory any actual dynamic dependencies.
4. **Keep work and ownership explicit.** Send a complete operation or bounded batch across JNI. Prefer bounded primitive/bulk results for hot paths; count conversions and copies. Define who owns every handle/buffer, when it closes and how concurrent use is protected. Choose locking for the crate's contract; the milli example's registry-wide mutex is not a universal concurrency design. Dispatch blocking work off the UI thread. Define cooperative native cancellation if needed; a Kotlin coroutine wrapper alone does not interrupt Rust.
5. **Prove correctness and the full cost.** Compare identical inputs/results with the relevant baseline, then measure cold/open/import/reopen time, complete call/conversion latency, allocations/GC, resident memory, storage and artifact size as appropriate. Preserve hard failures for an explicitly selected native capability. Do not supply a Kotlin result after native failure unless a separately approved contract says so.
6. **Choose packaging for this capability.** Bundled code with optional data and downloaded native code are separate choices. Reuse [owned delivery](owned_Delivery.md) for the latter: fixed base-host API, authenticated metadata/files, ABI compatibility, private storage and explicit selection. A downloaded library must match the already shipped adapter; changing its server filename does not add callable Kotlin methods. Source delivery/phone compilation is not the proven route.
7. **Record and hand over the result.** Put the dated outcome in the feature's owning documentation and add a short route here only for a reusable learning. Report build/static/runtime separately for each target. Production integration follows the evidence; JNI selection alone does not establish a benefit from the new crate.

## Working examples to reuse

Inspect the relevant example rather than copying milli-specific schemas or performance claims:

| Need | Existing source or operation |
| --- | --- |
| Rust JNI exports, checked handles, exception boundary and compact results | [bindings.rs](../../../../Code/Development/Milli_Prototype/Rust/src/bindings.rs) |
| Matching Kotlin declarations, explicit absolute-path load and result decoding | [Native.kt](../../../../Code/Development/Milli_Prototype/Kotlin/Native.kt) |
| `JNI_OnLoad`/`RegisterNatives` retaining an existing core implementation | [Delivery adapter](../../../../Code/Development/Milli_Delivery/Native/src/lib.rs) |
| Locked Cargo/NDK build environment | [Native build helper](../../../../Code/Development/Milli_Prototype/Tools/native.py) and [delivery toolchain check](../../../../Code/Development/Milli_Delivery/Tools/artifacts.py) |
| Shared build slot and idle-emulator requirement | [Build guard example](../../../../Code/Development/Milli_Delivery/Tools/context.py); use the existing app-skill build helpers instead of adding another lock |
| Source-owned pack protocol and release-like component | [Delivery runner](../../../../Code/Development/Milli_Delivery/readme.md); `uv run Code/Development/Milli_Delivery/Validation/run.py --help` |

`uv run Code/Development/Milli_Prototype/run.py --help` lists the search comparison operations. Those runners are engine-specific examples, not a generic crate generator. Resolve machine paths through the existing `app-skills/Code/machine.py`. Check a fresh crate's dependency graph instead of inheriting milli's `heed` patch, LMDB features, C++ runtime or match-array layout without need. The pinned dependencies proved by one example are not a recommendation to upgrade or add them to every adapter.

For a new isolated feature, this is a starting layout, not a scaffold already created:

```text
Code/Development/<Capability>_Prototype/
├── run.py        # uv entry point and --help
├── Rust/         # Cargo manifest/lock, native core and thin JNI adapter
├── Kotlin/       # bridge and isolated comparison harness
└── Tools/        # build, inputs, measurement and evidence operations
```

Create only the parts needed. Generated libraries, input copies, build logs and private development keys stay under ignored Scratch. New reference clones belong in ignored Repos and its existing repo list. Keep the original measured milli sources/artifacts intact for their deferred physical proof; extend a separate feature adapter instead of invalidating that evidence.

## JNI contracts to carry forward

- **Lifetime:** do not expose unchecked native pointers as caller-controlled handles. Reject invalid/closed handles, and prevent close from freeing resources used by an in-flight operation. Document buffer ownership and whether returned data is copied.
- **Threads:** a `JNIEnv` is thread-local. Worker/callback code needs correct JavaVM attachment and reference lifetimes; the synchronous milli proof does not establish an asynchronous callback design. Do not retain local references beyond their JNI frame.
- **Errors:** validate arguments and ABI/schema bounds. Return descriptive phase/error codes and non-sensitive expected/actual details. Translate recoverable Rust errors and unwind-capable panics at the boundary; never allow an unwind into Java. An aborting panic or native crash can still terminate the process, as [Rust's catch_unwind documentation](https://doc.rust-lang.org/std/panic/fn.catch_unwind.html) explains. This is not a sandbox. Keep source/query text out of errors, panic hooks and archived evidence. The example's broad redacted error is not a finished product error taxonomy.
- **Names and schema:** keep Kotlin declarations, JNI signatures and result versions in agreement. `RegisterNatives` still depends on the class/method names it registers. Preserve the exact required names under R8 and verify execution of the shrunk build, not only its mapping.
- **Text:** UTF-8 byte offsets are not Kotlin UTF-16 offsets. A text-related adapter must prove the required conversion/projection and resolve results to unchanged verified source text. Do not generalize search's derived-key folding into permission to alter originals.

## Evidence handoff

Record crate/source/lock identity; selected features; Rust/NDK/min-API/ABI; adapter/schema and ownership contract; exact runner commands and artifact hashes; baseline/correctness/performance findings; and each target's build/static/runtime status. List remaining product integration and device work where the feature is tracked. Keep a single authoritative measurement page and link it from the skill.

The existing [ARM64 validation](../../Investigation/Rust_Delivery/Validation/linker_Validation.md) remains static evidence with native phone execution deferred. iOS needs a separate platform binding and Mac proof. Neither result can be inferred for a new crate from the x86-64 JNI example.
