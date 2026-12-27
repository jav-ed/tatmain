# First welcome and reading preferences

The [welcome flow](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/welcome/WelcomeScreen.kt) opens over Home on the first launch when there is no saved reading position. The four steps share one navigation entry. Tatmain remembers that the welcome has appeared, even if the reader leaves early. A later launch opens Home or resumes reading.

## The language

The [first step](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/welcome/WelcomeLanguage.kt) asks in which language the app speaks, because every later step is words (owner, 2026-12-25). Each language is written by its own name. The language of the phone is selected where we have it and named as such, and a translation of the Quran in it comes along, if one is on the phone already. A tap changes the page at once, and **Continue** goes on. The replay leaves this step out. More: [languages](../../Languages/linker_Languages.md).

## The greeting and the name Tatmain

[Still water](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/welcome/WelcomeIntroduction.kt) fills the second step. A point of light lands on the water and rises into Tatmain’s mark. **Continue** opens the background and **Skip** goes straight to Home. Both actions are available from the first frame. The illustration uses the space left after measuring the words. On a short screen the page scrolls and the actions stay in reach.

The [panel](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/welcome/signature/SignaturePanel.kt) draws the artwork separately from the words of Ar-Rahman. Once the verified text is available, the panel shows the ayah of [Tatmain’s name](../../Brand/app_Name.md) in the Madani face with its reference directly below.

**Our reflection** introduces Tatmain’s own words under the reference. The artwork and reflection can appear before the reading pack is installed. Both the first welcome and the replay share this panel. The reader’s choice of translation applies in the reader and leaves the reflection unchanged.

## The background

The [third step](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/welcome/WelcomeBackground.kt) asks for the background with the picture itself (owner, 2026-12-27: a new reader met a plain page and never the pictures). The chosen picture fills the screen in the light of the hour; it stands a little higher than on Home, because the panel would cover its middle. A tap on one of the four chooses at once, also before the picture is here: its small preview from the app stands in until then. **View all** opens the full list. How the first one arrives: [the first background](../Home/background_Upgrades.md#the-first-background).

**Behind your reading too** is on for a new reader. The picture stands still there, so nothing moves behind the words and no battery is spent. A reader who skips the welcome gets the same and changes it in the settings. A device that downloads nothing leaves the step out.

Options dropped: only a new default (nobody is asked), a long setup with prayer times and notices (too many questions before the first ayah; Home asks for the place), and asking later on Home (Start reading goes past it).

## Reading preferences

The Bismillah, greeting and wish lead the last step. On a narrow phone the Bismillah fits on one line using the existing [greeting card](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/welcome/WelcomeCard.kt). The [opening book](../quran_Mark.md#the-book-built) rests between the greeting and the translation picker. Its space is reserved from the first frame so the controls stay still. The finished binding is visible immediately. The cover begins to move after a one-second pause. With reduced motion it is already open.

The [translation picker](settings_Pages.md#choosing-a-translation) and reciter choice save each explicit selection. Returning from the reciter page keeps the reader on this step. [About this release](../../Release/updates.md#feedback-and-releases) opens the optional note.

**Hear the translation too** plays each ayah in Arabic and then its translation. It is off until the reader wants it, and it is offered only where a voice reads in the language of the chosen translation.

**Back** returns to the background. **Skip** opens Home. **Start reading** stays at the foot of the screen and opens the first ayah. No preference or release notice needs to be opened first.

## Loading

The [regular loading screen](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/components/loading/LoadingScreen.kt) keeps the drop of Android's splash where it stands and brings the Bismillah above it and Tatmain's name and [our reflection](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/signature/SignatureText.kt) below it ([one moment, not two](loading_Screen.md#one-moment-not-two-owner-2026-12-18)). The [opening book](../quran_Mark.md#the-book-built) appears on Reading preferences and on the full-page wait for Arabic (Quran). The [first welcome](#the-greeting-and-the-name-tatmain) keeps its own landscape.

The drop stands still from the first frame; the words fade in at once, or are simply there with reduced motion. In a wide window the Bismillah stands left of the drop and the words right of it. The status message appears after 1.5 seconds in space reserved for it. The app proceeds as soon as it is ready, even mid-fade.

## Replay and selection

Open **Settings → About → The name Tatmain**. **In bloom** grows an illuminated border around the mark. In **First light** the rising sun becomes its dot. Each scene runs once for seven seconds. Reduced motion shows the finished composition immediately. Choosing an illustration plays it and remembers the preference. Replay starts the same scene again. Returning to the page never resets the first-run flag or changes the launcher icon. The artwork can pause independently of the text. The page scrolls so the reader can reach the entire reflection at large text sizes.

For an additional scene, start with [WelcomeScene](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/signature/WelcomeScene.kt). Its enum name is persisted. Keep the illustration in [art](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/signature/art/), draw it in the shared [coordinate space](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/signature/SignatureArtwork.kt), and use the existing [clock](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/welcome/signature/SignaturePlayback.kt). The picker and search vocabulary follow the scene list. Check the finished pose with reduced motion, the control contrast over each background and the [archive size](../../Investigation/Ui_Assets/Animation/performance.md#welcome-illustrations).

To see all steps as pictures, run [the first start](../../../../Code/Development/Preview/Flows/first_Start.txt) with the offscreen host; its head names the other conditions (dark, large text, another language, offline).
