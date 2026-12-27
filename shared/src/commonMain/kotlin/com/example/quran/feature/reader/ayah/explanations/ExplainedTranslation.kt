package com.example.quran.feature.reader.ayah.explanations

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.ReaderPageText
import com.example.quran.core.model.translation.Explanations

/**
 * A translation whose translators explain their own words (owner, 2026-12-23). While reading only small raised numbers show. A tap on one opens its explanation right under the ayah, where the eye
 * already is, a second tap closes it, and from there the others of the ayah are one tap away. With [alwaysOpen], a setting, all of them stand under the ayah like in a book, for studying. [openAtFirst] is the number of one that already stands open, because the reader was sent to it.
 */
@Composable
internal fun ExplainedTranslation(raw: String, explanations: List<String>, alwaysOpen: Boolean, openAtFirst: Int?, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val line = remember(raw) { Explanations.read(raw) }
    require(openAtFirst == null || openAtFirst in 1..explanations.size) { "Explanation $openAtFirst was to be open, and this ayah has ${explanations.size}" }
    // Kept while the ayah scrolls away and comes back.
    var open by rememberSaveable(raw) { mutableStateOf(openAtFirst ?: NONE) }
    // What stood there last, so the words stay while the card closes.
    var shown by remember(raw) { mutableStateOf(open) }
    var rightToLeft by remember(raw) { mutableStateOf(false) }
    fun show(which: Int) {
        open = if (open == which) NONE else which
        if (open != NONE) shown = open
    }
    Column(modifier) {
        ExplainedText(line, open.takeIf { it > 0 && !alwaysOpen }, style, color, onNumber = if (alwaysOpen) null else ::show, onLayout = { rightToLeft = it.getParagraphDirection(0) == ResolvedTextDirection.Rtl })
        // The number stands on the side where the language of the translation begins its lines.
        CompositionLocalProvider(LocalLayoutDirection provides if (rightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            if (alwaysOpen) {
                Box(Modifier.padding(top = Spacing.m, bottom = Spacing.s).width(RULE_WIDTH).height(HAIRLINE).background(QuranTheme.colors.ornament))
                ExplanationList(explanations.indices.toList(), explanations, style, color, QuranTheme.colors.ornamentText)
            } else {
                AnimatedVisibility(open != NONE, enter = expandVertically(motionSpec()) + fadeIn(motionSpec()), exit = shrinkVertically(motionSpec()) + fadeOut(motionSpec())) {
                    val more = shown != ALL && explanations.size > 1
                    // The ground of a card and not a wash: an ayah that is recited or marked already has a wash, and the explanation must stand out on it too.
                    Column(
                        Modifier.padding(top = Spacing.m).fillMaxWidth().background(QuranTheme.colors.surface, ControlStyle.standard).border(HAIRLINE, QuranTheme.colors.divider, ControlStyle.standard)
                            .padding(start = Spacing.m, end = Spacing.m, top = Spacing.m, bottom = if (more) Spacing.xs else Spacing.m),
                    ) {
                        ExplanationList(if (shown == ALL) explanations.indices.toList() else listOf(shown - 1), explanations, style, color, QuranTheme.colors.accent)
                        if (more) TextButton(if (explanations.size == 2) ReaderPageText.bothExplanations else ReaderPageText.allExplanations(explanations.size), { show(ALL) }, atStart = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExplanationList(which: List<Int>, explanations: List<String>, style: TextStyle, color: Color, numberColor: Color) {
    val small = style.copy(fontSize = style.fontSize * SMALLER, lineHeight = style.lineHeight * SMALLER)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        for (index in which) {
            Row {
                QuranText("${index + 1}", small.copy(fontWeight = FontWeight.SemiBold), Modifier.widthIn(min = NUMBER_WIDTH), color = numberColor)
                QuranText(explanations[index], small, Modifier.weight(1f), color = color)
            }
        }
    }
}

private const val NONE = 0
private const val ALL = -1
private const val SMALLER = 0.88f
private val NUMBER_WIDTH = 20.dp
private val RULE_WIDTH = 44.dp
