package com.example.quran.comparison

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composeunstyled.Tab
import com.composeunstyled.TabList
import com.composeunstyled.UnstyledTabGroup
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.RingButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.InterfaceLayoutDirection
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.LineSpacing
import com.example.quran.core.model.AyahRef
import com.example.quran.core.settings.MAX_ARABIC_SIZE
import com.example.quran.core.settings.MAX_TRANSLATION_SIZE
import com.example.quran.core.settings.MIN_ARABIC_SIZE
import com.example.quran.core.settings.MIN_TRANSLATION_SIZE
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.feature.settings.reading.TextPreview
import com.example.quran.feature.settings.reading.TextSample
import com.example.quran.feature.settings.reading.controls.typography.LineSpacingPicker
import com.example.quran.feature.settings.reading.controls.typography.TextSizeControls
import com.example.quran.offscreen.offscreenReadingStore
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
            QuranText(if (trial) "Prototype" else "Current", t.caption, color = c.textSecondary)
        }
        HairlineDivider(Modifier.padding(top = Spacing.l))
        QuranText("Text size", t.title, Modifier.padding(top = Spacing.xl))
        // This preview pairs Arabic with English. Mirror the controls independently of the languages being read.
        CompositionLocalProvider(LocalLayoutDirection provides InterfaceLayoutDirection) {
            TextPreview(sample, settings)
        }
        Spacer(Modifier.height(Spacing.l))
        if (trial) {
            SizeRuler("Arabic size", settings.arabicSize, MIN_ARABIC_SIZE.toInt()..MAX_ARABIC_SIZE.toInt()) {
                state.settings = state.settings.copy(arabicSize = it)
            }
            HairlineDivider(Modifier.padding(vertical = Spacing.s))
            SizeRuler("Translation size", settings.translationSize, MIN_TRANSLATION_SIZE.toInt()..MAX_TRANSLATION_SIZE.toInt()) {
                state.settings = state.settings.copy(translationSize = it)
            }
        } else {
            // The default preview has one translation. Additional size overrides belong to a reader's own store.
            TextSizeControls(settings, { update -> state.settings = update(state.settings) }, emptyList())
        }
        QuranText("Line spacing", t.label, Modifier.padding(top = Spacing.xl, bottom = Spacing.m), color = c.ornamentText)
        val choose: (LineSpacing) -> Unit = { state.settings = state.settings.copy(lineSpacing = it) }
        if (trial) SpacingTabs(settings.lineSpacing, choose) else LineSpacingPicker(settings.lineSpacing, choose)
    }
}

@Composable
private fun SizeRuler(label: String, size: Float, range: IntRange, change: (Float) -> Unit) {
    val value = size.toInt()
    val t = QuranTheme.typography
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        QuranText(label, t.entry, Modifier.weight(1f))
        QuranText(value.toString(), t.figure)
    }
    // A drag or an arrow key reaches every whole size. The buttons retain the app's two-unit adjustment.
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RingButton(LucideIcons.Minus, "Decrease $label", { change((size - 2f).coerceAtLeast(range.first.toFloat())) }, enabled = value > range.first)
        TrialSlider(value, range, label, value.toString(), { change(it.toFloat()) }, true, Modifier.weight(1f).testTag(label))
        RingButton(LucideIcons.Plus, "Increase $label", { change((size + 2f).coerceAtMost(range.last.toFloat())) }, enabled = value < range.last)
    }
}

@Composable
private fun SpacingTabs(spacing: LineSpacing, choose: (LineSpacing) -> Unit) {
    val c = QuranTheme.colors
    val shape = RoundedCornerShape(14.dp)
    UnstyledTabGroup(spacing, choose, LineSpacing.entries, Modifier.fillMaxWidth()) {
        TabList {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                for (choice in LineSpacing.entries) {
                    val chosen = choice == spacing
                    val border by animateColorAsState(if (chosen) c.ornamentText else c.divider, motionSpec())
                    val ink by animateColorAsState(if (chosen) c.ornamentText else c.textSecondary, motionSpec())
                    Tab(
                        key = choice, indication = LocalIndication.current, contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).clip(shape).background(if (chosen) c.surface else c.background)
                            .border(if (chosen) 1.5.dp else 1.dp, border, shape).testTag("spacing-${choice.name}"),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.m), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Canvas(Modifier.size(42.dp, 32.dp)) {
                                    val gap = (5 + choice.ordinal * 3).dp.toPx()
                                    for (line in -1..1) {
                                        val y = center.y + line * gap
                                        drawLine(ink, Offset(if (line == 0) size.width * 0.28f else 0f, y), Offset(size.width, y), 2.dp.toPx(), StrokeCap.Round)
                                    }
                                }
                                if (chosen) LucideIcon(LucideIcons.Check, ink, Modifier.align(Alignment.TopEnd).padding(end = Spacing.s), size = 14.dp)
                            }
                            QuranText(choice.displayName, QuranTheme.typography.label, Modifier.padding(top = Spacing.s), color = c.text, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}
