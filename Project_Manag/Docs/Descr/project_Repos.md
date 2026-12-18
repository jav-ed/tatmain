# Descr: The repos of this project

Tatmain uses its own app, resources and website repositories alongside shared publishing and web infrastructure.

| Shortcut | Kind | Role |
| --- | --- | --- |
| Quran_Code | git repo | The app: code, design, features, its own releases, the agent skills |
| Quran_Resources | git repo | Resource research, rights, hash policy, reviewed selections, exports and signing. Media stays outside Git. |
| Hosting | git repo (shared) | SHA-256 guidance, compression, verification, static publication tools and registry |
| Quran_Provider_Copies | plain folder | Working copies of what other providers serve; not a repository because it holds their files, not ours |
| Tatmain_Web | git repo | The website: pages, words, drawn screens, motion |
| Auxiliary_Tools | git repo | Local command-line tools for Tatmain, including read-only queries across adhan timing drafts |
| Web_Runtime | git repo (shared) | Caddy, DNS and TLS on g12 for this and other projects |

Paths are in [internal repo paths](../Setup/internal_Repo_Paths.md). What each repository owns in detail is in its own `Descr/responsibility.md`.
