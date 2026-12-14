# Device workflows across the Android skills

Keep the existing skills. Use the Android CLI skill for the tool and its current command syntax, app-skills for running a device session, and mobile-app-quality for what counts as proof. Keep Tatmain-specific facts in the [project override](../../Setup/App_Skills/linker_App_Skills.md). The skill-writer rule of thumb is useful here. Put the everyday path at the top, explain the unusual cases behind links, and put repeatable decisions in code.

## Recommended order

| Priority | Owner | Change | Acceptance check |
| --- | --- | --- | --- |
| 1 | app-skills, Device | Share one target resolver for taps and holds. Default to the expected app window, an exact label, a visible center and an unambiguous actionable target. Make prefix matching and system windows explicit. | A system Home key, a hidden match and a second matching label cannot hijack an action. A text child of a clickable row still works. |
| 2 | app-skills, Device | Share the install and verification path between one-off builds and live updates. Establish the device, Android user, application ID, certificate, version and existing install identity before touching the device. Verify installed bytes afterward. | A wrong signer, downgrade or different device stops before install. An update preserves the install time and UID. No automatic uninstall. |
| 3 | app-skills, Device and the project test runner | Scope cleanup to the session that owns a device or worker. Extend the existing lease for read-only emulator sessions. Handle termination before releasing the build lock. | A second session keeps its emulator. Interrupted test runs stop their own worker before another build can start. |
| 4 | mobile-app-quality, Proof | Add a short checklist for changes to launch or identity. Link to it from the existing lifecycle and startup pages. | Cold and warm launch through the selected component, existing pins, default restoration, upgrade, direct links and an existing notification are distinguished. |
| 5 | Android CLI and app-skills entry pages | Link from the raw CLI commands to the app workflow by skill name. Replace the stale task skill name and separate direct route launches from launcher launches. | An agent can choose the right command without reading all device operations. |

## Why these changes matter

### Identifying a control

The entry point for listing text normally shows application windows. The lookup used for a tap searches all windows and returns the first matching node with a center. In a read-only check with synthetic layouts, duplicate labels, duplicate prefixes, a hidden exact match and a system match all selected the first candidate. The existing typing helper already checks focus and visibility. Reuse that approach and check the window again immediately before input. A user-approved system permission dialog needs its own explicit target.

### Updating a real phone

The single-build helper verifies the installed APK hash. The live helper uses a separate install path. A single operator command should take the serial, user and APK and return the verified installation identity. For a split install or signing-key rotation, stop with an explanation unless the verifier understands that case. A separate project hook can compare the inventory of downloaded audio. The generic helper should know nothing about Tatmain’s folders.

The Android user matters on a multi-profile Samsung. Package discovery over every profile can print a permission error even when the owner’s installation is accessible. Resolve the intended user once and apply it consistently to package checks and install.

### Session ownership

The basic emulator stop command iterates through all emulators. The existing session lease already checks ownership. Make it easy to find, offer a read-only flag for experiments, and let normal operation stop just the acquired device. Keep a whole-session exclusive build lock optional where memory and isolated outputs permit safe overlap.

The [project test runner](../../../../Code/Development/Testing/run.py) starts Gradle in a new session. Its timeout and keyboard interrupt paths stop the worker. A terminated parent can leave the worker running after the lock is released. Route termination through the same bounded cleanup and preserve a final status for the caller. A wrapper exit alone cannot establish the result of the tests.

### Launch evidence

Starting a known activity is useful for opening a particular page. It bypasses the selected launcher entry. The [Tatmain launcher check](../../Setup/App_Skills/Device_Checks/linker_Device_Checks.md) verifies the enabled alias and can open that exact component. A package-only launch failed on the Samsung even though the resolved component opened successfully. Count the enabled entries, confirm what opened, then check placement separately on the launcher. Screenshots alone cannot prove persistence.

## Maintenance boundary

Keep the phone safety rules and the owner’s approval requirements in their existing homes. The generic skills can link to the project’s override mechanism. Avoid copying this case study, serial numbers, icon names or per-app routes into shared instructions. Test changes locally before distributing them through the skill owner.
