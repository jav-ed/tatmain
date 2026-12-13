package com.example.quran.feature.settings.reading.controls.typography

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.StepperRow
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.settings.MAX_ARABIC_SIZE
import com.example.quran.core.settings.MAX_TRANSLATION_SIZE
import com.example.quran.core.settings.MIN_ARABIC_SIZE
import com.example.quran.core.settings.MIN_TRANSLATION_SIZE
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.model.TranslationChoice

/** The sizes of the Arabic and of the translation, as two rows with a hairline between them. The preview above them shows the result. Additional sources can choose sizes below these shared controls. */
@Composable
fun TextSizeControls(settings: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit, translations: List<TranslationChoice>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        Column {
            SizeRow(
                title = "Arabic size",
                size = settings.arabicSize,
                range = MIN_ARABIC_SIZE..MAX_ARABIC_SIZE,
                onDecrease = { onChange { it.copy(arabicSize = (it.arabicSize - SIZE_STEP).coerceAtLeast(MIN_ARABIC_SIZE)) } },
                onIncrease = { onChange { it.copy(arabicSize = (it.arabicSize + SIZE_STEP).coerceAtMost(MAX_ARABIC_SIZE)) } },
            )
            HairlineDivider()
            SizeRow(
                title = "Translation size",
                size = settings.translationSize,
                range = MIN_TRANSLATION_SIZE..MAX_TRANSLATION_SIZE,
                onDecrease = { onChange { it.copy(translationSize = (it.translationSize - SIZE_STEP).coerceAtLeast(MIN_TRANSLATION_SIZE)) } },
                onIncrease = { onChange { it.copy(translationSize = (it.translationSize + SIZE_STEP).coerceAtMost(MAX_TRANSLATION_SIZE)) } },
            )
        }
        AdditionalSizeControls(settings, translations)
    }
}

@Composable
private fun SizeRow(title: String, size: Float, range: ClosedFloatingPointRange<Float>, onDecrease: () -> Unit, onIncrease: () -> Unit) {
    // One width for both sizes keeps the two pairs of rings aligned whatever the digits.
    StepperRow(
        title, size.toInt().toString(), SIZE_VALUE_WIDTH,
        onDecrease = onDecrease, onIncrease = onIncrease,
        canDecrease = size > range.start, canIncrease = size < range.endInclusive,
        modifier = Modifier.heightIn(min = 60.dp),
        labelStyle = QuranTheme.typography.body.copy(fontWeight = FontWeight.SemiBold),
    )
}

private val SIZE_VALUE_WIDTH = 40.dp
private const val SIZE_STEP = 2f
