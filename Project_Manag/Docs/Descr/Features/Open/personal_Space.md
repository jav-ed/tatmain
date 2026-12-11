# Open features: Personal space

Favorites and ranges, collections, searchable notes, highlights, reading goals and Android backup files are built. Only the following extensions remain. The [personal-space catalogue](../Personal_Space/linker_Personal_Space.md) owns their definitions and stored-data behavior.

[Range-note writing and scope-preserving editing](../../../Decisions/range_Notes.md) are built, including isolated drafts and local saved-state checks. Native proof remains on the phone checklist.

[Passage image sharing P9](../../../Decisions/passage_Images.md) is built for the shared app/Android: exact ordered lines, full references/credits, saved choices and explicit image limits. Its remaining native receiving-app and lifecycle proof is under [Platform and verification](Platform_And_Quality/linker_Platform_And_Quality.md).

| ID | Unfinished part | State and dependency |
| --- | --- | --- |
| P10 | Optional backup of reading settings, last position and local history. | Later; these are explicitly outside the current backup format. Decide the inclusion/privacy policy before expanding it. |
| P10 | A reader-selected folder updated automatically as personal data changes. | Later; waits for the owner's choice. Manual export/import is built. |
| P6 | An optional reading-goal reminder. | Later; the first version was deliberately built without one. Requires a notification/scheduling decision. |
| P11 | Sync between devices. | Deferred by the recorded 2026-10-10 decision. Needs an account/cloud/privacy choice before it becomes active work; manual backups are the present route. |

Separate tags alongside collections are not an approved extra feature: a collection currently serves as a tag. Reopen only if the owner asks. A separate reading position for the Mushaf view belongs to R2/P3 in [Reading and search](reading_And_Search.md). iOS text/image sharing, database proof and file backup are tracked once under [Platform and verification](Platform_And_Quality/linker_Platform_And_Quality.md).
