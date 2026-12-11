# Setup: Scratch Cleanup

`Scratch/` holds disposable task notes, screenshots, design previews, logs, generated fixtures, and copied source trees. Reusable code, deployment artifacts, persistent data, and durable documentation belong outside it.

Run `just scratch-clean` when work using these files has finished. It deletes every entry, including hidden files and all Markdown, then recreates empty `Agent_Tasks/`, `Audit/`, `Design/`, and `Screenshots/` folders. There are no age filters or file-type exceptions.

The command targets this repository's Scratch directory. It refuses a symlinked root and removes nested links without following their targets. It is never run automatically during setup, builds, or ordinary development. Preserve lasting findings in their owning docs before cleanup.

The helper script lives at `Code/Development/Scratch/clean.sh` and the recipe at the repo root in `justfile`. Both come from the `doc-start` skill (`Templates/clean_Scratch.sh` and `Code/install_Scratch.sh`). `just` itself must be installed: see [Required tools](required_Tools.md).

## Task notes and lasting work

Open implementation work belongs to [Open features](../Descr/Features/Open/linker_Open.md), grouped by purpose. A Scratch task note is only a session's short reminder: remove a completed line, and remove the file when its last task is done or its unfinished work is handed to that backlog. Do not keep a copy of completed history there.

On 2026-10-24 the completed helper brief and photograph note were removed, and the remaining work from the home/design and test-cache notes was transferred to the central backlog before those notes were removed. The photographs are already adopted; the settings/font and second large-text fixes are recorded in their durable design pages. Pending phone, Mac and test-group checks remain pending. Screenshots, deliveries, test evidence and the linked Kotlin-move workaround scripts were retained; this was task-note cleanup, not `scratch-clean`.

For documentation maintenance, `uv run .agents/skills/app-skills/Code/Docs/check_links.py PATH...` checks local Markdown link targets in the named files/folders. It reports missing inputs and broken targets with their source line, and exits nonzero on a problem. It checks inline links and reference definitions outside fenced code; fragment anchors and navigation completeness are reviewed separately. The command runs from the repo root and does not build the app or run its tests.
