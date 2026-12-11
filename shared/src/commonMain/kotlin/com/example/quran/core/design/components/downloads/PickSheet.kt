package com.example.quran.core.design.components.downloads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.pages.SheetHost
import com.example.quran.core.design.components.pages.SheetSurface
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.askWords
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack

/**
 * The one ask before the packs the reader picked in a list: how many, how big in total and where they come from (said in the facts), the terms (one line for each licence), the choice. It is the frame and the
 * [AskBody] of the sheet of a single pack, said once for all of them, so nothing starts before the reader has seen the size and the source. [picked] stays shown while the sheet slides out.
 */
@Composable
fun BoxScope.PickSheetLayer(
    visible: Boolean,
    picked: List<DownloadPack>,
    onClose: () -> Unit,
    onGet: () -> Unit,
    /** The line under the kind's name: "3 chosen" for a pick in a list, the screen's own words for an ask it made itself (smart capture). */
    heading: (List<DownloadPack>) -> String = { "${it.size} chosen" },
    getWords: (List<DownloadPack>) -> String = { "Get ${it.size}" },
) {
    // The last picked packs are kept so closing the sheet (which clears the ticks) does not blank it before it has slid away.
    val last = remember { arrayOfNulls<List<DownloadPack>>(1) }
    if (picked.isNotEmpty()) last[0] = picked
    SheetHost(visible = visible, onDismiss = onClose) {
        val shown = last[0] ?: return@SheetHost
        val kind = shown.first().kind
        SheetSurface(verticalArrangement = Arrangement.spacedBy(Spacing.m), horizontalAlignment = Alignment.CenterHorizontally) {
            DownloadSheetHeader(kind.plural, heading(shown), onClose)
            // Fonts are an ordinary size-and-Get choice, as in the sheet of a single font (owner, 2026-10-25).
            if (kind == AssetKind.Font) {
                QuranText("Available offline after download", QuranTheme.typography.body.copy(textDirection = TextDirection.ContentOrLtr), textAlign = TextAlign.Center)
                PrimaryButton(getWords(shown), onGet, Modifier.fillMaxWidth())
                TextButton("Not now", onClose)
            } else {
                AskBody(
                    facts = shown.askWords(),
                    licenses = shown.map { it.license }.distinct(),
                    note = "They come one after the other. $FROM_THEIR_SOURCE",
                    onGet = onGet,
                    onNotNow = onClose,
                    getWords = getWords(shown),
                )
            }
        }
    }
}
