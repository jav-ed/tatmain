package com.example.quran.core.design.components.downloads.pick

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme

/**
 * The bar at the foot of a list while the reader picks several: what is chosen and how big it is in total on the left, the one button on the right. With nothing chosen it says how to choose and the
 * button waits (a bar that vanished would make the list jump, and a button that asks for nothing would be a dead end). With a large text the button goes under the words, across the width,
 * so neither is cut. It stands on the raised paper under a hairline, as the controls at the foot of a page do. A sheet, whose own frame already keeps the sides, passes no [sidePadding].
 */
@Composable
fun PickBar(chosen: String, detail: String, getWords: String, enabled: Boolean, onGet: () -> Unit, sidePadding: Dp = Spacing.pageSide) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    HairlineDivider()
    val words: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(chosen, typography.body.copy(fontWeight = FontWeight.SemiBold))
            QuranText(detail, typography.caption, color = colors.textSecondary)
        }
    }
    if (isLargeText()) {
        Column(Modifier.fillMaxWidth().background(colors.surface).padding(horizontal = sidePadding, vertical = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            words(Modifier)
            PrimaryButton(getWords, onGet, Modifier.fillMaxWidth(), enabled)
        }
    } else {
        Row(Modifier.fillMaxWidth().background(colors.surface).padding(horizontal = sidePadding, vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
            words(Modifier.weight(1f))
            PrimaryButton(getWords, onGet, enabled = enabled)
        }
    }
}
