# Setup: git history

*The history of this repository was restarted on 2026-10-30 and again on 2026-12-11, when it went public. This page says why, where the old copies are and how to bring them back.*

## Why

The owner asked on 2026-10-30 to start fresh with a new `git init` instead of rewriting the old history. The old history held what we no longer commit: a folder of the impeccable tool (about 4 MB, in one commit that was never pushed), old design pictures and many old versions of big data files (111 MB of file versions ever committed, against 54.8 MB in the tree). It had 326 commits from 2026-10-08 to 2026-10-29, and 167 of them were on GitHub.

The first commit of the new history is the whole tree as it stood, with every rule of `.gitignore` applied, except the 138 pictures that were tracked under `Project_Manag/Docs`: they were moved to Scratch before the history got a second commit, and pictures are no longer committed ([Design](../Design/linker_Design.md)).

## Where the old copy is (javPc)

| What | Where | Use |
|---|---|---|
| Bundle of every ref of the old repository (37 MB, a complete history, `git bundle verify` passes) | `/home/jav/Backups/Quran_Code_2026-10-30_before_fresh_start.bundle` | The way back. It holds both branches, the stash, `origin/main` and four Codex checkpoint refs. |
| The old `.git` directory, moved untouched | `/home/jav/Backups/Quran_Code_2026-10-30_old_git_dir/` | The same history with its reflogs and config. |
| The stash "Paused coordinate helper for listening priority" as a patch (made with `git stash show -p --include-untracked`) | `/home/jav/Backups/Quran_Code_2026-10-30_stash_paused_coordinate_helper.patch` | The paused work, 9 files. It was made against the old tree. |

To read the old history, clone the bundle into the ignored Scratch folder:

```bash
git clone /home/jav/Backups/Quran_Code_2026-10-30_before_fresh_start.bundle Scratch/Old_History
```

The commit ids of this repository from before the restart exist only there. Older notes that name one (for example [the refac report](../Investigation/Tooling/refac_Kotlin_Multiplatform.md)) say so.

## The second restart and the public repository (2026-12-11)

The owner took the repository public on 2026-12-11, in this one repository and with its docs, skills and letters. Three tracked files held encrypted secrets: `Code/Secrets/assets.toml` (the QUL login), `Code/Secrets/openrouter.toml` (the OpenRouter key) and the ci-cd skill's `Platform/Secrets/fnox.toml` (the CI platform's secrets). They are now ignored and stay on javPc only. Because every earlier commit still held them, `main` was restarted once more as one root commit of the same tree without them, and the old GitHub repository `jav-ed/quran_App` (the 167 commits from before the first restart) was deleted rather than overwritten, so none of its commits stay reachable.

| What | Where |
|---|---|
| Bundle of every ref before the second restart (72 commits of `main`) | `/home/jav/Backups/Quran_Code_2026-12-11_before_public.bundle` |

Clone it into Scratch the same way as the older bundle to read that history. The public repository and its address: [Release channels](../Release/channels.md).

## Skillmirror cleanup (2026-12-19)

The cleanup removes the obsolete root `skills-lock.json` from the commit history. Earlier builds still read the config at the root. The [current config](App_Skills/app_skills.toml) moved with its consumers in a separate commit.

On javPc, `~/Backups/Tatmain_cleanup_2026-12-19_85b7/` holds `tatmain-before.bundle`, `vault-before.bundle`, the old-to-new `commit-map` and `SHA256SUMS`. To inspect the previous branch without changing a checkout, clone the corresponding bundle into a new directory with `git clone -b main`.
