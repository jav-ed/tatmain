package com.example.quran.feature.surahlist

import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SurahsListText
import com.example.quran.core.model.AyahRef
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.components.rows.MenuRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import com.example.quran.core.design.components.rememberSurahOrigin
import com.example.quran.core.design.components.controls.buttons.TextButton
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.selection.NavigationTabs
import com.example.quran.core.design.components.controls.seek.edge.FastScroller
import com.example.quran.core.design.components.fields.SearchDoor
import com.example.quran.core.design.components.pages.PageHeader
import com.example.quran.core.design.components.rows.places.PlaceRow
import com.example.quran.core.design.components.rows.places.RowAudio
import com.example.quran.core.design.components.rows.places.SurahRow
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.model.QuranMetadata

/**
 * The page itself while nothing is searched: its name, the door to the search, the ways to browse (feature N3) and the list. The door and the tabs scroll away with the list, so the
 * entries take the whole screen.
 */
@Composable
internal fun BrowseList(
    metadata: QuranMetadata,
    continueFrom: AyahRef?,
    browseBy: BrowseBy,
    onBrowseBy: (BrowseBy) -> Unit,
    listState: LazyListState,
    onSearch: () -> Unit,
    onRecent: (() -> Unit)?,
    onOpen: (surah: Int, ayah: Int) -> Unit,
    onBack: () -> Unit,
    /** A held row, which asks what to do with it ([PlaceSheet]). */
    onHold: (HeldPlace) -> Unit,
    /** Whether every row carries a play glyph (the reader's setting); the bars of the playing row show either way. */
    playButtons: Boolean,
    onListen: (BrowseBy, index: Int) -> Unit,
    audioOf: (BrowseBy, index: Int) -> RowAudio,
) {
    Column(Modifier.fillMaxSize()) {
        PageHeader(SharedPagesText.allSurahs, onBack) {
            if (onRecent != null) TextButton(SurahsListText.recent, onRecent, Modifier.heightIn(min = Spacing.touchTarget))
        }
        // The list and its quick scroll share the room under the header.
        Box(Modifier.fillMaxSize()) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                item(key = "search") {
                    // One leading item keeps the quick-scroll indices stable with or without a saved place.
                    if (continueFrom != null) {
                        val chapter = metadata.surah(continueFrom.surah)
                        MenuRow(SharedPagesText.continueReading, "${chapter.transliteratedName} · ${SharedPagesText.ayahOf(continueFrom.ayah, chapter.ayahCount)}",
                            { onOpen(continueFrom.surah, continueFrom.ayah) },
                            Modifier.padding(horizontal = Spacing.pageSide), icon = LucideIcons.BookOpenText)
                    }
                    SearchDoor(SURAH_SEARCH_HINT, onSearch, Modifier.padding(horizontal = Spacing.pageSide).padding(top = Spacing.l, bottom = Spacing.m), shortHint = SURAH_SEARCH_SHORT_HINT)
                }
                item(key = "tabs") {
                    NavigationTabs(BrowseBy.entries.map { it.label }, selected = browseBy.ordinal, onSelect = { onBrowseBy(BrowseBy.entries[it]) }, modifier = Modifier.padding(horizontal = Spacing.pageSide).padding(bottom = Spacing.s))
                }
                if (browseBy == BrowseBy.Surah) {
                    items(metadata.surahs, key = { it.number }) { surah ->
                        val origin = rememberSurahOrigin(surah.number)
                        val audio = audioOf(BrowseBy.Surah, surah.number - 1)
                        SurahRow(
                            surah = surah,
                            numberModifier = origin.anchor,
                            onClick = {
                                // A playing row shows audio bars in place of its number.
                                if (audio == RowAudio.None) origin.begin()
                                onOpen(surah.number, 1)
                            },
                            onLongClick = { onHold(HeldPlace(BrowseBy.Surah, surah.number - 1)) },
                            longClickLabel = HOLD_LABEL,
                            onListen = { onListen(BrowseBy.Surah, surah.number - 1) }.takeIf { playButtons },
                            audio = audio,
                        )
                    }
                } else {
                    itemsIndexed(browseBy.starts(metadata), key = { index, _ -> "${browseBy.name}:$index" }) { index, start ->
                        PlaceRow(
                            badge = browseBy.badge(index),
                            title = browseBy.title(index),
                            detail = browseBy.detail(metadata, index),
                            arabicName = metadata.surah(start.surah).arabicName,
                            onClick = { onOpen(start.surah, start.ayah) },
                            onLongClick = { onHold(HeldPlace(browseBy, index)) },
                            longClickLabel = HOLD_LABEL,
                            onListen = { onListen(browseBy, index) }.takeIf { playButtons },
                            audio = audioOf(browseBy, index),
                        )
                    }
                }
            }
            // The quick scroll names the place at the top; the door and the tabs come before the first entry.
            FastScroller(listState, label = { first -> placeLabel(browseBy, metadata, (first - LEADING_ITEMS).coerceAtLeast(0)) })
        }
    }
}

private const val LEADING_ITEMS = 2

// What a screen reader says holding a row does.
private val HOLD_LABEL: String get() = SurahsListText.openOrPlay

private fun placeLabel(browseBy: BrowseBy, metadata: QuranMetadata, index: Int): String {
    val position = minOf(index, browseBy.starts(metadata).size - 1)
    return if (browseBy == BrowseBy.Surah) "${position + 1}. ${metadata.surah(position + 1).transliteratedName}" else browseBy.title(position)
}
