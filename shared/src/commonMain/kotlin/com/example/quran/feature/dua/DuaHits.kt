package com.example.quran.feature.dua

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.emblems.EmblemKind
import com.example.quran.core.design.marks.emblems.EmblemMark
import com.example.quran.core.design.motion.rowMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.dua.Dua
import com.example.quran.core.model.QuranMetadata

/**
 * The page while the field holds a word: the duas whose names hold it, each as a [DuaRow], or, when none does, the open hands and two plain lines. [topicOf] names the topic of a dua in gold on its row, for
 * the first page where the hits come from every topic; the page of a topic passes null. The rows glide as the word grows and shrinks the list ([rowMotion]).
 */
internal fun LazyListScope.hits(found: List<Dua>, metadata: QuranMetadata, topicOf: ((Dua) -> String)?, onOpen: (duaId: String) -> Unit) {
    if (found.isEmpty()) {
        item(key = "nothing-found") { NothingFound() }
        return
    }
    itemsIndexed(found, key = { _, dua -> dua.id }) { index, dua ->
        Column(rowMotion()) {
            if (index > 0) HairlineDivider()
            DuaRow(dua.title, DuaWords.sizeLine(dua, metadata), onClick = { onOpen(dua.id) }, topic = topicOf?.invoke(dua))
        }
    }
}

// Nothing has that word in its name: a small scene and not a line of words alone.
@Composable
private fun NothingFound() {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Column(Modifier.fillMaxWidth().padding(top = Spacing.xxl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        EmblemMark(EmblemKind.OpenHands, 96.dp, behind = colors.background, drawOn = true)
        QuranText(DuaWords.NOTHING_FOUND, typography.entry, textAlign = TextAlign.Center)
        QuranText(DuaWords.TRY_FEWER, typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
    }
}
