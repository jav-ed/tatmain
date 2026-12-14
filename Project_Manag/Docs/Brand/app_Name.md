# Brand: the name and the icon

**The app is called Tatmain.** The owner chose it on 2026-10-10 after asking which word the Quran uses for the hearts finding peace in the remembrance of Allah: it is the word in Ar-Ra'd, ayah 28 (13:28), `tatma'innu` in a strict transliteration. "Tatmain" is the short spelling for a name: no apostrophe and one n at the end, easy to type and to say. The strict spelling goes where the word itself is explained.

## The Arabic word

- The word is the eleventh word of 13:28 in the imported Uthmani text (the third word is the same one with a *wa* in front). It is shown with its vowels and the ending it has in the ayah, because taking anything off would change the text ([Quran text boundary](../Decisions/quran_Text_Boundary.md)).
- It is **never typed in the code or the docs.** `BrandName.arabic` in `core/model/BrandName.kt` cuts it out of the loaded text of 13:28 and stops the app if the word at that place does not carry the three letters of its root. `BrandNameTest` compares it with the imported file. The credits page shows it under "Tatmain" with the sentence that says where it comes from, and a "Read the ayah" button that opens 13:28 in the reader, so the meaning is read in the reader's own translation and not in our words.
- Our words around it say only where the ayah is and what the word means (to find peace and rest). They do not translate the ayah.

## The icon

**Water drop is the default app icon.** A single cream line on black surrounds a dot. The owner chose it on 2026-12-04. The Quran comes to the heart the way water comes to dead earth. We keep the mark free of lettering so the Arabic name stays in the app, where it is shown with care. Tatmain_Web records the design in `Project_Manag/Docs/Decisions/the_Mark.md`.

[make_icons.py](../../../Code/Development/Brand/make_icons.py) writes both designs, using [the original star geometry](../../../Code/Development/Brand/classic_star.py) for Classic. It writes the Android adaptive, round, monochrome and older launcher files, the iOS app icon and the desktop window icon. Keep its geometry aligned with Tatmain_Web `src/Utils/Brand/drop_Geometry.ts`. Android takes its [launch icon](../Design/Navigation/loading_Screen.md#the-android-launch-window) from the launcher resources.

**Classic** is the original gold star on green. Choose it under **Settings → Appearance → App icon**. The Home menu button keeps its water drop in either case. The [artwork rule](../../../Code/Development/Brand/README.md) keeps old versions out of the app. See [launcher behavior](../Investigation/Ui_Assets/app_Icon_Choice.md) before changing any entry point.

### Checking the icon before a build

Run `uv run Code/Development/Brand/make_icons.py --check` from the current checkout. To regenerate the platform files after a design change, run the same command without `--check`.

For an isolated build, run `uv run Code/Development/Brand/make_icons.py --check PATH_TO_BUILD_TREE` **from the current checkout** before packaging. A clean Git snapshot can contain an older generator and matching artwork. Its own check would pass while the launch screen still showed the previous logo. Include the current generator and its outputs together, then check again.

## What was not renamed, and why

- **The application id and the iOS bundle id `com.javedab.tatmain`** (owner, 2026-12-11), the app's own address `tatmain.javedab.com` read backwards. An id cannot change after the first release, and a new id is a new app on a phone. It is held as one variable, `tatmain.applicationId` in `gradle.properties` ([Android setup](../Setup/android_Setup.md#the-application-id)). Only the application id and the iOS bundle id are this; the Kotlin packages stay `com.example.quran`, since readers never see them.
- **The link scheme `quran://read/2:34`** (see `ReaderLink.kt`). Links in the wild must keep working, and it describes what the link does, not the app.
- **The Gradle project name, the repository `jav-ed/quran_App` and the data folder `~/.local/share/quran-app` of the desktop tool.** Nobody sees them, and renaming them would only break paths. The deep folder names of the project (`01_Quran_Code`) are the owner's.
- **The album title "Quran" in the audio notification.** It names what is played, not the app.

## Left for the owner

- Look the name up in the Play Store and the App Store by hand before the first release. A web search on 2026-10-10 found no app called Tatmain, which is not a store lookup and not a trademark check.
- How the name is said: *tat-ma-inn*. Some readers may say "tat-main". A line under the name on the first page ("the hearts find peace") would help if the owner wants it, and it needs a decision, because that line would be a gloss on the ayah.
