package com.example.quran.core.design.components.downloads.pick

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.downloads.AskBody
import com.example.quran.core.design.components.downloads.DownloadSheetHeader
import com.example.quran.core.design.components.downloads.NO_NETWORK
import com.example.quran.core.design.components.downloads.downloadNote
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.sheets.FootAction
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.askWords
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.language.words.DownloadsPageText
import com.example.quran.core.language.words.DownloadsSheetText
import com.example.quran.core.language.words.SharedActionsText

/**
 * The one ask before the packs the reader picked in a list: how many, how big in total and where they come from (said in the facts), the terms (one line for each licence), the choice. It is the frame and the
 * [AskBody] of the sheet of a single pack, said once for all of them, so nothing starts before the reader has seen the size and the source. [picked] stays shown while the sheet slides out.
 */
@Composable
fun BoxScope.PickSheetLayer(
    visible: Boolean,
    picked: List<DownloadPack>,
    offline: Boolean,
    onClose: () -> Unit,
    onGet: () -> Unit,
    /** The line under the kind's name: "3 chosen" for a pick in a list, the screen's own words for an ask it made itself (smart capture). */
    heading: (List<DownloadPack>) -> String = { DownloadsPageText.chosen(it.size) },
    getWords: (List<DownloadPack>) -> String = { SharedActionsText.getThese(it.size) },
) {
    // The last picked packs are kept so closing the sheet (which clears the ticks) does not blank it before it has slid away.
    val last = remember { arrayOfNulls<List<DownloadPack>>(1) }
    if (picked.isNotEmpty()) last[0] = picked
    SheetHost(visible = visible, onDismiss = onClose) {
        val shown = last[0] ?: return@SheetHost
        val kind = shown.first().kind
        val size = formatBytes(shown.sumOf { it.bytes })
        val foot = if (offline) FootAction.Blocked(getWords(shown), NO_NETWORK) else FootAction.Ready(getWords(shown), onGet, size)
        SheetSurface(verticalArrangement = Arrangement.spacedBy(Spacing.m), horizontalAlignment = Alignment.CenterHorizontally, foot = foot) {
            DownloadSheetHeader(kind.plural, heading(shown), onClose)
            // Fonts are an ordinary size-and-Get choice, as in the sheet of a single font (owner, 2026-10-25).
            if (kind == AssetKind.Font) {
                QuranText(DownloadsSheetText.offlineAfter, QuranTheme.typography.body.copy(textDirection = TextDirection.ContentOrLtr), Modifier.fillMaxWidth())
            } else {
                AskBody(
                    facts = shown.askWords(),
                    licenses = shown.map { it.license }.distinct(),
                    note = DownloadsSheetText.oneAfterOther(downloadNote(shown.map { it.provider })),
                )
            }
        }
    }
}
