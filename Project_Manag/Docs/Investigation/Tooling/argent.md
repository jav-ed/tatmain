# Investigation: Argent

*Argent by Software Mansion (`software-mansion/argent`, npm `@swmansion/argent`): a toolkit that lets an agent drive iOS simulators, physical iPhones, Android emulators and devices, TVs and Electron apps. Checked on 2026-10-08 at version 0.27.0 (repo pushed the same day, about 3000 stars). The Google tool for the same Android job is judged in [Android CLI](android_Cli.md).*

**Verdict: shelve for Android, adopt when the Mac arrives.** On this Linux machine everything it does for Android, the Android CLI and `adb` already do, and Argent adds a helper app on the phone, bundled closed-source binaries and on-by-default telemetry. Its real value for us is what the Android CLI cannot do: drive an iOS simulator or an iPhone with the same commands, record and replay UI flows, and diff screenshots. That starts to matter once iOS can be built, which needs a Mac.

## What it is

An MCP server plus a CLI (`argent tools`, `argent run <tool>`) with 77 tools, and 18 skills that teach an agent to use them. The tools cover tap, swipe, type, screenshot, element tree (`describe`), launch, install, permissions, screen recording, screenshot diff, recorded flows in YAML, and profiling. Of the 77, 21 are for React Native only (Metro, Hermes, React profiler) and do nothing for a Compose app. Source code is Apache-2.0. The `simulator-server` and iOS accessibility binaries it ships are closed source, licensed only for use inside Argent. Telemetry is on by default and is switched off with `DO_NOT_TRACK=1` or `argent telemetry disable`.

**It does not need MCP.** The owner dislikes MCP servers because their tool lists eat context. `argent run <tool>` calls any tool from the shell, which is how we tested it below, so no MCP registration is required. Its skills, however, name MCP tools, so they would need rewording to `argent run` before we use them.

## How we tested it without installing it

On `javPc`, without `argent init` (which per its docs installs the package globally, registers an MCP server in editors and copies skills, rules and agent files into the workspace):

```bash
mkdir argent_trial && cd argent_trial
npm install --ignore-scripts --no-audit @swmansion/argent@0.27.0
export DO_NOT_TRACK=1 HOME=<an empty folder>   # keeps its config files out of the real home
node_modules/.bin/argent tools                 # lists the 77 tools
node_modules/.bin/argent run list-devices
node_modules/.bin/argent run describe --udid <serial>
node_modules/.bin/argent run screenshot --udid <serial> --out shot.png
node_modules/.bin/argent server stop
```

Results on the Samsung SM-S926B with our demo app: `list-devices` found the phone, `describe` returned the Compose screen as `ComposeView` with `StaticText "Quran"` and screen-relative coordinates, `screenshot` took about 3.5 seconds. Nothing failed. Linux needs glibc 2.39 or newer for its bundled binary, `javPc` has 2.42.

## What it did to the phone

It installed its own app `com.argent.androiddevtools` 0.1.0 (only the INTERNET permission, no accessibility service), copied Android Studio's `screen-sharing-agent` into `/data/local/tmp/.studio` and ran two helper processes. We removed all of it with `argent run stop-all-simulator-servers`, `argent server stop`, `adb uninstall com.argent.androiddevtools` and `rm -r /data/local/tmp/.studio`, and checked the phone afterwards. The Android CLI's `run` also leaves two small Google deployer jars in `/data/local/tmp`, which are its install cache.

## Why we did not copy its skills into `.agents/skills`

The skills are not stand-alone. `argent-device-interact` tells the agent to follow a `tapping_rule` from the `argent.md` rules file that `init` writes, and to call MCP tools by name. Copied alone they point at things that do not exist, and they overlap the `android-cli` skill for the Android jobs. The skill list worth taking later, from the same package: `argent-device-interact`, `argent-android-emulator-setup`, `argent-ios-simulator-setup`, `argent-ios-device-setup`, `argent-ios-device-interact`, `argent-test-ui-flow`, `argent-qa-flows`, `argent-create-flow`, `argent-screenshot-diff`. The other nine are React Native, TV, design-review or profiling skills we do not need, except `argent-screen-recording` and `argent-settings-permissions`, which are generic and may be worth taking later. Note that one skill mentions delegating to sub-agents, which this project forbids.

## When to adopt, and what to decide first

- **Trigger:** the first iOS build on a Mac, or when we want recorded UI flows or visual diffs of the Arabic text layout.
- **Owner decisions then:** global install or the committable `--local` mode (which adds a `package.json` to a Gradle repo), whether `init` may write its rules and MCP config, and keeping telemetry off (`--no-telemetry`).
- **Read first:** where `init` writes its rules, because this project uses `AGENTS.md` and not `CLAUDE.md`. This was not run, so it is unknown.

## Not tested

iOS (no Mac), emulator boot through Argent, recorded flows, screenshot diff, screen recording, `argent init`, and the physical iPhone path.

## Related

- The clone `Repos/argent` (shallow, large because of videos) is listed in [External reference repos](../../Setup/repos_List.md).
- The Android alternative that is already installed: [Android CLI](android_Cli.md).
