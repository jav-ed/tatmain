package com.example.quran.offscreen

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp

/**
 * `explain: 2:3 | 2 | 12` touches the raised number 2 in the translation of 2:3, that many dp beside its middle (0 when none is said), as a finger does that misses it a little.
 * It is a real touch on the text and not the action a screen reader calls, so it proves that the number takes the tap and the ayah under it does not.
 */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.touchExplanation(value: String) {
    val (ayah, number, beside) = (value.split('|').map { it.trim() } + "0").take(3)
    val explains = SemanticsMatcher("offers 'explanation $number'") { node ->
        node.config.getOrNull(SemanticsActions.CustomActions).orEmpty().any { it.label.endsWith("explanation $number") }
    }
    val line = onNode(explains and hasAnyAncestor(hasTestTag("reader-ayah-$ayah")), useUnmergedTree = true)
    val layouts = mutableListOf<TextLayoutResult>()
    line.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
    val layout = layouts.single()
    val text = layout.layoutInput.text
    val span = text.spanStyles.single { text.substring(it.start, it.end) == number }
    line.performTouchInput { click(layout.getBoundingBox(span.start).center + Offset(beside.toFloat().dp.toPx(), 0f)) }
}
