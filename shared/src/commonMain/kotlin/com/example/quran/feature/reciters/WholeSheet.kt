package com.example.quran.feature.reciters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.example.quran.core.design.components.downloads.AskBody
import com.example.quran.core.design.components.downloads.FROM_THEIR_SOURCE
import com.example.quran.core.design.components.downloads.DownloadSheetHeader
import com.example.quran.core.design.components.sheets.FootAction
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.addresses
import com.example.quran.core.language.words.PlayerRecitersText
import com.example.quran.core.language.words.SharedActionsText

/**
 * The ask before the whole recitation of a reciter: where it comes from, the terms in one line with the longer text behind a tap, and at its foot the one
 * action with the size. It is the same ask as the one before a single pack (the same frame and the same [AskBody] as the sheet of a pack), said once for all the surahs that are not here yet.
 * [remaining] are those packs.
 */
@Composable
internal fun BoxScope.WholeSheetLayer(visible: Boolean, remaining: List<DownloadPack>, offline: Boolean, onClose: () -> Unit, onGet: () -> Unit, title: String = PlayerRecitersText.wholeRecitation) {
    SheetHost(visible = visible, onDismiss = onClose) {
        if (remaining.isEmpty()) return@SheetHost
        val first = remaining.first()
        val size = PlayerRecitersText.upTo(formatBytes(remaining.sumOf { it.bytes }))
        val foot = if (offline) FootAction.Blocked(SharedActionsText.getIt, PlayerRecitersText.noNetwork) else FootAction.Ready(SharedActionsText.getIt, onGet, size)
        SheetSurface(verticalArrangement = Arrangement.spacedBy(Spacing.m), horizontalAlignment = Alignment.CenterHorizontally, foot = foot) {
            DownloadSheetHeader(first.shownDetail, title, onClose)
            AskBody(
                facts = PlayerRecitersText.surahsFrom(remaining.size, remaining.addresses()),
                licenses = listOf(first.license),
                note = PlayerRecitersText.oneAfterOther(FROM_THEIR_SOURCE),
            )
        }
    }
}
