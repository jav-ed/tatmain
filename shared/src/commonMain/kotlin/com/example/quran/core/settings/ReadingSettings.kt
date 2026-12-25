package com.example.quran.core.settings

import com.example.quran.core.language.InterfaceLanguages
import com.example.quran.core.language.words.InterfaceLanguage
import com.example.quran.core.design.components.controls.seek.selector.SelectorChoice
import com.example.quran.core.design.signature.WelcomeScene
import com.example.quran.core.audio.AfterSurah
import com.example.quran.core.audio.PlayMode
import com.example.quran.core.audio.PlaybackSpeed
import com.example.quran.core.audio.spoken.Heard
import com.example.quran.core.audio.spoken.ListenTo
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.audio.spoken.TranslationVoices
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.RepeatTimes
import com.example.quran.core.audio.Reciters
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.typography.ArabicFont
import com.example.quran.core.design.typography.LatinFont
import com.example.quran.core.design.typography.LineSpacing
import com.example.quran.core.design.typography.NumberDigits
import com.example.quran.core.design.backdrop.ReaderBackground

/** The voice a reader hears until they choose another: Ahmad Al Nufais (MP3Quran set 259; owner, 2026-12-11). [ReadingSettings] stops at once if it is not in the list of reciters. */
const val DEFAULT_RECITER_ID = "mp3quran.259"

/** Allowed text sizes in sp. The reader's size controls stay inside them. */
const val MIN_ARABIC_SIZE = 22f
const val MAX_ARABIC_SIZE = 52f
const val MIN_TRANSLATION_SIZE = 13f
const val MAX_TRANSLATION_SIZE = 28f

/**
 * What the reader has chosen about how the Quran looks. The quick switch in the reader and the settings
 * screen both change this one object, so they can never disagree.
 */
data class ReadingSettings(
    /** The language of the app's own words, or null while the reader has not chosen one: then it follows the phone ([InterfaceLanguages.forPhone]). */
    val interfaceLanguage: InterfaceLanguage? = null,
    val layout: ReaderLayout = ReaderLayout.Stacked,
    val arabicFont: ArabicFont = ArabicFont.AmiriQuran,
    /** The face of the interface text: lists, buttons, captions and labels (feature R19). Figtree is the face the app is drawn in; the titles and figures are in the app's own serif whatever is chosen here. */
    val interfaceFont: LatinFont = LatinFont.Figtree,
    /** The face of the translations written in Latin script (feature R19). Other scripts keep their own. */
    val translationFont: LatinFont = LatinFont.System,
    val arabicSize: Float = 32f,
    val translationSize: Float = 17f,
    /** The room between lines, for the Arabic and the translation alike. */
    val lineSpacing: LineSpacing = LineSpacing.Normal,
    /** The theme used when the reader chose one look for all times. */
    val theme: AppTheme = AppTheme.Ink,
    /** When true the phone's light or dark setting decides, and [lightTheme] and [darkTheme] say what each looks like. On for a new install (owner, 2026-12-11). */
    val followSystem: Boolean = true,
    val lightTheme: AppTheme = AppTheme.Ink,
    val darkTheme: AppTheme = AppTheme.InkNight,
    /** The id of the chosen translation, or null for none. A new reader starts with the Rowwad Center's: easy English with explanations (owner, 2026-12-23). A saved choice stays. */
    val translationId: String? = "en.rwwad",
    /** The ids of the translations shown under the chosen one, in the order they are shown (feature R7). Empty when only one is shown. */
    val extraTranslationIds: List<String> = emptyList(),
    /** Whether the translators' explanations always stand under their ayah. Off, they open one by one with a tap on their number, which keeps the page calm (owner, 2026-12-23). */
    val explanationsOpen: Boolean = false,
    val background: ReaderBackground = ReaderBackground.Plain,
    /** Whether a background that moves may move. Off keeps it still (the reduce-motion choice). */
    val animateBackground: Boolean = true,
    /** A play glyph on every row of the All surahs page. Off by default (2026-12-11): the list reads as a table of contents, and holding a row offers to play it. */
    val playOnSurahRows: Boolean = false,
    /** The id of the voice the Quran is played in, one of [Reciters.all]. Ahmad Al Nufais until a reader chooses another (owner, 2026-12-11). */
    val reciterId: String = DEFAULT_RECITER_ID,
    /** What the player does when the surah that plays has ended. It goes on to the next one until a listener chooses otherwise (owner, 2026-12-22). */
    val afterSurah: AfterSurah = AfterSurah.Continue,
    /** How many times each ayah is played, for the recitations that have one file per ayah. */
    val repeatEach: RepeatTimes = RepeatTimes.Once,
    /** How many times a chosen range of ayat is played, for the recitations that have one file per ayah. */
    val repeatRange: RepeatTimes = RepeatTimes.Once,
    /** How fast the recitation is played. */
    val speed: PlaybackSpeed = PlaybackSpeed.Normal,
    /** What is heard: the recitation, a translation read aloud, or both in turns (feature A14). */
    val listenTo: ListenTo = ListenTo.Arabic,
    /** The id of the voice that reads the translation, or null while none was picked: then it is the one in the language of the translation that is read ([translationVoice]). */
    val translationVoiceId: String? = null,
    /** The ids of the voices that were heard last, the latest first, so they stay at hand ([TranslationVoices.atHand]). */
    val usedVoiceIds: List<String> = emptyList(),
    /** Whether the player shows the scene of the home's picture at this hour behind its head (owner, 2026-12-05: one central scene library). Off gives the player the theme's paper. */
    val playerScene: Boolean = true,
    val quickSelector: SelectorChoice = SelectorChoice(),
    /** The marks shown between and under the ayat. The prostration and the juz are the ones a reader most often wants. */
    val marks: Set<ReaderMark> = setOf(ReaderMark.Sajdah, ReaderMark.Juz),
    /** The digits of the number in each ayah's star. */
    val digits: NumberDigits = NumberDigits.ArabicIndic,
    /** Whether the screen stays on while the reader is open, so it does not dim in the middle of a page (feature R13). */
    val keepScreenOn: Boolean = false,
    /** How fast the reader scrolls by itself once started, or [AutoScrollSpeed.Off] for no auto-scroll (feature R13). */
    val autoScroll: AutoScrollSpeed = AutoScrollSpeed.Off,
    /** Whether the capsules at the top of the reader step away while reading forward, so the text has the whole screen (feature R13). On unless the reader turns it off (owner, 2026-12-11). */
    val focusMode: Boolean = true,
    /** Whether the phone gives a light tick when an ayah is saved, something is taken away after a question, or a download is done. The phone's own setting for touch feedback still applies. */
    val touchFeedback: Boolean = true,
    /** Whether marking the day's portion of the reading goal as read, or finishing the goal, is answered by the rosette filling and sending its rings. Off unless the reader wants it, because the goal is a gentle one. */
    val celebration: Boolean = false,
    /** The chosen welcome illustration, replayed from About. */
    val welcomeScene: WelcomeScene = WelcomeScene.Water,
) {
    init {
        require(arabicSize in MIN_ARABIC_SIZE..MAX_ARABIC_SIZE) { "Arabic size $arabicSize is outside the allowed range" }
        require(translationSize in MIN_TRANSLATION_SIZE..MAX_TRANSLATION_SIZE) { "Translation size $translationSize is outside the allowed range" }
        require(translationId != null || extraTranslationIds.isEmpty()) { "More translations are set but no translation is chosen" }
        require(1 + extraTranslationIds.size <= MAX_SHOWN_TRANSLATIONS) { "More than $MAX_SHOWN_TRANSLATIONS translations are set" }
        require((listOfNotNull(translationId) + extraTranslationIds).let { it.size == it.toSet().size }) { "A translation is set twice" }
        require(Reciters.all.any { it.id == reciterId }) { "There is no reciter with the id $reciterId" }
        require(usedVoiceIds.all { id -> TranslationVoices.all.any { it.id == id } }) { "There is no translation voice for one of the ids used last: $usedVoiceIds" }
        require(translationVoiceId == null || TranslationVoices.all.any { it.id == translationVoiceId }) { "There is no translation voice with the id $translationVoiceId" }
        require(!lightTheme.colors.isDark) { "The light mode theme $lightTheme is a dark theme" }
        require(darkTheme.colors.isDark) { "The dark mode theme $darkTheme is a light theme" }
    }

    /** The voice that reads the translation, when one is heard. */
    val translationVoice: TranslationVoice get() = translationVoiceId?.let(TranslationVoices::byId) ?: TranslationVoices.forReaderOf(translationId)

    /** These settings after the listener chose what is heard. A voice that is heard now, or was until now, counts as used. */
    fun withHeard(listenTo: ListenTo, voice: TranslationVoice): ReadingSettings {
        val heard = listOfNotNull(voice.takeIf { listenTo != ListenTo.Arabic }, translationVoice.takeIf { this.listenTo != ListenTo.Arabic }).map { it.id }
        return copy(listenTo = listenTo, translationVoiceId = voice.id, usedVoiceIds = (heard + usedVoiceIds).distinct().take(TranslationVoices.AT_HAND))
    }

    /** How the player behaves, as the listener chose it. */
    val playMode: PlayMode get() = PlayMode(afterSurah, repeatEach, repeatRange, speed, Heard.of(listenTo, translationVoice))

    val reciter: Reciter get() = Reciters.byId(reciterId)

    /** What the platform's splash wears at the next start: the theme chosen, or the pair the phone's own setting picks from. */
    val launchTheme: LaunchTheme get() = if (followSystem) LaunchTheme.Follow(lightTheme, darkTheme) else LaunchTheme.Chosen(theme)

    /** The theme to draw: the one chosen, or what the system's setting picks when the reader follows the system. */
    fun themeFor(systemIsDark: Boolean): AppTheme = when {
        !followSystem -> theme
        systemIsDark -> darkTheme
        else -> lightTheme
    }
}
