# Personal space: Backup and sync

Keeping what is the reader's own, and bringing it to another phone. Part of [Personal space](linker_Personal_Space.md).

| ID | Feature | What it does | Needs | Level | From |
| --- | --- | --- | --- | --- | --- |
| P10 | Backup and restore | Choose what to take to another phone. Review changes before restoring. | System file chooser on Android | Now | Added |
| P11 | Sync across devices | The same favorites on phone and tablet. Needs an account or a cloud service of the owner's choosing. **Decided 2026-10-10 by the agent under the owner's delegation: not for now.** The backup file (P10) moves data between phones. The owner may reverse it. | account system | Later | Added |

## Portable file on Android 8 and later

**Settings → Back up and restore** opens the overview. The last backup time and size record a successful read-back from the chosen provider. They cannot tell whether the reader still has the file. **Edit** chooses groups for this export. The file can hold saved items, a separate reading position, preferences including the call and timetable, widget designs and a list of verified downloads. Prayer places and recent reading and searches each need an explicit choice. Location details and adjustments stay out of the preferences group.

The protected .tatmain file uses Android’s document picker. The portable envelope is versioned independently from the personal snapshot. A password of at least 12 characters protects the file. There is no password reset. The app stores no password. Pass the file and password separately. A device without the required Android 8 password derivation support keeps the existing personal backup. **Restore from file → Older backups** opens the plain JSON, clipboard and share tools. The plain file contains readable personal data. Other platforms retain the original personal snapshot flow.

## Restore and setup

Opening a protected file validates its contents before a write. Resolve different reading positions, then review groups. Settings, locations and recent activity require consent on import. The existing personal merge honours newer edits and deletions. Saved places match by content across installations. An app-private pending file records only a confirmed plan. Startup replays unfinished writes before scheduling. A successful restore removes the pending file and keeps only widget and download references for **Finish setup**.

Check prayer place, Adhan and notification access on the destination phone. Add missing designs with launcher confirmation. The launcher controls placement and resizing. Review available downloads and the Wi-Fi choice before transferring anything. No media or system permissions travel in the file.

Shared settings and file validation live in `core/settings/portable`. Android owns protection, picker and setup in `androidApp/.../backup`. For regression checks use `PortableFileTest`, `ProtectedFileTest` and the existing personal backup suites. Use a disposable device for recovery checks. A production phone update can verify the overview and contents without writing a backup or importing personal data.
