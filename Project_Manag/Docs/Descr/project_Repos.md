# Descr: The repos of this project

Tatmain is a Quran app with its website, its media and the hosting of its downloads, in one parent folder. Quran_Code, the app, is the centre the others depend on.

| Shortcut | Kind | Role |
| --- | --- | --- |
| Quran_Code | git repo | The app: code, design, features, its own releases, the agent skills |
| Quran_Assets | git repo | The media and their licences, the permission register, the provider pages; the media files stay outside git |
| Quran_Hosting | git repo | The server side of the downloads: the service, immutable objects, g12 releases of the hosted files |
| Quran_Provider_Copies | plain folder | Working copies of what other providers serve; not a repository because it holds their files, not ours |
| Tatmain_Web | git repo | The website: pages, words, drawn screens, motion |
| Web_Runtime | git repo (shared) | Caddy, DNS and TLS on g12 for this and other projects |

Paths are in [internal repo paths](../Setup/internal_Repo_Paths.md). What each repository owns in detail is in its own `Descr/responsibility.md`.
