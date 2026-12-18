# Assets

*This page covers how the app uses resources. Quran_Resources owns sources, rights and exports. Hosting owns the shared verification tools. See [responsibility](../Descr/responsibility.md) and [internal paths](../Setup/internal_Repo_Paths.md).*

Rule above all: the Quran text is never changed ([Quran text boundary](../Decisions/quran_Text_Boundary.md)).

## Where to look

- Which asset exists, where it comes from and what its licence allows: Quran_Resources, `Project_Manag/Docs/doc_Start.md` (Categories, Providers, Permissions, and `Descr/research_Summary.md` for the quick picture).
- **Conditions of a permission given to us** (which credits to show, what a font may not be used for): Quran_Resources, `Project_Manag/Docs/External/Permissions/Granted/linker_Granted.md`. Read the provider's page before building anything with its resource.
- Quran_Resources (`Project_Manag/Docs/Decisions/hash_Policy.md`) sets Tatmain’s hash policy. Hosting (`Project_Manag/Docs/Architecture/file_Verification.md`) explains how verification works. [App checks](../Setup/asset_Hosting.md) describe how the phone uses those values.
- What only the owner can decide or send (accounts, letters): Quran_Resources, `Project_Manag/Live_Working/needs_Owner.md`.
- How a resource gets onto the reader's phone: the [asset acquisition lifecycle](../Architecture/asset_Acquisition.md).

## Pages here

- [Reciter catalogue and pictures](Reciters/linker_Reciters.md): complete-recording verification, bounded temporary audio, stable app adoption, optional portrait galleries and per-original attribution. Read it before expanding either catalogue or reusing its intake tooling.
- What is hashed in the code today and what changes: Quran_Resources, `Project_Manag/Docs/Delivery/hashing.md` (table "Where the code stands"). Read it before touching a manifest, a catalog or a check.

Which feature needs which data is in the [feature catalogue](../Descr/Features/linker_Features.md).
