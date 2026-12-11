# Assets

*What belongs to the app side of the assets. The media, their sources, their licences and the permission register are in the sibling repo Quran_Assets, the tech for hosting them in Quran_Hosting (shortcuts in [internal repo paths](../Setup/internal_Repo_Paths.md)); this repo holds the app's own use of them. Which repo owns what: [Responsibility](../Descr/responsibility.md).*

Rule above all: the Quran text is never changed ([Quran text boundary](../Decisions/quran_Text_Boundary.md)).

## Where to look

- Which asset exists, where it comes from and what its licence allows: Quran_Assets, `Project_Manag/Docs/doc_Start.md` (Categories, Providers, Permissions, and `Descr/research_Summary.md` for the quick picture).
- **Conditions of a permission given to us** (which credits to show, what a font may not be used for): Quran_Assets, `Project_Manag/Docs/Permissions/Granted/linker_Granted.md`. Read the provider's page before building anything with its resource.
- What is hashed and why: Quran_Assets, `Project_Manag/Docs/Decisions/hash_Policy.md` (only what we host or make ourselves). How the hashing works, compression, serving and releases: Quran_Hosting, `Project_Manag/Docs/Delivery/linker_Delivery.md`.
- What only the owner can decide or send (accounts, letters): Quran_Assets, `Project_Manag/Live_Working/needs_Owner.md`.
- How a resource gets onto the reader's phone: the [asset acquisition lifecycle](../Architecture/asset_Acquisition.md).

## Pages here

- [Reciter catalogue and pictures](Reciters/linker_Reciters.md): complete-recording verification, bounded temporary audio, stable app adoption, optional portrait galleries and per-original attribution. Read it before expanding either catalogue or reusing its intake tooling.
- What is hashed in the code today and what changes: Quran_Hosting, `Project_Manag/Docs/Delivery/hashing.md` (table "Where the code stands"). Read it before touching a manifest, a catalog or a check.

Which feature needs which data is in the [feature catalogue](../Descr/Features/linker_Features.md).
