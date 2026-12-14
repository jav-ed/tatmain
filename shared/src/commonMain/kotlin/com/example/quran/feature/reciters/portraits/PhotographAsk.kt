package com.example.quran.feature.reciters.portraits

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.downloads.NeedBanner
import com.example.quran.core.design.components.downloads.PickSheetLayer
import com.example.quran.core.design.components.downloads.isOffline
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.download.countWords
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.need.NeedMemory
import com.example.quran.core.download.need.ResourceNeed
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.model.plural

/**
 * What the reciters page notices about its faces: the photographs of reciters that are not on this phone yet and were not declined. The page asks once, in a card at its top, and the ask that
 * follows names the size, the source and the terms (smart capture, Project_Manag/Docs/Design/Navigation/downloads_Center.md). Nothing here starts a download by itself.
 */
internal class PhotographAsk(val need: ResourceNeed, val missing: List<DownloadPack>, val needsTestPassword: Boolean) {
    val photographs: Int get() = missing.sumOf { it.files.size }
    val detail: String
        get() = if (needsTestPassword) "Add the test password in Downloads first, then come back."
        else "${missing.countWords()} of ${plural(missing.size, "reciter", "reciters")} ·\u00A0${formatBytes(missing.sumOf { it.bytes })}"
    val actionWords: String get() = if (needsTestPassword) "Open Downloads" else "Get them"
}

internal const val PHOTOGRAPHS_NEED = "reciters-photographs"

/**
 * The ask, or null when there is nothing to ask: no way to download here, no connection (an ask would lead nowhere), every photograph already got or on its way, or what is left was declined.
 * [needsTestPassword] is a test build that has no password saved: the card then leads to Downloads, where it is typed, rather than to a download the server would refuse.
 */
@Composable
internal fun rememberPhotographAsk(center: DownloadCenter?, memory: NeedMemory, needsTestPassword: Boolean): PhotographAsk? {
    center ?: return null
    val states = center.states.collectAsState()
    val network = center.policy?.state?.collectAsState()?.value?.network
    val pictures = center.packsByKind[AssetKind.Picture].orEmpty()
    val need = remember(pictures) { ResourceNeed(PHOTOGRAPHS_NEED, pictures) }
    if (network == DownloadNetwork.Offline) return null
    val missing = remember(need, states) { derivedStateOf(structuralEqualityPolicy()) { need.missing(states.value) } }.value
    if (missing.isEmpty() || memory.isQuiet(need, missing)) return null
    return PhotographAsk(need, missing, needsTestPassword)
}

internal fun LazyListScope.photographAskItem(ask: PhotographAsk, onAction: () -> Unit, onNotNow: () -> Unit) {
    item(key = "photograph-ask") {
        NeedBanner(LucideIcons.Image, "Get the missing photographs?", ask.detail, ask.actionWords, onAction, onNotNow, Modifier.padding(bottom = Spacing.l))
    }
}

/** The ask that follows the card. It belongs to the page's own box, outside the list. Only after the reader says yes does [center] get the packs. */
@Composable
internal fun BoxScope.PhotographAskSheet(ask: PhotographAsk?, visible: Boolean, center: DownloadCenter?, onClose: () -> Unit) {
    PickSheetLayer(
        visible = visible && ask != null, picked = ask?.missing.orEmpty(), offline = center?.isOffline() == true, onClose = onClose,
        onGet = { ask?.let { center?.getAll(it.missing.map { pack -> pack.id }) }; onClose() },
        heading = { "${it.size} ${if (it.size == 1) "reciter" else "reciters"}" },
        getWords = { "Get ${it.countWords()}" },
    )
}
