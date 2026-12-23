package com.example.quran.feature.surahlist.search.results

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme

/**
 * A translation line with the typed words marked in it: heavier, and with a gold rule under them, so a match is found by the eye without a wash of color over the words. The rule follows each line
 * the match runs over. Arabic results keep a wash instead: a rule under an Arabic line would run through its marks below the letters.
 */
@Composable
internal fun MatchedText(text: String, ranges: List<IntRange>, style: TextStyle, modifier: Modifier = Modifier, onLaidOut: (TextLayoutResult) -> Unit = {}) {
    val gold = QuranTheme.colors.ornament
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val marked = remember(text, ranges) {
        buildAnnotatedString {
            append(text)
            for (range in ranges) addStyle(SpanStyle(fontWeight = FontWeight.Bold), range.first, range.last + 1)
        }
    }
    QuranText(
        text = marked,
        style = style,
        modifier = modifier.drawBehind {
            val laid = layout ?: return@drawBehind
            for (range in ranges) for (line in laid.getLineForOffset(range.first)..laid.getLineForOffset(range.last)) {
                val onLine = range.filter { laid.getLineForOffset(it) == line }.map(laid::getBoundingBox)
                if (onLine.isEmpty()) continue
                val left = onLine.minOf { it.left }
                drawRect(gold, Offset(left, laid.getLineBaseline(line) + RULE_BELOW.toPx()), Size(onLine.maxOf { it.right } - left, RULE.toPx()))
            }
        },
        onTextLayout = { layout = it; onLaidOut(it) },
    )
}

private val RULE = 2.dp
private val RULE_BELOW = 3.dp
