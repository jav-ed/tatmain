# Investigation: building and publishing for iOS from Linux

*Can we build the iOS app, put it in the App Store and hand it out like an APK, without owning a Mac? Checked online on 2026-12-17. How we build today is in [iOS setup](../../Setup/Ios/linker_Ios.md), publishing in [App Store](../../Release/app_Store.md).*

**Verdict: build locally on Linux with omarchy-apple-dev, test on the owner's iPhone, publish to the App Store; no APK-like route for readers.** Apple's own tools (Xcode) run only on macOS, but a community toolchain now does every Mac step on Linux, including linking a Compose Multiplatform app on our exact versions. A cloud Mac stays the fallback if it breaks.

## Building on Linux: omarchy-apple-dev

[`joshuaswarren/omarchy-apple-dev`](https://github.com/joshuaswarren/omarchy-apple-dev) (MIT, about 2000 stars, active in 2026-12) builds, signs, installs and uploads iOS apps from Arch-based Linux on x86_64, with no Mac and no Xcode installed. It wraps `xtool` (a Linux stand-in for Xcode's build), the Swift toolchain, `pymobiledevice3` (talks to the iPhone over USB) and `rcodesign` (Apple-style signing).

- **Our stack is its tested case.** Its `kmp/` folder links the iOS framework of a Kotlin Multiplatform project, which Gradle refuses to do on Linux. Verified by its authors on x86_64 Arch with Kotlin 2.4.21 and Compose Multiplatform 1.12.x, run on an iPhone under iOS 27. We use Kotlin 2.4.21 and Compose Multiplatform 1.12.1 on Manjaro x86_64.
- **What it needs once:** the `Xcode.xip` file downloaded from Apple with a free Apple Account (it only takes the iOS SDK out of it, about 3 GB used), Swift 6.4 from the AUR, a JDK, and on the first KMP link about 0.9 GB of Kotlin/Native parts.
- **The steps:** `install-toolchain.sh` once; then `kmp/build-app.sh --device` links our `Shared` framework (`--dynamic`, since a static Compose framework fails on duplicate Skia symbols), converts `iosApp.xcodeproj` with `tools/xcodeproj2xtool.py`, builds the `.app` and copies the Compose resources in; `xtool install` or `device-run.sh` puts it on the plugged-in iPhone. `device-run.sh --console` streams the app's log, `--lldb` attaches a debugger, `--symbolicate` reads crash reports.
- **Limits:** the Linux build has no debug info (optimized only), so the debugger sees little of the Kotlin code; logs and crash reports work. `Info.plist` must keep `CADisableMinimumFrameDurationOnPhone`, or Compose stops the app at launch.
- **Signing on our own iPhone:** a free Apple Account signs for 7 days, then the app must be installed again. The paid membership signs for a year and adds TestFlight.
- **Upload:** `ship.sh --upload` with an App Store Connect API key builds the release `.ipa`, signs it, checks it and uploads it to TestFlight. Its authors report Linux-built apps (NetNewsWire, Mastodon, IceCubes) as `VALID` in App Store Connect. Submitting for review stays a click in the browser.
- **Simulator on Linux:** [`x86sim/x86sim`](https://github.com/x86sim/x86sim) (GPL-3.0) runs Apple's iOS 27 simulator on an x86 Linux PC and builds such a KMP project with `x86sim dev build`. Younger; try it after the phone works.
- **Caveat:** Apple's Xcode licence allows its SDK on Apple-branded computers. Using it on Linux is a grey area that the project and its users accept; Apple has not acted against it so far that we know of.

Not usable for us: Darling (a macOS layer for Linux; Xcode does not run in it), and macOS in a virtual machine (Docker-OSX, OSX-KVM), which is slow, breaks with updates and is against Apple's licence more clearly than the SDK route.

## Fallback: the Mac step in the cloud

Only for when the Linux route breaks, or for a clean release build. Each check means a push and a wait, so not for daily work.

1. **GitHub Actions macOS runners.** Standard hosted runners are free and unlimited for public repositories, and `jav-ed/tatmain` is public. Images carry Xcode 27 (generally available since 2026-10). Larger and XL runners are always billed. One workflow builds, signs with an App Store Connect API key kept as a repository secret, and uploads to TestFlight. This sits beside our Woodpecker CI, which has no macOS runner.
2. **Codemagic.** 500 free macOS M2 minutes a month on a personal account (not on a team), then about 0.095 USD a minute.
3. **A rented cloud Mac** (MacinCloud, Scaleway, AWS EC2 Mac and others), paid by the hour or month, or **a used Mac mini**, a one-time cost.

## What publishing needs

- **Apple Developer Program**, 99 USD a year. An individual enrollment shows the owner's legal name as the seller in the App Store; an organization enrollment needs a D-U-N-S number and shows the organization's name. Nonprofits can ask for a fee waiver.
- An Apple Account with two-factor sign-in, the app record in App Store Connect with our bundle id `com.javedab.tatmain`, a privacy page and the store screenshots (from the simulator in the cloud or from the iPhone).
- **The iPhone is not required to publish**, but with the Linux route it is our test device: builds install on it over USB, and TestFlight builds too.

## Is there an APK-like route?

No ordinary one. An iPhone runs only apps signed by Apple's chain, and there is nothing like "allow unknown sources". An `.ipa` on GitHub installs only on the iPhones its signature names; a reader could re-sign it with their own Apple Account through AltStore, SideStore or Sideloadly, but that needs a computer and lasts 7 days, so it is not a way to reach readers.

- **Ad-hoc and development builds** install on up to 100 registered iPhones per year (paid account), for testers only, not for the public.
- **Free Apple Account sideloading** (Xcode, AltStore, SideStore, IPAForge on Linux) signs for 7 days and about 3 apps; fine for the owner's own tests, useless for readers.
- **Web Distribution in the EU** (iOS 17.5 and later, EU users only) lets a developer offer the app from their own website, notarized by Apple. Since 2026-10-01 it costs a 5 % Core Technology Commission on sales, which is nothing for a free app. But only an organization may apply, and it must meet one of: Apple fee waiver as a nonprofit, a low-risk Dun & Bradstreet rating, a stock listing, venture capital from a listed fund, a 1 million USD standby letter of credit, an audited financial statement from the last three years, or two years of membership plus an app with over one million first annual installs. An individual like us does not qualify today. The same holds for running an alternative app marketplace.
- **Alternative marketplaces** (AltStore PAL and others, EU, also Japan and Brazil): we could list the app in one, still notarized by Apple, under the same Apple Developer membership. It reaches only those regions and few readers have such a store installed.
- **TestFlight public link**: up to 10 000 testers, builds expire after 90 days. A beta channel, not a release.

So for iOS the App Store is the real door; the small APK plus downloaded assets idea still works inside it, since the app may download its own data after install.

## Sources

- Apple, [Web Distribution in the EU](https://developer.apple.com/support/web-distribution-eu/) and [Operating an alternative app marketplace in the EU](https://developer.apple.com/support/alternative-app-marketplace-in-the-eu/) (read 2026-12-17)
- Apple, [EU changes of 2026-08](https://www.apple.com/newsroom/2026/08/apple-announces-changes-for-apps-in-the-european-union/), [membership comparison](https://developer.apple.com/support/compare-memberships), [enrollment](https://developer.apple.com/programs/enroll/)
- GitHub, [hosted runners](https://docs.github.com/en/actions/reference/runners/github-hosted-runners), [Xcode 27 image GA](https://github.blog/changelog/2026-10-16-xcode-27-runner-image-generally-available/)
- Codemagic, [pricing](https://docs.codemagic.io/billing/pricing/)
- Linux toolchain: [omarchy-apple-dev](https://github.com/joshuaswarren/omarchy-apple-dev), its [KMP guide](https://github.com/joshuaswarren/omarchy-apple-dev/blob/main/kmp/README.md) and [PR 134](https://github.com/joshuaswarren/omarchy-apple-dev/pull/134), [xtool](https://github.com/xtool-org/xtool), [x86sim](https://github.com/x86sim/x86sim)
- Cloud build logs: [KMP, a cloud Mac and TestFlight](https://dev.to/nesimrazon/shipping-an-iphone-app-without-a-mac-kotlin-multiplatform-a-cloud-mac-and-testflight-2jgc), [ios-builder](https://github.com/MobAI-App/ios-builder), [uploading an .ipa without Xcode](https://www.onestore.so/en/blog/upload-ipa-app-store-connect-without-xcode)
