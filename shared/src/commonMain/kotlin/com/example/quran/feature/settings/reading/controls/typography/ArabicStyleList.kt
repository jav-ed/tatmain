package com.example.quran.feature.settings.reading.controls.typography

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.pickers.ChosenRing
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.ArabicFont
import com.example.quran.core.design.typography.LocalArabicSamples
import com.example.quran.core.design.typography.family
import com.example.quran.core.model.ArabicScript

/**
 * The choice of the Arabic style (features R5 and R18) in the way of the other pages of the settings: on the paper, a hairline between the rows, no boxes. Each row shows the
 * Bismillah of its script in its own font, so the reader sees what they pick before picking it and sees the Indo-Pak spelling next to the Madani one, then the name of the style
 * and of its script. The chosen row has its name in the accent and a thin ring at the end that fills and takes a tick, gliding in at the pace of the app. Nothing is boxed or washed.
 */
@Composable
fun ArabicStyleList(selected: ArabicFont, showHeading: Boolean = true, onPick: (ArabicFont) -> Unit) {
    val samples = LocalArabicSamples.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        if (showHeading) QuranText("Arabic", QuranTheme.typography.label, color = QuranTheme.colors.ornamentText)
        Column {
            ArabicFont.choices.forEachIndexed { index, font ->
                if (index > 0) HairlineDivider()
                ArabicStyleRow(font, samples?.getValue(font.script), font == selected) { onPick(font) }
            }
        }
    }
}

@Composable
private fun ArabicStyleRow(font: ArabicFont, sample: String?, selected: Boolean, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val ink by animateColorAsState(if (selected) colors.accent else colors.text, motionSpec(Motion.QUICK_MILLIS))
    Box(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = Spacing.l),
    ) {
        // The sample is centred and the ring is at the end: from large text the sample is wide enough to reach it, so its sides leave the room of the ring and a gap (a Bismillah that does not fit wraps).
        Column(Modifier.fillMaxWidth().padding(horizontal = if (isLargeText()) Spacing.xxl else Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            // The line keeps the generous height of the Arabic faces, so no mark above or below a letter is cut.
            if (sample != null) QuranText(sample, typography.arabic.copy(fontFamily = font.family(), fontSize = SAMPLE_SIZE.sp, lineHeight = (SAMPLE_SIZE * 1.9f).sp), textAlign = TextAlign.Center)
            QuranText(font.displayName, typography.body.copy(fontWeight = FontWeight.SemiBold), color = ink, textAlign = TextAlign.Center)
            QuranText(scriptNote(font.script), typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
        }
        ChosenRing(selected, Modifier.align(Alignment.CenterEnd))
    }
}

// What the script is, in our own words: the Indo-Pak text is spelled its own way, so the reader knows that it is not the Madani text in another look.
private fun scriptNote(script: ArabicScript): String = when (script) {
    ArabicScript.Madani -> "Madani script"
    // No row offers this script since 2026-12-03 (ArabicFont.choices); the line stays for the day it returns.
    ArabicScript.IndoPak -> "Indo-Pak script, spelled its own way"
    ArabicScript.IndoPakSigns -> "Indo-Pak script, with the signs of the printed copies"
}

private const val SAMPLE_SIZE = 28
