# Investigation: Android CLI

*The `android` command-line tool from Google. This is the tool, not the skills repo: the skills are judged in [Android skills](android_Skills.md), and one of them (`android-cli`) is only the manual that teaches an agent how to use this tool.*

**Verdict: keep.** Installed on 2026-10-08, version 1.0.16500706. It gives an agent eyes and hands on a running Android device: install and launch an APK, take a screenshot with numbered UI elements, read the on-screen layout as JSON, and search the official Android docs offline. Every one of those worked against our Pixel_8a emulator on the first try. It is for the Android side only: it cannot help with iOS, and it does not create Kotlin Multiplatform projects.

## Install

Install command: see [Required tools](../../Setup/required_Tools.md). The official script was read in full before running. It downloads one binary from `dl.google.com` into `~/.local/bin/android` (5 MB), edits a shell profile only if that folder is missing from `PATH` (it was not), then unpacks the real tool into `~/.android/bin/`. 

The first call printed the heading of the Android SDK terms while unpacking. Later calls ran without any prompt, and nobody accepted anything on the owner's behalf. The owner should read those terms once.

## The one thing to remember on this machine

The CLI looks for the SDK in `~/Android/Sdk`, which does not exist here. Our SDK is in `/home/jav/Progs/Android`, so every call needs `--sdk=/home/jav/Progs/Android` (or `ANDROID_HOME` set). Without it `android info` happily reports the wrong path. The machine facts live in the javPc environment page of the `app-skills` skill.

## What we ran against the demo app (2026-10-08)

| Command | Result |
| --- | --- |
| `info` | Prints SDK path, version. Correct once `--sdk` is given. |
| `emulator list` | Lists `Pixel_8a`. |
| `run --apks=<apk>` | Installed with a delta patch (71 KB instead of 8.7 MB, 99 % saved) and launched the app. |
| `describe --project_dir=<repo>` | Ran Gradle for us and printed the debug APK path. It reports `release` as not built yet. |
| `screen capture --output=<png>` | Plain screenshot, same as `adb exec-out screencap`. |
| `screen capture --annotate` | Draws numbered boxes (`#1`, `#2`) around detected text and icons. Worked well: it labelled every word of an Android system dialog. The numbers can be passed to `screen resolve` to turn `#14` into tap coordinates. |
| `layout --pretty` | Returns only the system windows (clock, status icons). Compose text is not interactive, so it is hidden by default. |
| `layout --full --pretty` | Returns our app window too: `window-title: Quran`, type `APPLICATION`, with the text `Quran`. Use `--full` for anything made with Compose. |
| `docs search "<keywords>"` | First use downloads the offline Knowledge Base and indexes 5319 articles, then answers in a second. Results are `kb://android/...` links, opened with `docs fetch`. |
| `skills list` | Lists the 25 skills of the [android/skills](android_Skills.md) repo. |
| `create --list` | One template only: `empty-activity` (Compose, AGP 9). It is a native Android project, not Kotlin Multiplatform, so it does not replace our scaffold. |

`layout` installs a small instrumentation server on the device the first time (it said so). `run` and `describe` call our Gradle wrapper, so they use the same JDK rules as a normal build.

## Not run, and why

- `init`: writes default skills and configuration into user folders. Not needed, the skill is already in the repo.
- `completion`: edits the shell profile.
- `auth`, `device`: Google account login and reservations of remote physical devices. Nothing here needs them.
- `studio`: talks to a running Android Studio (find usages, render Compose previews). No Studio instance was running, so it stays untested.
- `sdk install`, `update`: not needed now. SDK platform 37.0 is already installed.

## Limits seen on this machine

- The windowed emulator crashed on the X display (GPU/DRI3 error). The headless one (`-no-window -gpu swiftshader_indirect`) works, but the System UI showed an "isn't responding" dialog while the machine was under load. A physical phone avoids both problems and is the better test for Arabic text rendering later. `scrcpy` is already installed for mirroring a phone.
- A device serial must be passed with `--device` once more than one device is connected.

## Related

- How to run the demo end to end: [Android setup](../../Setup/android_Setup.md) (written next).
- The agent-facing manual: [android-cli skill](../../../../.agents/skills/android-cli/SKILL.md) and its `references/interact.md`, which the skill demands be read before `layout` or `screen`.
