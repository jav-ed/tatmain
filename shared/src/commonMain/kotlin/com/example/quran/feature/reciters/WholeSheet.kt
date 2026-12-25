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

/**
 * The ask before the whole recitation of a reciter: where it comes from, the terms in one line with the longer text behind a tap, and at its foot the one
 * action with the size. It is the same ask as the one before a single pack (the same frame and the same [AskBody] as the sheet of a pack), said once for all the surahs that are not here yet.
 * [remaining] are those packs.
 */
@Composable
internal fun BoxScope.WholeSheetLayer(visible: Boolean, remaining: List<DownloadPack>, offline: Boolean, onClose: () -> Unit, onGet: () -> Unit, title: String = "The whole recitation") {
    SheetHost(visible = visible, onDismiss = onClose) {
        if (remaining.isEmpty()) return@SheetHost
        val first = remaining.first()
        val size = "up to ${formatBytes(remaining.sumOf { it.bytes })}"
        val foot = if (offline) FootAction.Blocked("Get it", "No network") else FootAction.Ready("Get it", onGet, size)
        SheetSurface(verticalArrangement = Arrangement.spacedBy(Spacing.m), horizontalAlignment = Alignment.CenterHorizontally, foot = foot) {
            DownloadSheetHeader(first.detail, title, onClose)
            AskBody(
                facts = "${remaining.size} surahs from ${remaining.addresses()}.",
                licenses = listOf(first.license),
                note = "They come one after the other. $FROM_THEIR_SOURCE You can pause whenever you like, and it continues from where it was.",
            )
        }
    }
}
