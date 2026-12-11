package com.example.quran.feature.reciters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.example.quran.core.design.components.downloads.AskBody
import com.example.quran.core.design.components.downloads.FROM_THEIR_SOURCE
import com.example.quran.core.design.components.downloads.DownloadSheetHeader
import com.example.quran.core.design.components.pages.SheetHost
import com.example.quran.core.design.components.pages.SheetSurface
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.addresses

/**
 * The ask before the whole recitation of a reciter: how much it is and where it comes from, the terms in one line with the longer text behind a tap, and
 * the choice. It is the same ask as the one before a single pack (the same frame and the same [AskBody] as the sheet of a pack), said once for all the surahs that are not here yet.
 * [remaining] are those packs.
 */
@Composable
internal fun BoxScope.WholeSheetLayer(visible: Boolean, remaining: List<DownloadPack>, onClose: () -> Unit, onGet: () -> Unit) {
    SheetHost(visible = visible, onDismiss = onClose) {
        if (remaining.isEmpty()) return@SheetHost
        val first = remaining.first()
        SheetSurface(verticalArrangement = Arrangement.spacedBy(Spacing.m), horizontalAlignment = Alignment.CenterHorizontally) {
            DownloadSheetHeader(first.detail, "The whole recitation", onClose)
            AskBody(
                facts = "${remaining.size} surahs, up to ${formatBytes(remaining.sumOf { it.bytes })} from ${remaining.addresses()}.",
                licenses = listOf(first.license),
                note = "They come one after the other. $FROM_THEIR_SOURCE You can pause whenever you like, and it continues from where it was.",
                onGet = onGet,
                onNotNow = onClose,
            )
        }
    }
}
