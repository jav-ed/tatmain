package com.example.quran.feature.dua.categories

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.pages.PageSectionHead
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.rowMotion
import com.example.quran.core.dua.Dua
import com.example.quran.core.model.QuranMetadata
import com.example.quran.feature.dua.DuaRow
import com.example.quran.feature.dua.DuaWords

/**
 * "Your duas" on the first page, above Browse (Project_Manag/Docs/Dua/Redesign/pages.md): the duas the reader saved, the newest first, as the rows of the search (the name, the topic in gold, what the dua is).
 * Three show at first and "Show all N" opens the rest where they stand ([showAll], the reader's own state), so a reader with many saved duas does not push Browse out of sight and nothing is hidden for good.
 * With nothing saved there is no section at all, not an empty one. [saved] holds only duas the build knows: the caller drops the ids of a list this build does not hold.
 */
internal fun LazyListScope.yourDuas(
    saved: List<Dua>,
    metadata: QuranMetadata,
    topicOf: (Dua) -> String,
    showAll: Boolean,
    onShowAll: (Boolean) -> Unit,
    onOpen: (duaId: String) -> Unit,
) {
    if (saved.isEmpty()) return
    item(key = "yours") { PageSectionHead(DuaWords.YOURS, Modifier.padding(top = Spacing.xl, bottom = Spacing.xs)) }
    val shown = if (showAll) saved else saved.take(SHOWN_AT_FIRST)
    itemsIndexed(shown, key = { _, dua -> "yours:${dua.id}" }) { index, dua ->
        Column(rowMotion()) {
            if (index > 0) HairlineDivider()
            DuaRow(dua.title, DuaWords.sizeLine(dua, metadata), onClick = { onOpen(dua.id) }, topic = topicOf(dua))
        }
    }
    if (saved.size > SHOWN_AT_FIRST) {
        item(key = "yours-more") { TextButton(if (showAll) DuaWords.SHOW_FEWER else DuaWords.showAll(saved.size), { onShowAll(!showAll) }, atStart = true) }
    }
}

private const val SHOWN_AT_FIRST = 3
