# Release: open tasks

In order. Decided (owner, 2026-12-11): GitHub first, with the Play closed test running alongside it; the update mix C + D + E ([updates](updates.md)) and one signing key for both channels ([channels](channels.md)). The gates before anything is public (licence, the new GitHub repository, the real app id) are in [open issues](../../Live_Working/open_Issues.md) and come first.

1. **12 testers for Play:** the owner does not have 12 people (2026-12-11), so Play waits and GitHub goes alone. Ways open, to weigh when Play matters: the GitHub readers themselves (the early-version note can invite them to the Play test), people we already write to, or an organization account (no 12-tester rule, but it needs a registered organization with a D-U-N-S number). Not paid tester services.
2. **The first release**: `just release-apk` gives a draft ([Build a release](build_A_Release.md)); publish it after its three gates. Later: our CI (Woodpecker, a local runner) calls the same script; the AAB for Play.
3. **Build the update notice** (C, D, E) with its words checked against the voice and rule 11; it may share its look with the early-version note (design task D3 in the manager's task file).
4. **Developer verification** (the owner is willing, 2026-12-11): after the app id and the key, one personal Play Console account; the owner enters his identity himself; then register the package with the key's fingerprint ([channels](channels.md#developer-verification)). Before 2027.
5. **Tell people when GitHub is ready,** so the app is found and the Play testers come from its readers: its own folder, [Outreach](../Outreach/linker_Outreach.md).
