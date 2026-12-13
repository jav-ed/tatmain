package com.example.quran.feature.settings.reading.controls.typography

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.Stepper
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.translationFace
import com.example.quran.core.design.typography.translationStyle
import com.example.quran.core.model.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.MIN_TRANSLATION_SIZE
import com.example.quran.core.settings.MAX_TRANSLATION_SIZE
import com.example.quran.core.settings.translation.LocalTranslationSizeChoices

/** The same size control for each additional source; a name gets its own line even with large device text. */
@Composable
internal fun AdditionalSizeControls(settings: ReadingSettings, translations: List<TranslationChoice>) {
    if (settings.extraTranslationIds.isEmpty()) return
    val choices = LocalTranslationSizeChoices.current
    val sizes by choices.state.collectAsState()
    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        QuranText("Additional translations", type.label, color = colors.ornamentText, modifier = Modifier.semantics { heading() })
        settings.extraTranslationIds.forEachIndexed { index, id ->
            val translation = translations.singleOrNull { it.id == id }
                ?: error("Additional translation size control needs exactly one catalogue entry for $id")
            if (index > 0) HairlineDivider()
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                // Metadata uses the source's script face too; imported translation passages stay in the reader.
                val nameStyle = translationStyle(translationFace(id, settings.translationFont), type.body.fontSize.value, settings.lineSpacing)
                QuranText(translation.label, nameStyle.copy(textDirection = TextDirection.ContentOrLtr))
                QuranText(if (id in sizes.overrides) "Custom size" else "Same as translation size", type.caption.copy(textDirection = TextDirection.ContentOrLtr), color = colors.textSecondary)
                val size = sizes.sizeFor(id, settings.translationSize)
                Stepper(
                    valueText = size.toInt().toString(),
                    canDecrease = size > MIN_TRANSLATION_SIZE,
                    canIncrease = size < MAX_TRANSLATION_SIZE,
                    onDecrease = { choices.adjust(id, settings.translationSize, -2f) },
                    onIncrease = { choices.adjust(id, settings.translationSize, 2f) },
                    decreaseLabel = "Make ${translation.label} smaller",
                    increaseLabel = "Make ${translation.label} larger",
                    valueWidth = 40.dp,
                    atStart = true,
                )
                if (id in sizes.overrides) TextButton("Use translation size", { choices.followSharedSize(id) })
            }
        }
    }
}
