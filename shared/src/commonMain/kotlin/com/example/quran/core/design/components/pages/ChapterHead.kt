package com.example.quran.core.design.components.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The head of a sheet about one surah, set like the opening of a chapter: its Arabic name large in the middle, under it a line of what it is ([line], "2 · Al-Baqara · Madinah") and the drop between two
 * rules. [arabicName] is the source's own Arabic text, as imported.
 */
@Composable
fun ChapterHead(arabicName: String, line: String, modifier: Modifier = Modifier) {
    val typography = QuranTheme.typography
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s), horizontalAlignment = Alignment.CenterHorizontally) {
        QuranText(arabicName, typography.arabicWords.copy(fontSize = ARABIC_SIZE, lineHeight = ARABIC_LINE, textAlign = TextAlign.Center), modifier = Modifier.semantics { heading() })
        QuranText(line, typography.caption.copy(textAlign = TextAlign.Center), color = QuranTheme.colors.textSecondary)
        QuranTheme.parts.chapterMark(Modifier)
    }
}

private val ARABIC_SIZE = 36.sp
private val ARABIC_LINE = 60.sp
