package com.example.quran.feature.reader.ayah.translation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.TextStyle
import com.example.quran.core.translations.mistakes.MistakeHere
import com.example.quran.core.translations.mistakes.TranslationMistakes
import com.example.quran.core.model.AyahRef
import com.example.quran.core.app.AppState
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.translationFace
import com.example.quran.core.design.typography.translationStyle
import com.example.quran.core.settings.ReadingSizes
import com.example.quran.core.settings.shownTranslationIds
import com.example.quran.core.settings.translation.AdditionalTranslationSizes
import com.example.quran.core.settings.translation.LocalTranslationSizeChoices
import com.example.quran.core.settings.translation.TranslationSizeChoices
import com.example.quran.core.model.translation.FoundText

/**
 * Which translations stand under the Arabic and in what type, made once for a list of ayat (the reader) or for the few ayat of a view (the player sheet): one line per shown translation with the
 * face its language needs at the size the reader chose (a translation in Urdu is set in Nastaliq whatever the others are), its name when more than one is shown so the reader knows whose words they read,
 * and the status line when none is chosen. [linesOf] turns the texts of one surah into the lines of one ayah, the text exactly as imported.
 */
class ShownTranslations internal constructor(
    private val ids: List<String>,
    private val styles: List<TextStyle>,
    private val nameOf: (id: String) -> String,
    private val noneChosenStyle: TextStyle,
    /** Only while more than one translation is shown: the sizes of the additional ones, which a pinch on the reader's list changes. */
    val sizeChoices: TranslationSizeChoices?,
    /** False where an ayah is listened to and not studied: then not even the numbers of the explanations show. */
    private val explained: Boolean,
    private val explanationsOpen: Boolean,
) {
    /** One translation of one surah: its ayat, the explanations of each ayah where its translators wrote some, and the mistakes we know of. */
    class SurahTexts internal constructor(private val surah: Int, private val id: String, private val lines: List<String>, private val explanations: List<List<String>>?, private val mistakes: TranslationMistakes) {
        internal fun slotOf(index: Int): TranslationSlot {
            val ref = AyahRef(surah, index + 1)
            return TranslationSlot.Text(lines[index], explanations?.get(index).orEmpty(), mistakes.at(ref)?.let { MistakeHere(id, ref, it) })
        }
    }

    /** The text of each shown translation for [surah], in the order shown, or null for one that is still loading. */
    fun textsOf(state: AppState.Ready, surah: Int): List<SurahTexts?> = ids.map { id ->
        state.shownTranslation(id)?.let { SurahTexts(surah, id, if (explained) it.passages.surah(surah) else it.lines.surah(surah), if (explained) it.explanations?.surah(surah) else null, it.mistakes) }
    }

    /**
     * The lines under the ayah at [index] (counted from 0) of the surah whose texts are [texts], from [textsOf].
     * [found] is what a search found at this ayah: its explanation stands open at first. [beside] is the line for it when its translation is not among these ([foundTranslation]).
     */
    fun linesOf(texts: List<SurahTexts?>, index: Int, found: FoundText? = null, beside: TranslationLine? = null): List<TranslationLine> {
        if (ids.isEmpty()) return listOf(beside ?: TranslationLine(TranslationSlot.NoneChosen, null, noneChosenStyle))
        val named = ids.size > 1 || beside != null
        return ids.mapIndexed { i, id -> TranslationLine(slotOf(texts[i], index), if (named) nameOf(id) else null, styles[i], explanationsOpen, found?.takeIf { it.translationId == id }?.explanation) } + listOfNotNull(beside)
    }

    // The text of the ayah if the translation is loaded, otherwise that it is still loading.
    private fun slotOf(texts: SurahTexts?, index: Int): TranslationSlot =
        texts?.slotOf(index) ?: TranslationSlot.Loading
}

/** The translations the reader has chosen to see, with their types, for [state]. */
@Composable
fun shownTranslations(state: AppState.Ready, preview: ReadingSizes? = null, explained: Boolean = true): ShownTranslations {
    val settings = state.settings
    // One line per shown translation, with its type: a translation in Urdu is set in Nastaliq at the size the reader chose, whatever the others are.
    val shown = settings.shownTranslationIds
    val sizeChoices = if (shown.size > 1) LocalTranslationSizeChoices.current else null
    val sharedSize = preview?.translation ?: settings.translationSize
    val additionalSizes = preview?.additional ?: if (sizeChoices != null) {
        val sizes by sizeChoices.state.collectAsState()
        sizes
    } else AdditionalTranslationSizes()
    // The first translation keeps the shared size. Only additional sources use their saved overrides.
    val styles = shown.mapIndexed { index, id ->
        val size = if (index == 0) sharedSize else additionalSizes.sizeFor(id, sharedSize)
        translationStyle(translationFace(id, settings.translationFont), size, settings.lineSpacing)
    }
    return ShownTranslations(shown, styles, { id -> state.translationChoices.first { it.id == id }.label }, QuranTheme.typography.translation, sizeChoices, explained, settings.explanationsOpen)
}
