package com.example.quran.feature.settings.reading.controls.typography

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.RingButton
import com.example.quran.core.design.components.controls.seek.bar.ValueRuler
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.interfaceDirection
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.theme.TypographyPreview
import com.example.quran.core.design.typography.resized
import com.example.quran.core.design.typography.translationFace
import com.example.quran.core.language.words.SettingsReadingText
import com.example.quran.feature.settings.reading.TextPreview
import com.example.quran.feature.settings.reading.TextSample
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.MAX_ARABIC_SIZE
import com.example.quran.core.settings.MAX_TRANSLATION_SIZE
import com.example.quran.core.settings.MIN_ARABIC_SIZE
import com.example.quran.core.settings.MIN_TRANSLATION_SIZE
import com.example.quran.core.settings.ReadingSettings
import kotlin.math.roundToInt

@Composable
fun TextSizeControls(
    settings: ReadingSettings,
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
    translations: List<TranslationChoice>,
    sample: TextSample? = null,
) {
    // A drag previews locally. Only the settled size changes the typography of the entire app.
    val arabic = remember(settings.arabicSize) { mutableStateOf<Float?>(null) }
    val translation = remember(settings.translationSize) { mutableStateOf<Float?>(null) }
    Column {
        if (sample != null) {
            SizePreview(sample, settings, arabic.value, translation.value)
            Spacer(Modifier.height(Spacing.l))
        }
        SizeRuler(SettingsReadingText.arabicSize, settings.arabicSize, MIN_ARABIC_SIZE..MAX_ARABIC_SIZE, draft = arabic,
            onStep = { delta -> onChange { it.copy(arabicSize = (it.arabicSize + delta).coerceIn(MIN_ARABIC_SIZE, MAX_ARABIC_SIZE)) } },
            onSet = { size -> onChange { it.copy(arabicSize = size) } },
        )
        HairlineDivider(Modifier.padding(vertical = Spacing.s))
        SizeRuler(SettingsReadingText.translationSize, settings.translationSize, MIN_TRANSLATION_SIZE..MAX_TRANSLATION_SIZE, draft = translation,
            onStep = { delta -> onChange { it.copy(translationSize = (it.translationSize + delta).coerceIn(MIN_TRANSLATION_SIZE, MAX_TRANSLATION_SIZE)) } },
            onSet = { size -> onChange { it.copy(translationSize = size) } },
        )
        if (settings.extraTranslationIds.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.l))
            AdditionalSizeControls(settings, translations)
        }
    }
}

@Composable
private fun SizePreview(sample: TextSample, settings: ReadingSettings, arabic: Float?, translation: Float?) {
    val type = QuranTheme.typography
    val current = if (arabic == null && translation == null) settings else settings.copy(
        arabicSize = arabic ?: settings.arabicSize,
        translationSize = translation ?: settings.translationSize,
    )
    val preview = if (current === settings) type else type.resized(
        current.arabicSize, current.translationSize, translationFace(current.translationId, current.translationFont), current.lineSpacing,
    )
    CompositionLocalProvider(LocalLayoutDirection provides interfaceDirection()) {
        TypographyPreview(preview) { TextPreview(sample, current) }
    }
}

@Composable
internal fun SizeRuler(
    label: String,
    size: Float,
    range: ClosedFloatingPointRange<Float>,
    onStep: (Float) -> Unit,
    onSet: (Float) -> Unit,
    draft: MutableState<Float?> = remember(label, size) { mutableStateOf<Float?>(null) },
    labelStyle: TextStyle = QuranTheme.typography.entry,
    decreaseLabel: String = SettingsReadingText.decrease(label),
    increaseLabel: String = SettingsReadingText.increase(label),
) {
    // Pinch zoom keeps its fractional size until the reader moves the ruler.
    val shown = draft.value ?: size
    val value = shown.roundToInt()
    val stops = range.start.toInt()..range.endInclusive.toInt()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        QuranText(label, labelStyle, Modifier.weight(1f))
        QuranText(value.toString(), QuranTheme.typography.figure)
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RingButton(LucideIcons.Minus, decreaseLabel, { onStep(-2f) }, enabled = shown > range.start)
        ValueRuler(
            value, stops, label, value.toString(),
            change = { draft.value = it.toFloat() },
            modifier = Modifier.weight(1f).testTag(label),
            onChangeFinished = {
                draft.value?.let { if (it != size) onSet(it) }
                draft.value = null
            },
        )
        RingButton(LucideIcons.Plus, increaseLabel, { onStep(2f) }, enabled = shown < range.endInclusive)
    }
}
