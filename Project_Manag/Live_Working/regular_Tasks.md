# Regular tasks

*What we do again and again, by hand (owner, 2026-12-24: done by us and not by a timer). One line for each task: when, the command, and when it was last done. Whoever does one writes the new date here in the same change. How a task works stays on the page that owns it.*

A task is due when the last date plus its rhythm has passed. An agent that starts a session on this project looks here and names what is due.

## Once a week

| Task | Command | Last done | Result |
| --- | --- | --- | --- |
| **Has a publisher corrected a translation?** Asks Tanzil for 115 texts and QuranEnc for ours, about half a minute, changes nothing. When something is newer: [what to do](../Docs/Architecture/content_Updates.md#when-a-publisher-has-a-corrected-text) | `uv run <Quran_Resources>/Code/Translations/newer_versions.py` | 2026-12-24 | All current |
| **Has somebody answered a letter, and which are due?** Look into the inbox and at our open threads on GitHub (their links stand in the page), then at the column "Look again" in Quran_Resources, `Project_Manag/Docs/External/Communication/Status/waiting.md`. A second message needs the owner's yes | `himalaya envelope list --account javedab -s 20` | 2026-12-24 | QUD had answered on GitHub. The older letters are looked through; next due: Islamweb on 2027-01-05, then 2027-01-13 |

## Once a month

Once a month is enough, also when there are several releases in a month (owner, 2026-12-25).

| Task | Command | Last done | Result |
| --- | --- | --- | --- |
| **Does a reader's translation survive the update?** The released app gets a download, the new one goes over it. Emulator only | `uv run Code/Development/Device_Checks/Updates/translation_update.py RELEASED.apk NEW.apk OUT` | 2026-12-24 | Passed, 0.16.1 to 0.17.0 |
| **Are the files of the readings aloud still the same?** Asks QuranEnc for every ayah file of a reading ([voices](../Docs/Spoken_Translations/voices.md)) | `uv run Code/Development/Speech/Spoken_Translations/quranenc_files.py OUT KEY …` | 2026-12-23 | See the page |

## A new line

Add a task here when it comes back by itself and nobody would notice if it were forgotten. Something to do once belongs in the [open issues](open_Issues.md) or in the task file of its subject.
