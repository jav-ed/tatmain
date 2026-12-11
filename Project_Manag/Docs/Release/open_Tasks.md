# Release: open tasks

In order. Decided (owner, 2026-12-11): GitHub first, with the Play closed test running alongside it; the update mix C + D + E ([updates](updates.md)) and one signing key for both channels ([channels](channels.md)). The gates before anything is public (licence, the new GitHub repository, the real app id) are in [open issues](../../Live_Working/open_Issues.md) and come first.

1. **Make the signing key** and keep it in fnox (owner, 2026-12-11; the `secrets` skill); write down where it lives and how a release is signed. Never in git.
2. **12 testers for Play:** the owner does not have 12 people (2026-12-11), so Play waits and GitHub goes alone. Ways open, to weigh when Play matters: the GitHub readers themselves (the early-version note can invite them to the Play test), people we already write to, or an organization account (no 12-tester rule, but it needs a registered organization with a D-U-N-S number). Not paid tester services.
3. **Release pipeline for the APK** (the owner expects it to be the simplest step): build, sign, checksum, GitHub release with notes; the AAB for Play. The `ci-cd` skill has no Android pipeline yet (Gap).
4. **Build the update notice** (C, D, E) with its words checked against the voice and rule 11; it may share its look with the early-version note (design task D3 in the manager's task file).
5. **Developer verification** (the owner is willing, 2026-12-11): after the app id and the key, one personal Play Console account; the owner enters his identity himself; then register the package with the key's fingerprint ([channels](channels.md#developer-verification)). Before 2027.
6. **Tell people when GitHub is ready,** so the app is found and the Play testers come from its readers: its own folder, [Outreach](../Outreach/linker_Outreach.md).
