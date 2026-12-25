# Open features: Presentation observations held aside

Things seen on screens that no design pass has taken up yet. Part of [Platform and verification](linker_Platform_And_Quality.md).

Visual redesign and N11 polish have their own records in [Design](../../../../Design/linker_Design.md), under the current direction in [DESIGN.md](../../../../../../DESIGN.md); the unfinished checks of that pass are listed below. No screen is marked accepted because its task note was removed.

These unassigned observations were preserved from Scratch on 2026-10-24 so cleanup does not discard them. They need a current screen check and selection for a specific design pass before work begins:

- A missing translation is announced under every ayah; consider page-level behavior when that reader work is selected.
- The desktop hover wash covers the ayah's whole rectangle rather than the inset rounded wash.
- Short choice rows can leave one chip alone on a second line (Imsak and call reminders were examples).
- The call settings preview combines the next reminder, place and time left into an awkward sentence.
- The special-day note can break a hyphenated community name across lines; changing display wrapping must not silently change sourced wording.
- Urdu translator labels mix scripts in one line; the desktop renderer's regular-weight glyph issue needs a phone comparison before a typography change.
- The drawn sky without a place is grey; the photograph/default-picture choice and the praying portrait stay with the owner's existing [decision list](../../../../../Live_Working/Owner_Checks/to_Decide.md).

Left over from the N11 design pass (2026-10-22), each to be checked against the code before work begins:

- **Contrast of gold on Light:** the gold label is 3.35 on the Light paper and 3.79 on the lighter end of the Light deep card, under the 4.5 that small text needs; gold icons on a highlighted ayah (the note mark, 16 dp) are 2.9 to 3.5. A darker gold for labels in the Light themes belongs to the design system ([contrast of small text](../../../../Design/Navigation/theme_Contrast.md)).
- **First frame:** a reader of a dark theme still sees a light frame for the first fraction of a second, because the manifest window and the system splash are light. The way: write the brightness of the last theme to a tiny file whenever the theme changes, read it in `MainActivity` before `super.onCreate` and set a light or a dark window theme.
- **Large text and right to left** (twice the text size, mirrored) were not looked at for the prayer and calendar settings, the converter, the downloads, the backup, the saved page, the search, the setup of the goal and the options of the player; less motion was not looked at either ([large text and right to left](../../../../Design/Navigation/large_Text_And_Rtl.md)).
- **The offscreen driver serves no audio,** so the states of a recitation (getting, trouble, playing) and the sheet of all the surahs cannot be drawn without a throwaway edit (`ScriptedFetcher` in `desktopApp/.../offscreen/standins/OffscreenDownloads.kt`); the failing state of the text check has no driver line either (for example `textcheck: differs=quran-uthmani.txt`).
- **An Arabic author name inside an English credit line** sits right but the two scripts have different baselines; the Thanks study names the fix C6 (the name as a text of its own).
- **The notes and collections sheets:** a keyboard, large text and a screen reader were not tried.

Extra themes/backgrounds (R8, R16, R17), the muezzin/figure animation and the remaining N11 craft work stay in the linked design records. Completed font-control, stepper, reciter-card, goal-layout, mirrored-arc and English-direction fixes were not carried over as open observations.
