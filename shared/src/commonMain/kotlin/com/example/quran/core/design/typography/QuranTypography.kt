package com.example.quran.core.design.typography

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * The text styles of the app. None of them carries a color: the color comes from the theme at the place
 * of use. The Arabic styles use the chosen Arabic font and a generous line height, because the marks above
 * and below the letters need room, and a cramped line is a hard line to read.
 */
data class QuranTypography(
    /** The Quran text in the style the reader chose, and nothing else: a style may be a font that is allowed for its own text only ([ArabicFont]). */
    val arabic: TextStyle,
    /** Whether the text of [arabic] closes every ayah with its own end sign (ArabicScript.endsAyah), so none is drawn beside it. */
    val arabicEndsAyah: Boolean,
    /** Every other Arabic word at the size of the text: the names of surahs, months and prayers, and duas. */
    val arabicWords: TextStyle,
    /** The Madani text of the Quran, where a page shows it whatever the reader reads in. */
    val arabicMadani: TextStyle,
    /** Arabic that stands on its own in a header: the name of a surah, the Bismillah. The family of [arabicWords]. */
    val arabicTitle: TextStyle,
    /** A translation under or beside the Arabic. */
    val translation: TextStyle,
    /** Screen titles. */
    val title: TextStyle,
    /** List rows and body copy. */
    val body: TextStyle,
    /** Small supporting lines: meta, hints, credits. */
    val caption: TextStyle,
    /** Controls and small headings in capitals-free label style. */
    val label: TextStyle,
    /** The one big figure of a page: the time of the next prayer, in the voice face. Lining tabular figures, so the digits do not jump from one minute to the next. */
    val display: TextStyle,
    /** The name of the app on top of the main menu, in the voice face. */
    val brand: TextStyle,
    /** The name of a feature on its line of the main menu, in the voice face. */
    val entry: TextStyle,
    /** What a line of the main menu has to say in a figure (a time, a day, a count), in the voice face with figures of one height and one width. */
    val figure: TextStyle,
) {
    // Derive compact styles from the chosen face so controls follow theme and font changes.
    val barTitle = entry.copy(fontSize = 20.sp, lineHeight = 24.sp, textDirection = TextDirection.ContentOrLtr)
    val compactEntry = entry.copy(fontSize = 19.sp, lineHeight = 24.sp)
    val smallCaption = caption.copy(fontSize = 11.sp, lineHeight = 14.sp)
    val surahTitle = arabicTitle.copy(fontSize = 40.sp, lineHeight = 60.sp)

    // All standalone openings use Tanzil, even when the heading above them is in an Indo-Pak face.
    val bismillah = arabicTitle.copy(fontFamily = arabicMadani.fontFamily)
}

/**
 * Builds the styles from the reader's choices: the Arabic font family, the two text sizes in sp, how the translation is set and the room between lines.
 * [arabicFont] is for the Quran text of the chosen style, [wordsFont] for every other Arabic word and [madaniFont] for the Madani text (a style for which they differ: ArabicFont.wordsFamily, ArabicFont.madani).
 * [interfaceFont] is the family of the interface text (body, captions, labels), null for the system font. [voiceFont] is the serif the app speaks in where it names
 * something or says a figure (titles, the lines of the main menu, a time): it is the app's own and not a choice of the reader, and null (a test, a tool) falls back to [interfaceFont].
 */
fun quranTypography(arabicFont: FontFamily, arabicSize: Float, translationSize: Float, translationFace: TranslationFace, lineSpacing: LineSpacing = LineSpacing.Normal, interfaceFont: FontFamily? = null, voiceFont: FontFamily? = null, wordsFont: FontFamily = arabicFont, madaniFont: FontFamily = arabicFont, arabicEndsAyah: Boolean = false): QuranTypography {
    val voice = voiceFont ?: interfaceFont
    // The interface speaks in five sizes: 13, 16, 22, 32 and 80 (owner's pick of 2026-12-11, Docs/Design/Themes), all following the phone's text size. The reader's Arabic and translation sizes
    // are their own and outside them.
    // Arabic reads right to left whatever the interface language is. Lines are broken at word boundaries.
    val arabic = TextStyle(
        fontFamily = arabicFont,
        fontSize = arabicSize.sp,
        lineHeight = arabicSize.sp * ARABIC_LINE_HEIGHT * lineSpacing.factor,
        textDirection = TextDirection.Rtl,
        lineBreak = LineBreak.Paragraph,
    )
    return QuranTypography(
        arabic = arabic,
        arabicEndsAyah = arabicEndsAyah,
        arabicWords = arabic.copy(fontFamily = wordsFont),
        arabicMadani = arabic.copy(fontFamily = madaniFont),
        arabicTitle = arabic.copy(fontFamily = wordsFont, fontSize = 34.sp, lineHeight = 52.sp),
        translation = translationStyle(translationFace, translationSize, lineSpacing),
        // A serif reads lighter than a sans of the same weight and size, so the title is a little larger and not bold.
        // A mirrored layout changes placement. The first strong character still decides the paragraph direction.
        title = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = voice, fontSize = 32.sp, lineHeight = 38.sp, fontWeight = if (voiceFont == null) FontWeight.SemiBold else FontWeight.Normal, letterSpacing = VOICE_TRACKING),
        body = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = interfaceFont, fontSize = 16.sp, lineHeight = 22.sp),
        caption = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = interfaceFont, fontSize = 13.sp, lineHeight = 18.sp),
        label = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = interfaceFont, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.02.em),
        display = TextStyle(fontFamily = voice, fontSize = 80.sp, lineHeight = 84.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.03).em, fontFeatureSettings = "lnum, tnum"),
        brand = TextStyle(fontFamily = voice, fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.02).em),
        entry = TextStyle(textDirection = TextDirection.ContentOrLtr, fontFamily = voice, fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.Normal, letterSpacing = VOICE_TRACKING),
        // lnum: figures as tall as capitals (the face's own are old-style and dip under the line), tnum: all of one width, so a clock does not jump.
        figure = TextStyle(fontFamily = voice, fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "lnum, tnum"),
    )
}

/** Reuse the loaded faces. Only the reading sizes change while pinching. */
internal fun QuranTypography.resized(arabicSize: Float, translationSize: Float, face: TranslationFace, spacing: LineSpacing): QuranTypography {
    val resized = arabic.copy(fontSize = arabicSize.sp, lineHeight = arabicSize.sp * ARABIC_LINE_HEIGHT * spacing.factor)
    return copy(
        arabic = resized,
        arabicWords = resized.copy(fontFamily = arabicWords.fontFamily),
        arabicMadani = resized.copy(fontFamily = arabicMadani.fontFamily),
        translation = translationStyle(face, translationSize, spacing),
    )
}

/** The style of a translation text in this [face], at the size the reader chose and with the room between lines they chose. */
fun translationStyle(face: TranslationFace, translationSize: Float, lineSpacing: LineSpacing = LineSpacing.Normal): TextStyle = TextStyle(
    fontFamily = face.family,
    fontSize = (translationSize * face.sizeScale).sp,
    lineHeight = (translationSize * face.sizeScale).sp * face.lineHeight * lineSpacing.factor,
)

private const val ARABIC_LINE_HEIGHT = 1.9f

// A serif at title sizes is set a touch tighter, as printed titles are.
private val VOICE_TRACKING = (-0.01).em
