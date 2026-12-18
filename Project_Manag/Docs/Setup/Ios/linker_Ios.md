# Setup: iOS

*The iOS app is built on this Linux machine with no Mac: omarchy-apple-dev links our Kotlin into `Shared.framework`, builds the Swift app around it, signs it and installs it on a plugged-in iPhone. Status on 2026-12-17: all iOS Kotlin compiles and the app builds (`iosApp.app`, 87 MB); it has not yet been installed or run on the phone. Why Linux and which options were weighed: [iOS from Linux](../../Investigation/Tooling/ios_From_Linux.md). Publishing to the App Store: [App Store](../../Release/app_Store.md).*

## The loop

The commands and how to set up a machine are the `app-skills` skill's page "iOS on Linux". In short, from the repository root:

```bash
uv run .agents/skills/app-skills/Code/Build/ios_app.py status    # Swift, iOS SDK, sign-in, iPhone
uv run .agents/skills/app-skills/Code/Build/ios_app.py check     # after any change to shared or iOS code
uv run .agents/skills/app-skills/Code/Build/ios_app.py build
uv run .agents/skills/app-skills/Code/Build/ios_app.py install
```

Run `check` after changing shared code even when the work is for Android: the Android build never compiles the iOS source sets.

## What is set up on javPc

- **Toolkit:** `Repos/omarchy-apple-dev` (reference clone, [repos list](../repos_List.md)); xtool, `rcodesign`, `ipsw` in `~/.local/bin`, pymobiledevice3 in `~/pymobile3-venv`.
- **Swift 6.4.4** through mise, without sudo, with the library aliases in `~/.local/lib/curses-narrow-compat` (`tools.swift_bin` in `app_skills.toml`). The debugger (`lldb`) still lacks `libpython3.9`; logs and crash reports do not need it.
- **iOS SDK 27.3** from `Xcode_27.3.xip`, registered as `darwin`. Keep that `.xip`: Apple says 27.3 is the last Xcode offered as `.xip`, and the installer cannot read the newer `.aea` yet.
- **Apple sign-in:** the owner's free Apple ID, personal team `ZZ5L6CW85Y`, token in `~/.config/xtool/data` (private to the user), valid until 2027-12-17. A free Apple ID signs the app for 7 days per install.

## Pages

- [How the pieces fit](how_The_Pieces_Fit.md): the Xcode project as the one source of the iOS settings, the `Shared` framework (static on a Mac, dynamic on Linux and why), `Config.xcconfig` and the bundle id, the `Info.plist` key Compose needs, the generated xtool package in `Scratch/`, building on a Mac instead, and what to check on the phone (app icons, the adapters that never ran). Read it before changing anything in `iosApp/` or the framework declaration.
