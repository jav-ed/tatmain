# Decision: a small app and replaceable asset hosting

**Owner direction, 2026-10-25:** keep the app as small as practical. Optional resources such as additional fonts and images can come from our own server where their licences permit redistribution. Caddy is the selected server for the local simulation and hosting plan. It is an implementation choice, not a permanent requirement of the app or its asset format. At that decision's date no server deployment had been made; the later separate-service boundary and preview are recorded below and in setup.

This supersedes the older blanket “we host nothing” restriction in the [download decision](downloads.md). Direct provider downloads remain useful where they are permitted and reliable. An account-gated original may be served by us only when its exact licence permits that use; access to an account is not redistribution permission. The permission register (Quran_Assets, `Project_Manag/Docs/Permissions/register.md`) owns those findings.

## Layout options

**Hosting boundary superseded, 2026-10-26:** the owner requested the separate `03_Quran_Hosting` repository and an Axum/Tower backend alongside replaceable Caddy. That repository now owns the service, local lifecycle and deployment tooling, with its own documentation ([`Quran_Hosting`](../Setup/internal_Repo_Paths.md): `Project_Manag/Docs/doc_Start.md`). Quran_Code retains approved source selection, app-pinned identities and the publication producer; Quran_Assets retains originals. The older comparison below explains the earlier app-only choice, not the current repository boundary. A real app HTTPS download through the separate local stack passed without changing resource bytes.

Scores are implementation judgments, out of 10, for this repository today: clear ownership, reproducible downloads, protection of originals, release size and maintenance cost. They are not measured performance results.

| Option | Score | Assessment |
| --- | --- | --- |
| Keep every binary in the app/code repository and package it | 3 | Simple first launch, but optional resources inflate every installation and app update. It also blurs source-code and content redistribution. Keep only the agreed offline baseline in the package. |
| Put a live server/export folder inside `02_Quran_Assets` | 6 | Close to the inputs, but mixes immutable originals with generated delivery output and makes accidental exposure easier. A shared parent does not establish permission to publish its children. |
| Keep hosting tools/configuration here; retain sibling originals; generate an explicit publication set separately | **9, chosen** | Reuses the existing verified inputs, download code and documentation. Only approved files enter a staging root; source originals remain untouched. No additional repository or copied source of truth is needed. |
| Create a separate asset-delivery repository now | 7 | A useful future boundary for separate operators, release cadence or automation. Today it adds cross-repository version coordination without an established delivery pipeline. Reconsider when that ownership exists. |

## Proposed tree and ownership

The originals remain where they are. The publication writer and the local server are Quran_Hosting's, the reviewed selections are Quran_Assets', and the app keeps its package measurement and its own download checks; [hosting setup](../Setup/asset_Hosting.md) owns commands and evidence. The [font consumers and explicit recovery](font_Downloads.md) now accompany removal of the optional copies from packaging; the default interface and essential script pairs remain offline.

```text
02_Quran_Assets/                         # existing read-only originals by kind
  Code/{Fonts,Adhan,Reciters/Pictures}/  # the reviewed selections and what is hosted, with the manifest identities
03_Quran_Hosting/
  Code/Publication/                      # manifest identities, copy verification, publication writer, local server
    Caddyfile, Tls/                      # current server adapter and its local HTTPS
    fixture.py, serve.py                 # exact synthetic publication and its local server
    publication.py, publish.py            # joins the three selections into the record; copy writer
01_Quran_Code/
  Code/Development/Package_Size/         # APK resource costs, without reading text into output
  Code/Development/Downloads/            # the app's checks of its download against a local publication
  Scratch/Audit/Asset_Host/              # disposable local publication output, never an input
  Project_Manag/Docs/Decisions/
    asset_Delivery.md                   # this choice and its limits
```

Do not serve `02_Quran_Assets` itself, the code checkout or its secrets. Generate a publication root from an explicit allowlist of permitted resource revisions, with notices and source attribution. Verify source hashes before export and exported hashes afterwards; never rewrite originals or adopt a changed hash automatically. Production publication output needs a dedicated deployment location, not Scratch. Deployment configuration should live with the service's eventual operator; this app repository owns the app's asset contract and local simulation.

## App and server contract

- The app consumes static file addresses and a tracked catalogue of expected lengths and SHA-256 values through the existing [asset acquisition lifecycle](../Architecture/asset_Acquisition.md). It must not depend on a Caddy-specific API. Changing the server does not relax verification or change provider credits.
- The initial local simulation must prove actual file requests, progress, interruption, range handling, failed verification and offline reuse with the same installer. Start with synthetic binary fixtures; use real optional resources only after their recorded permissions and integrity pass. Emulator/device addressing and production HTTPS are separate configuration concerns, never a global relaxation of app transport policy.
- A hosted copy does not become the resource's author. Keep original provider, author/reciter, licence and notices separate from delivery origin. Do not turn server-controlled metadata into permission to replace the hashes accepted by an installed app.
- **Fonts, owner clarification 2026-10-25:** use our own service only, with Caddy for the local simulation; no direct Google/upstream font delivery. Licensing stays internal. Readers see ordinary font choices, sizes and download/use actions, without source/licence explanations in that flow. Original notices still travel with the font pack. [Implementation](font_Downloads.md).
- Preserve a usable offline first launch and the established text/font pairing. Measure packaged resource sizes and the release APK before choosing what to remove. Moving an optional asset to a server reduces the installation package only after it is excluded from packaging; it does not eliminate its on-device download size.
- Optional assets become available only after verified installation. No silent system-font substitution for a missing selected Quran font, and no invisible download triggered by opening a screen. A missing optional choice needs a clear Get action and an honest unavailable state using the existing download controls.

## Recovery before removing a packaged font

The existing reader choice is persistent. An update cannot silently replace its selected font or download bytes without consent. These implementation options are judgments for the existing app:

| Option | Score | Consequence |
| --- | --- | --- |
| Silently switch a missing selected face to the system face | 1/10 | Conceals missing state and changes the reader's choice; rejected under the hard-error and design rules. |
| Keep every optional face bundled indefinitely | 6/10 | Keeps upgrades/offline use straightforward, but gives up the measured package-saving opportunity. Useful only until the next path exists. |
| **Explicit recovery before the selected face is used** | **9/10, chosen implementation contract** | Keep the setting and show an honest unavailable state with Get and an explicit choice of a bundled face. Render that recovery UI in its declared bundled interface face; never show Quran/translation text through an unchosen replacement. Continue only when the requested font and notice are verified, or the reader explicitly changes the setting. |

An installed optional font stays on disk through app updates. Removal must explain an active selection and obtain an explicit replacement choice before deleting it; an offline reader can retain the downloaded face. Missing/corrupt input is unavailable with a descriptive integrity failure, never an implicit fallback. The default interface and essential Arabic/script pairs remain bundled. Runtime implementation, upgrade/offline proof and package exclusions must land together before claiming reduced app size.

## What remains

The [central downloads backlog](../Descr/Features/Open/downloads_And_Settings.md) owns further resources and the public rollout. [Optional font consumers, recovery, package exclusions and rebuilt-APK measurements](font_Downloads.md) are built. The exact release baseline still needs the existing release/licence choices. [Setup and evidence](../Setup/asset_Hosting.md) now link the separate service's password-protected g12 preview and passed HTTPS/permission checks. Native production-origin integration, backups/retention and a public download launch remain open. The older app-only comparison is superseded by that separate ownership; original resources remain untouched.
