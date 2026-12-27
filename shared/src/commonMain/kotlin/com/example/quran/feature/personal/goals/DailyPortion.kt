package com.example.quran.feature.personal.goals

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.controls.RingButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PersonalGoalText

/** Keep the same figure in both modes. Separate the unit visually, but announce a single whole amount. */
@Composable
internal fun DailyPortion(
    count: Int,
    adjustable: Boolean,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    val type = QuranTheme.typography
    val unit = if (count == 1) PersonalGoalText.ayahADay else PersonalGoalText.ayatADay
    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
        if (adjustable) RingButton(LucideIcons.Minus, PersonalGoalText.fewer, onDecrease, enabled = canDecrease)
        Column(
            Modifier.weight(1f).clearAndSetSemantics {
                text = AnnotatedString("$count $unit")
                liveRegion = LiveRegionMode.Polite
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            QuranText(count.toString(), type.title.copy(fontFeatureSettings = "lnum, tnum"))
            QuranText(unit, type.body, color = QuranTheme.colors.textSecondary, textAlign = TextAlign.Center)
        }
        if (adjustable) RingButton(LucideIcons.Plus, PersonalGoalText.more, onIncrease, enabled = canIncrease)
    }
}
