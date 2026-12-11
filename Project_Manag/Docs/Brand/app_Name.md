# Brand: the name and the icon

**The app is called Tatmain.** The owner chose it on 2026-10-10 after asking which word the Quran uses for the hearts finding peace in the remembrance of Allah: it is the word in Ar-Ra'd, ayah 28 (13:28), `tatma'innu` in a strict transliteration. "Tatmain" is the short spelling for a name: no apostrophe and one n at the end, easy to type and to say. The strict spelling goes where the word itself is explained.

## The Arabic word

- The word is the eleventh word of 13:28 in the imported Uthmani text (the third word is the same one with a *wa* in front). It is shown with its vowels and the ending it has in the ayah, because taking anything off would change the text ([Quran text boundary](../Decisions/quran_Text_Boundary.md)).
- It is **never typed in the code or the docs.** `BrandName.arabic` in `core/model/BrandName.kt` cuts it out of the loaded text of 13:28 and stops the app if the word at that place does not carry the three letters of its root. `BrandNameTest` compares it with the imported file. The credits page shows it under "Tatmain" with the sentence that says where it comes from, and a "Read the ayah" button that opens 13:28 in the reader, so the meaning is read in the reader's own translation and not in our words.
- Our words around it say only where the ayah is and what the word means (to find peace and rest). They do not translate the ayah.

## The icon

The icon is the eight-pointed star of the Mushaf in gold on the deep green of the light theme, a ring with a small dot in the middle. It is the star that numbers the ayat in the reader ([StarBadge](../../../shared/src/commonMain/kotlin/com/example/quran/core/design/components/StarBadge.kt)), so the icon and the pages look like one thing. **It carries no letters on purpose** (decided by the agent under the owner's delegation, 2026-10-10, reversible): a Quranic word on the home screen can end up in places the owner may not want it (a folder, a long-press menu, a screenshot), while inside the app it stands in the reader's own reading. If the owner wants the Arabic word on the icon, it is set from the imported text in the verified font, unchanged, and the ending stays.

`Code/Development/Brand/make_icons.py` draws it and writes every file from one description, so nothing is edited by hand: the Android adaptive icon (a vector foreground, the green as a colour, and a one-colour version for the themed icons of Android 13), the pictures for Android 7 (which has no adaptive icons), the iOS app icon (1024 pixels, no transparency, as Xcode wants) and the desktop window icon. `make_icons.py --check` fails when a file on disk is not what the script writes. Run it after changing a colour or the shape, then build.

## What was not renamed, and why

- **The package and bundle id `com.example.quran`.** It is a placeholder, and an id cannot change after the first release. **The real one is `com.javedab.tatmain`** (owner, 2026-12-11), the app's own address `tatmain.javedab.com` read backwards. It is switched with the release preparation, not before, because a new id is a new app on a phone (the owner's phone would hold two, and the device scripts and `app_skills.toml` name the id). Only the application id and the iOS bundle id change; the Kotlin packages may stay `com.example.quran`, since readers never see them. Tracked in [Open issues](../../Live_Working/open_Issues.md).
- **The link scheme `quran://read/2:34`** (see `ReaderLink.kt`). Links in the wild must keep working, and it describes what the link does, not the app.
- **The Gradle project name, the repository `jav-ed/quran_App` and the data folder `~/.local/share/quran-app` of the desktop tool.** Nobody sees them, and renaming them would only break paths. The deep folder names of the project (`01_Quran_Code`) are the owner's.
- **The album title "Quran" in the audio notification.** It names what is played, not the app.

## Left for the owner

- Look the name up in the Play Store and the App Store by hand before the first release. A web search on 2026-10-10 found no app called Tatmain, which is not a store lookup and not a trademark check.
- How the name is said: *tat-ma-inn*. Some readers may say "tat-main". A line under the name on the first page ("the hearts find peace") would help if the owner wants it, and it needs a decision, because that line would be a gloss on the ayah.
