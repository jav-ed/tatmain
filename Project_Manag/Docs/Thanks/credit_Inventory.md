# Credits: provider and asset inventory

**SD7, implemented 2026-10-25 after checkpoint `925da7c`.** One inventory supplies the app's existing credits page and exports metadata a future thanks website can inshallah reuse. It records source facts and attribution; the permissions register (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`) remains the authority for allowed uses and unresolved questions. An inventory entry does not clear a public release.

**Nested photograph credits, 2026-10-26:** the picture group now opens a reciter list, that reciter's photographs and an individual source/author/licence/change page. The regular serializable navigation stack owns each level. Other source blocks, translator names and expandable notices retain their existing layout. The shared `ReciterPictures` catalogue supplies both gallery and credits; optional images are credited even before download. Per-original IDs include the filename, so metadata export is now **schema 2**. The portrait workflow (Quran_Resources, `Project_Manag/Docs/Internal/Categories/Reciter_Pictures/linker_Reciter_Pictures.md`) owns selected originals, optional delivery and verification. Never create a parallel photographer/licence list in a view or website adapter.

**The tree, 2026-10-30:** the one long page became a hub of seven kinds, a list of reciters and one page per reciter ([the plan](credits_Tree.md)). The inventory is still the only fact source: `CreditTree` is a view over it, the reciters and the picture credits, and it stops on a section without a place, a provider nobody thanks, a reciter twice or a photograph of someone the app does not know. The nested picture-list page of 2026-10-26 is gone, its rows are on the page of each reciter; the credit page of one photograph stays.

The actual schema-2 export passed on 2026-10-26: **eight groups, 27 credited assets, 21 providers, nine unique per-image credits and four adhan recordings**, with zero translator rows. Export took 12s through the bounded Gradle entry point, opened no UI or personal store and included optional-image attribution without requiring its binaries. The older schema-1 measurements below remain historical evidence of the initial extraction.

## Structure

```text
shared/src/commonMain/.../core/credits/
  CreditModels.kt         # plain records, no layout or Quran text
  CreditInventory.kt      # assembly, validation and metadata export
  CreditProviders.kt      # existing download identities and explicit thanks rules
  TextCredits.kt          # text-source and recitation attribution
  FontCredits.kt          # the Quranic/Urdu fonts already credited
  BuiltWithCredits.kt     # prayer code/cities and software
  PictureCredits.kt       # attribution from the imported picture manifest
  tree/                   # 2026-10-30: the hub, its kinds and one credit per reciter, built from the files above (credits_Tree.md)
shared/src/commonMain/.../feature/settings/about/
  credits/                 # the thanks page, the page of one giver, the tree state
    kinds/                 # Sources and licences (SourcesScreen, NameSection) and the page of one kind
    people/                # the credits of one reciter and of one photograph
    source/                # the source block (SourceBlock, CreditGroup), LicenceText, LinkText and the translator table
  Privacy*.kt              # the privacy page, unrelated to the credits
desktopApp/src/main/.../credits/
                           # development-only metadata export, no UI or network
Code/Development/Credits/
                           # maintained bounded export command
```

This extracts metadata from the views; it does not move or rename existing source files or create another provider registry for downloads. The existing `DataProvider`, `AudioSource`, reciter catalogue and imported picture metadata stay authoritative. The old UI-only built-with functions become unnecessary once the page consumes the inventory.

## Contracts

- Preserve the source block (its facts, typography, links and expandable notices), the portrait rows and the translator table. The original page was captured and rated **8/10** before extraction; the blocks keep their look, only the order of the page changed with the tree (2026-10-30: the seven groups are now the seven kinds of the hub, each on its own page).
- Every provider's Islamic-institution flag is explicit. Downloads and credits use the same `thanksWords`; the King Fahd complex keeps its owner-approved du'a and companies/people get plain thanks.
- Latin fonts stay out of the reader's credits and picker notices. Their original licences, hashes and delivery policy stay in the [font contract](../Decisions/font_Downloads.md) and internal asset tooling.
- Source records contain no Quran text or translation content. Translator names/languages and picture attribution remain as imported. The metadata export omits the device's translation list: it neither reveals a reader's installed choices nor republishes Tanzil's listing. A website's source-list scope still follows the register.
- IDs must be unique and provider references must resolve, with descriptive hard errors naming the broken ID. A reader-visible provider without an asset credit also stops, so a new download provider cannot quietly miss its credit. No missing author/source is silently replaced. Pictures keep the original attribution and licence links.
- The export is reusable metadata, not a deployment or a release-rights verdict. It contains no original font, audio, photograph or text resource. Existing unknown development graphics and unresolved asset scope remain recorded in the local-copy audit (Quran_Resources, `Project_Manag/Docs/Descr/inventory.md`) and the register.

## Checking it

The notices open and read in the app with the maintained walkthrough `Code/Development/Preview/Flows/credit_Notices.txt`. MP3Quran's terms are in the provider record (Quran_Resources, `Project_Manag/Docs/External/Providers/Recitations/mp3quran_Net.md`); EveryAyah's scope is still unresolved.

## Reusing the metadata

```sh
uv run Code/Development/Credits/export_inventory.py Scratch/Audit/credits.json
```

This uses the maintained Gradle memory/lock policy and a development-only desktop entry point. It opens only imported picture-credit metadata, starts no UI/network connection, reads no personal store and atomically replaces its explicit JSON destination. The output argument is checked at task execution, so merely configuring the task does not require an export destination.

The actual export succeeded with **schema 1, seven groups, 19 credited assets and 17 providers**. Translator-row count is **zero**; the four existing Quranic/Urdu font credit IDs remain, and there is no Latin-font thanks entry. Provider records include the already-shared thanks sentence and explicit du'a classification; asset records reference those IDs and retain original notice words, source links and picture attribution. Generated JSON belongs in Scratch or the consuming project's build output, not as a second hand-maintained inventory.

The inventory covers the sources credited by the app. It is not a complete dependency SBOM or a replacement for the internal asset manifests, pinned notices, unknown-graphics review or permissions register. Installed-content badges (C11) remain a separate open feature.
