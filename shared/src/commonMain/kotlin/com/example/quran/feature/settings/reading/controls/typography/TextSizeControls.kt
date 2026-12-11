package com.example.quran.feature.settings.reading.controls.typography

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.Stepper
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.settings.MAX_ARABIC_SIZE
import com.example.quran.core.settings.MAX_TRANSLATION_SIZE
import com.example.quran.core.settings.MIN_ARABIC_SIZE
import com.example.quran.core.settings.MIN_TRANSLATION_SIZE
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.model.TranslationChoice

/** The sizes of the Arabic and of the translation, as two rows with a hairline between them, and the line spacing as cards of drawings. The preview above them shows the result. Additional sources can choose sizes below these shared controls. */
@Composable
fun TextSizeControls(settings: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit, translations: List<TranslationChoice>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        Column {
            SizeRow(
                title = "Arabic size",
                value = settings.arabicSize.toInt().toString(),
                onDecrease = { onChange { it.copy(arabicSize = (it.arabicSize - SIZE_STEP).coerceAtLeast(MIN_ARABIC_SIZE)) } },
                onIncrease = { onChange { it.copy(arabicSize = (it.arabicSize + SIZE_STEP).coerceAtMost(MAX_ARABIC_SIZE)) } },
            )
            HairlineDivider()
            SizeRow(
                title = "Translation size",
                value = settings.translationSize.toInt().toString(),
                onDecrease = { onChange { it.copy(translationSize = (it.translationSize - SIZE_STEP).coerceAtLeast(MIN_TRANSLATION_SIZE)) } },
                onIncrease = { onChange { it.copy(translationSize = (it.translationSize + SIZE_STEP).coerceAtMost(MAX_TRANSLATION_SIZE)) } },
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            QuranText("Line spacing", QuranTheme.typography.label, color = QuranTheme.colors.ornamentText)
            LineSpacingPicker(settings.lineSpacing) { spacing -> onChange { it.copy(lineSpacing = spacing) } }
        }
        AdditionalSizeControls(settings, translations)
    }
}

@Composable
private fun SizeRow(title: String, value: String, onDecrease: () -> Unit, onIncrease: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
        QuranText(title, QuranTheme.typography.body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
        // One width for both sizes, so the two pairs of rings stand one above the other whatever the digits (a 1 is narrower than a 3).
        Stepper(valueText = value, onDecrease = onDecrease, onIncrease = onIncrease, valueWidth = SIZE_VALUE_WIDTH, atEnd = true)
    }
}

private val SIZE_VALUE_WIDTH = 40.dp
private const val SIZE_STEP = 2f
