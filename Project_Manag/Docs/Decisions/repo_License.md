# Decision: Repository Visibility and License

**State (2026-12-11):** the repository is public on GitHub under the Islamic Software License, Copyleft (ISL-C) 1.2, the licence of the owner's Refac repository: [LICENSE](../../../LICENSE), with [NOTICE](../../../NOTICE) for the JetBrains template parts and the content that keeps its own terms. The owner decided that the docs, the skills and the letters are public too; only encrypted secrets stay out of git ([git history](../Setup/git_History.md)).

**Owner's release intent, clarified 2026-10-25:** Tatmain is for public installation and use. The code should inshallah become open source. Plan for GitHub source and Android APK releases, and Google Play distribution. The App Store is a possible iOS channel; the owner has not committed to it. A possible project website explains the features and thanks/credits. Website credits should reuse the provider/asset inventory, rather than another manually maintained list ([SD7](../Descr/Features/Open/downloads_And_Settings.md)).

**Why the licence was chosen late:** the code licence had to wait until it was clear that it covers only our code: the Quran text, translations, fonts and recitations keep their own terms and are not in this repository. A repository without a licence would give other people no right to use the code.

## What this means for resource decisions

Review intended **public distribution**, not merely development use. The permission register (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`) is the single place for each resource's exact scope: public APK/store bundling, direct user downloads/caching, source-repository redistribution and website use where needed. Public availability of a file or an API does not establish those rights. Ask only where the published terms do not cover the use; keep questions/drafts unsent until the owner chooses to contact the provider.

The code licence and third-party content licences remain separate. Open source permits code redistribution and modification, including business use ([Open Source Definition](https://opensource.org/osd)); we cannot grant those rights for another maker's content. A non-commercial translation or an unchanged-only font keeps its own restrictions and notice. Do not describe the entire asset collection as open source merely because our code becomes open source. The Quran text boundary remains absolute.

**Ads and price (owner, 2026-11-28):** no ads, and the app should inshallah be completely free. No paid add-on is planned. If a feature ever needs a paid service (an API), its users may be asked to cover that cost; check each provider's terms again before that, and what we told those who asked (Letters (Quran_Resources, `Project_Manag/Docs/External/Communication/linker_Communication.md`)).

Public installation does not settle the release's bundled translations or the final code licence. Those choices are still open where they affect a restricted asset. A personal-use permission alone does not establish public bundling rights. This clarification guides ongoing implementation and source research; publication readiness is recorded separately from feature completion.

**Checklist before the first public release:**

- Inshallah send the link to those we told so (Quran_Resources, `Project_Manag/Docs/External/Communication/our_Word.md`).
- Check each dependency and resource against the distribution scopes above. Current originals live in the sibling assets folder and enter through the verified build import; the Quran text rule governs any later decision to track source text here. Keep content licences and notices distinct from the code licence, and do not publish unresolved development-only assets. The register (Quran_Resources, `Project_Manag/Docs/External/Permissions/register.md`) owns current terms; [Assets](../Assets/linker_Assets.md) owns per-resource evidence.
- The application id is `com.javedab.tatmain`, not the `com.example.*` of the scaffold, which Google Play rejects ([app name](../Brand/app_Name.md)).
