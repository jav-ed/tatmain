# App Store: how the iOS app reaches readers

*The App Store is the only way the iOS app reaches readers: an iPhone has nothing like Android's APK from a website, and an `.ipa` on GitHub installs only on the phones its signature names ([why](../Investigation/Tooling/ios_From_Linux.md#is-there-an-apk-like-route)). Everything here runs from Linux, no Mac: the build and the upload with the toolkit of [iOS setup](../Setup/Ios/linker_Ios.md), the rest in the browser. Nothing of this is done yet; the app has not run on an iPhone.*

## What it needs

- **Apple Developer Program, 99 USD a year.** Joined as an individual, the owner's legal name shows as the seller in the App Store; joined as an organisation, the organisation's name shows, and Apple asks for a D-U-N-S number first. The free Apple ID used today only signs the app for the owner's own phone, 7 days at a time. Which way to join is the owner's choice.
- **The app record** in App Store Connect (Apps, New App), created once by hand: the API cannot create it. Bundle id `com.javedab.tatmain`, the same as the Android package.
- **An App Store Connect API key** (Users and Access, Integrations, a team key with the App Manager role): a `.p8` file, its Key ID and the Issuer ID. The `.p8` is a secret: it goes into fnox (the `secrets` skill), never into git; the upload reads it from there.
- **The store page:** screenshots (from the phone or a simulator), the description, a privacy policy link and Apple's privacy questions ("data not collected" fits our principle that nothing about the reader leaves the phone), the age rating.

## The way through

1. **Build and sign the release** on Linux: the toolkit's `ship.sh --upload` with the key's three values builds the release `.ipa`, creates the distribution certificate and App Store profile, signs it, checks it offline and uploads it. The toolkit's authors report Linux-built apps accepted as `VALID`; for us it is untried. Read the toolkit's `docs/SHIPPING.md` before the first run.
2. **TestFlight:** the upload appears there after Apple's processing (minutes to tens of minutes). The owner and invited testers install it through the TestFlight app; a public link takes up to 10,000 testers, and a TestFlight build expires after 90 days.
3. **Review:** submitting a version for review is a click in App Store Connect (the toolkit's `tools/asc.py publish` can fill "What's New" but never submits).
4. **Updates** follow the same path with a higher version; the version number is the one of [Build a release](build_A_Release.md).

## Watch for

- **Xcode 27.3 is the last Xcode as `.xip`.** Later SDKs come as `.aea`, which only Apple's `archiveutil` unpacks today. Until the toolkit reads `.aea`, the SDK stays at 27.3, and Apple raises the minimum SDK for uploads each spring; a cloud Mac (GitHub's macOS runners, free for our public repository) is the fallback ([options](../Investigation/Tooling/ios_From_Linux.md)).
- **The SDK on Linux** is outside the letter of Apple's Xcode licence; the toolkit and its users accept that risk, and so do we by using it.
- **Signing identity:** the distribution certificate's private key stays on the build machine (`~/.config/omarchy-apple-dev/distribution/`); back it up like the [Android key](signing.md) once it exists.
