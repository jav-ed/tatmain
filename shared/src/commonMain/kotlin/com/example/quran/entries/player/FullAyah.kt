package com.example.quran.entries.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.app.AppState
import com.example.quran.core.audio.LitWord
import com.example.quran.core.design.components.loading.QuranTextPart
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.AyahRef
import com.example.quran.core.settings.ReaderLayout
import com.example.quran.feature.reader.ayah.ArabicBlock
import com.example.quran.feature.reader.ayah.translation.TranslationLines
import com.example.quran.feature.reader.ayah.WordLight
import com.example.quran.feature.reader.ayah.bismillahWords
import com.example.quran.feature.reader.ayah.mayCarryBismillah
import com.example.quran.feature.reader.ayah.rememberSavedAyahs
import com.example.quran.feature.reader.ayah.translation.shownTranslations

/**
 * One ayah alone, as the full view of the player shows it: the reader's script, translations and layout, the text exactly as imported, the recited word lit. A short ayah stands larger and in the middle; a
 * long one keeps the reader's own size and begins at the side, where a line is found again more easily.
 */
@Composable
internal fun FullAyah(app: AppState.Ready, ayah: AyahRef, word: () -> LitWord?, onArabicHeight: (Int) -> Unit) = QuranTextPart(app.text) { quran ->
    val settings = app.settings
    val script = settings.arabicFont.script
    val arabic = quran.arabicIn(script).ayah(ayah)
    val translations = shownTranslations(app, explained = false)
    val skip = remember(quran, script, ayah) { if (ayah.mayCarryBismillah) bismillahWords(quran, script) else 0 }
    val size = AloneSize.of(arabic)
    val align = if (size == AloneSize.Long) TextAlign.Start else TextAlign.Center
    Column(Modifier.fillMaxWidth().testTag("full-ayah-$ayah"), verticalArrangement = Arrangement.spacedBy(Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally) {
        if (settings.layout != ReaderLayout.TranslationOnly) {
            val style = QuranTheme.typography.arabic
            ArabicBlock(
                arabic, ayah.ayah, saved = ayah in rememberSavedAyahs(app.favorites, app.metadata), settings.digits, Modifier.onSizeChanged { onArabicHeight(it.height) },
                style = style.copy(fontSize = style.fontSize * size.scale, lineHeight = style.lineHeight * size.scale), light = WordLight(skip) { word()?.takeIf { it.ayah == ayah } }, align = align,
            )
        }
        if (settings.layout != ReaderLayout.ArabicOnly) TranslationLines(translations.linesOf(translations.textsOf(app, ayah.surah), ayah.ayah - 1), Modifier.fillMaxWidth(), align)
    }
}

// How large an ayah stands when it is alone, by the length of its text with its signs.
private enum class AloneSize(val upTo: Int, val scale: Float) {
    Short(90, 1.4f), Middle(240, 1.2f), Long(Int.MAX_VALUE, 1f);

    companion object {
        fun of(arabic: String) = entries.first { arabic.length <= it.upTo }
    }
}
