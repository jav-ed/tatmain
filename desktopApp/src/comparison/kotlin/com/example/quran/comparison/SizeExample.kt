package com.example.quran.comparison

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.InterfaceLayoutDirection
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.LineSpacing
import com.example.quran.core.model.AyahRef
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.feature.settings.reading.TextPreview
import com.example.quran.feature.settings.reading.TextSample
import com.example.quran.feature.settings.reading.controls.typography.LineSpacingPicker
import com.example.quran.feature.settings.reading.controls.typography.TextSizeControls
import com.example.quran.offscreen.standins.offscreenReadingStore
import kotlinx.coroutines.runBlocking

/** Use the existing verified local installation and the same reference as the reading settings. */
internal fun readingSample(): TextSample {
    val settings = ReadingSettings()
    val store = offscreenReadingStore()
    return runBlocking {
        val repo = QuranRepository(store)
        val metadata = repo.loadMetadata()
        val quran = repo.loadQuran(metadata, repo.readingPack(metadata))
        val translation = repo.loadTranslation(checkNotNull(settings.translationId) { "The two-size comparison requires a default translation" })
        val first = AyahRef(1, 1)
        TextSample(
            quran.arabicIn(settings.arabicFont.script).ayah(first),
            translation.plain.ayah(first),
            "${metadata.surah(first.surah).transliteratedName} ${first.surah}:${first.ayah}",
        )
    }
}

@Composable
internal fun SizeExample(state: ComparisonState, sample: TextSample, trial: Boolean, modifier: Modifier) {
    val c = QuranTheme.colors
    val t = QuranTheme.typography
    val settings = state.settings
    Column(modifier.padding(horizontal = Spacing.pageSide, vertical = Spacing.xl)) {
        FlowRow(Modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            QuranText(if (trial) "Tatmain + Compose Unstyled" else "Tatmain", t.body, Modifier.padding(end = Spacing.s))
            QuranText(if (trial) "Integrated" else "Before", t.caption, color = c.textSecondary)
        }
        HairlineDivider(Modifier.padding(top = Spacing.l))
        QuranText("Text size", t.title, Modifier.padding(top = Spacing.xl))
        val change: ((ReadingSettings) -> ReadingSettings) -> Unit = { update -> state.settings = update(state.settings) }
        if (trial) {
            TextSizeControls(settings, change, emptyList(), sample)
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides InterfaceLayoutDirection) { TextPreview(sample, settings) }
            Spacer(Modifier.height(Spacing.l))
            OriginalSizes(settings, change)
        }
        QuranText("Line spacing", t.label, Modifier.padding(top = Spacing.xl, bottom = Spacing.m), color = c.ornamentText)
        val choose: (LineSpacing) -> Unit = { state.settings = state.settings.copy(lineSpacing = it) }
        if (trial) LineSpacingPicker(settings.lineSpacing, choose) else OriginalSpacing(settings.lineSpacing, choose)
    }
}
