package com.example.quran.feature.reciters.portraits

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Alignment
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.downloads.pick.PickSheetLayer
import com.example.quran.core.design.components.downloads.isOffline
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.download.countWords
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.need.NeedMemory
import com.example.quran.core.download.need.ResourceNeed
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.language.words.PlayerRecitersText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedCountsText

/**
 * What the reciters page notices about its faces: the photographs of reciters that are not on this phone yet and were not declined. The page asks once, in a line above the faces, and the ask that
 * follows names the size, the source and the terms (smart capture, Project_Manag/Docs/Design/Navigation/downloads_Center.md). Nothing here starts a download by itself.
 */
internal class PhotographAsk(val need: ResourceNeed, val missing: List<DownloadPack>) {
    val photographs: Int get() = missing.sumOf { it.files.size }
    val detail: String
        get() = "${SharedCountsText.reciters(missing.size)} ·\u00A0${formatBytes(missing.sumOf { it.bytes })}"
    val actionWords: String get() = PlayerRecitersText.getThem
}

internal const val PHOTOGRAPHS_NEED = "reciters-photographs"

/**
 * The ask, or null when there is nothing to ask: no way to download here, no connection (an ask would lead nowhere), every photograph already got or on its way, or what is left was declined.
 */
@Composable
internal fun rememberPhotographAsk(center: DownloadCenter?, memory: NeedMemory): PhotographAsk? {
    center ?: return null
    val states = center.states.collectAsState()
    val network = center.policy?.state?.collectAsState()?.value?.network
    val pictures = center.packsByKind[AssetKind.Picture].orEmpty()
    val need = remember(pictures) { ResourceNeed(PHOTOGRAPHS_NEED, pictures) }
    if (network == DownloadNetwork.Offline) return null
    val missing = remember(need, states) { derivedStateOf(structuralEqualityPolicy()) { need.missing(states.value) } }.value
    if (missing.isEmpty() || memory.isQuiet(need, missing)) return null
    return PhotographAsk(need, missing)
}

/** The ask as one quiet line between the search and the faces: the page is about the voices, and most of them have their photograph already. */
internal fun LazyListScope.photographAskItem(ask: PhotographAsk, onAction: () -> Unit, onNotNow: () -> Unit) {
    item(key = "photograph-ask") {
        val colors = QuranTheme.colors
        val words: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier) {
                QuranText(PlayerRecitersText.missingPhotographs, QuranTheme.typography.label)
                QuranText(ask.detail, QuranTheme.typography.caption, color = colors.textSecondary)
            }
        }
        if (isLargeText()) Column(Modifier.fillMaxWidth().padding(top = Spacing.s)) {
            words(Modifier)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(ask.actionWords, onAction, atStart = true)
                TextButton(SharedActionsText.notNow, onNotNow)
            }
        } else Row(Modifier.fillMaxWidth().padding(top = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
            words(Modifier.weight(1f))
            TextButton(ask.actionWords, onAction)
            // The room around the cross goes into the margin, so the cross itself stands on it.
            IconSymbolButton(LucideIcons.X, SharedActionsText.notNow, onNotNow, Modifier.offset(x = Spacing.m), tint = colors.textSecondary)
        }
    }
}

/** The ask that follows the line. It belongs to the page's own box, outside the list. Only after the reader says yes does [center] get the packs. */
@Composable
internal fun BoxScope.PhotographAskSheet(ask: PhotographAsk?, visible: Boolean, center: DownloadCenter?, onClose: () -> Unit) {
    PickSheetLayer(
        visible = visible && ask != null, picked = ask?.missing.orEmpty(), offline = center?.isOffline() == true, onClose = onClose,
        onGet = { ask?.let { center?.getAll(it.missing.map { pack -> pack.id }) }; onClose() },
        heading = { "${it.size} ${if (it.size == 1) "reciter" else "reciters"}" },
        getWords = { SharedActionsText.getThese(it.countWords()) },
    )
}
