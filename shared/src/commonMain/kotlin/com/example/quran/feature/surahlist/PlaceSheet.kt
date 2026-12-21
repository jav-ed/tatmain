package com.example.quran.feature.surahlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.pages.ChapterHead
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.rows.places.RowAudio
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.model.QuranMetadata

/** A row of the All surahs page that was held: the kind of list it is in and its place there, counted from 0. */
internal data class HeldPlace(val browseBy: BrowseBy, val index: Int)

/**
 * What a held row offers: to open the place, to play it (or pause or resume what it already plays) and, for a surah, its facts. The way to play when the rows carry no play glyph (the reader's setting),
 * and the same for a reader who prefers it with the glyph on. [held] is null while nothing is held; the sheet keeps its last content while it slides away.
 */
@Composable
internal fun BoxScope.PlaceSheet(
    held: HeldPlace?,
    metadata: QuranMetadata,
    audioOf: (BrowseBy, index: Int) -> RowAudio,
    onOpen: (surah: Int, ayah: Int) -> Unit,
    onListen: (BrowseBy, index: Int) -> Unit,
    onOpenFacts: (surah: Int) -> Unit,
    onClose: () -> Unit,
) {
    val last = remember { arrayOfNulls<HeldPlace>(1) }
    if (held != null) last[0] = held
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = held != null, onBackCompleted = onClose)
    SheetHost(visible = held != null, onDismiss = onClose) {
        SheetSurface(verticalArrangement = Arrangement.Top, horizontalAlignment = Alignment.CenterHorizontally) {
            val (browseBy, index) = last[0] ?: return@SheetSurface
            val start = if (browseBy == BrowseBy.Surah) null else browseBy.starts(metadata)[index]
            val surah = metadata.surah(start?.surah ?: (index + 1))
            val line = if (start == null) "${surah.number} · ${surah.transliteratedName} · ${surah.revelationPlace.placeName}" else "${browseBy.title(index)} · ${surah.transliteratedName}"
            ChapterHead(surah.arabicName, line, Modifier.padding(bottom = Spacing.l))
            val full = Modifier.fillMaxWidth()
            // The sheet closes behind every choice, so a reader who comes back meets the list and not the question.
            PrimaryButton("Open", { onClose(); onOpen(surah.number, start?.ayah ?: 1) }, full, quiet = true)
            val audio = audioOf(browseBy, index)
            val words = when (audio) {
                RowAudio.None -> "Play"
                RowAudio.Playing -> "Pause"
                RowAudio.Paused -> "Resume"
            }
            PrimaryButton(words, { onClose(); onListen(browseBy, index) }, full, icon = if (audio == RowAudio.Playing) LucideIcons.PauseFilled else LucideIcons.PlayFilled, quiet = true)
            if (start == null) PrimaryButton("Facts", { onClose(); onOpenFacts(surah.number) }, full, icon = LucideIcons.ScrollText, quiet = true)
            HairlineDivider()
            TextButton("Close", onClose, Modifier.padding(top = Spacing.s))
        }
    }
}
