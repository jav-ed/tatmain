package com.example.quran.feature.downloads.hub

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.downloads.pack.PackSheetLayer
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadRemovalPlan
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.download.storage.DiskRoom
import com.example.quran.core.download.storage.readDiskRoom
import com.example.quran.core.download.storage.storageByKind
import com.example.quran.core.language.words.DownloadsPageText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.updates.Updates
import com.example.quran.feature.downloads.controls.DownloadControls
import com.example.quran.feature.downloads.controls.DownloadRemovalSheet
import com.example.quran.feature.downloads.updates.KeptCurrent
import com.example.quran.feature.downloads.updates.UpdatesHeading
import com.example.quran.feature.downloads.updates.WaitingUpdates
import com.example.quran.feature.downloads.updates.asksForUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The center of the downloads (Project_Manag/Docs/Design/Navigation/downloads_Center.md): the room the downloads take, what is on its way, one row for every kind with its
 * state in words, the temporary listening cache apart, and the choices of how it downloads. Everything comes from the place that publishes it
 * (Project_Manag/Docs/Decisions/downloads.md), which the source note explains. What is on its way goes on when the reader leaves the page, and the page shows where it
 * is when the reader comes back. [support] gives the room left and the cache; without it the page says nothing about them.
 */
@Composable
fun DownloadsScreen(
    center: DownloadCenter,
    support: DownloadSupport?,
    onOpenKind: (AssetKind) -> Unit,
    onUse: ((DownloadPack) -> Unit)?,
    onBack: () -> Unit,
    onBeforeAudioRemoval: () -> Unit = {},
    /** Whether this platform plays the translations that are read aloud. */
    readsTranslations: Boolean = false,
    /** What has a newer version, or null where nothing says so. */
    updates: Updates? = null,
) {
    val states by center.states.collectAsState()
    val installed by center.installed.collectAsState()
    val protections by center.protections.collectAsState()
    val removing by center.removalState.collectAsState()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    // A confirmation may shrink when a request becomes protected. New requests need their own consent.
    var requested by remember(center) { mutableStateOf<Set<String>?>(null) }
    val complete by center.catalogueReady.collectAsState()
    val active = remember(center, states) { center.activePacks().filter { it.id in states } }
    // The card and confirmation share one plan. Never read a receipt from composition.
    val plan = remember(center, states, installed, protections, complete, removing) {
        installed?.let { center.removalPlan(it, active) }
    }
    val confirmation = remember(requested, plan) {
        requested?.let { ids -> plan?.let { DownloadRemovalPlan(it.packs.filter { pack -> pack.id in ids }, it.retained) } }
    }
    val catalogue = center.packsByKind
    val totals by produceState<HubTotals?>(null, installed, catalogue, complete) {
        val owned = installed ?: return@produceState
        value = withContext(Dispatchers.Default) {
            val included = catalogue[AssetKind.Translation].orEmpty().count { it.id in center.builtInIds }
            HubTotals(storageByKind(owned), kindSummaries(catalogue, owned, included, complete, readsTranslations), complete)
        }
    }
    val waiting by remember(updates) { updates?.waiting ?: MutableStateFlow(emptyList()) }.collectAsState()
    // What waits for the reader comes first on the page. With nothing waiting the part is only a quiet choice lower down.
    val asking = waiting.filter { states.getValue(it.packId).asksForUpdate() }
    val waits = asking.isNotEmpty()
    // An update that did not arrive is said once, where it can be asked for again.
    val onItsWay = active.filter { pack -> asking.none { it.packId == pack.id } }
    val byKind = totals?.bytes ?: emptyMap()
    val offline = center.policy?.state?.collectAsState()?.value?.network == DownloadNetwork.Offline

    // Free space and cache size can change independently of installed receipts.
    var diskRevision by remember { mutableIntStateOf(0) }
    val room by produceState<DiskRoom?>(null, installed, diskRevision) { value = support?.let { withContext(Dispatchers.IO) { it.readDiskRoom() } } }
    val scope = rememberCoroutineScope()

    Box {
        PageScaffold(title = DownloadsPageText.title, onBack = onBack) {
            if (offline) OfflineNotice()
            if (waits) {
                UpdatesHeading()
                WaitingUpdates(checkNotNull(updates), asking, center, states)
                KeptCurrent(center)
            }
            StorageCard(byKind, room?.free, checking = totals?.complete != true)
            if (onItsWay.isNotEmpty()) OnItsWay(center, onItsWay, states) { openId = it }
            SectionLabel(DownloadsPageText.canAdd)
            // The page spaces its children; rows and their dividers sit together in one child, so the list keeps the rhythm of one list.
            Column {
                totals?.summaries.orEmpty().forEachIndexed { index, summary ->
                    if (index > 0) HairlineDivider()
                    KindRow(
                        icon = summary.kind.icon(),
                        name = summary.kind.plural,
                        line = summary.line,
                        end = when {
                            summary.pending -> KindEnd.None
                            byKind.getValue(summary.kind) > 0 -> KindEnd.Size(formatBytes(byKind.getValue(summary.kind)))
                            else -> KindEnd.Word(SharedActionsText.browse)
                        },
                        onClick = if (summary.pending) null else { { onOpenKind(summary.kind) } },
                        onClickLabel = DownloadsPageText.open(summary.kind.plural),
                    )
                }
            }
            if (!waits && center.timings != null) {
                UpdatesHeading()
                KeptCurrent(center)
            }
            val cache = room?.listeningCache
            val clear = support?.clearListeningCache
            if (cache != null && clear != null) {
                SectionLabel(DownloadsPageText.temporary)
                val action = { scope.launch { withContext(Dispatchers.IO) { clear() }; diskRevision++ }; Unit }
                KindRow(
                    icon = LucideIcons.AudioLines,
                    name = DownloadsPageText.cache,
                    line = if (cache > 0) DownloadsPageText.heardOnline(FACT_SEPARATOR, formatBytes(cache)) else DownloadsPageText.cacheEmpty,
                    end = if (cache > 0) KindEnd.Word(SharedActionsText.clear) else KindEnd.Word(DownloadsPageText.empty, quiet = true),
                    onClick = if (cache > 0) action else null,
                    onClickLabel = DownloadsPageText.clearCache,
                )
            }
            DownloadControls(center, plan) { requested = it.packs.mapTo(mutableSetOf()) { pack -> pack.id } }
            DownloadSourceNote()
        }
        PackSheetLayer(center, openId, onClose = { openId = null }, onUse = onUse)
        DownloadRemovalSheet(center, confirmation, requested != null, { requested = null }, onBeforeAudioRemoval)
    }
}

private class HubTotals(val bytes: Map<AssetKind, Long>, val summaries: List<KindSummary>, val complete: Boolean)

internal fun AssetKind.icon(): ImageVector = when (this) {
    AssetKind.Translation -> LucideIcons.Languages
    AssetKind.Recitation -> LucideIcons.MicVocal
    AssetKind.SpokenTranslation -> LucideIcons.AudioLines
    AssetKind.Font -> LucideIcons.Type
    AssetKind.Adhan -> LucideIcons.BellRing
    AssetKind.Picture -> LucideIcons.Image
    AssetKind.Background -> LucideIcons.Image
    AssetKind.QuranText -> error("The Arabic (Quran) has no row in the Downloads hub, so it has no icon; the Quran mark (QuranMark) is its sign where it gets one.")
}

/** What the word on the right of a row does: asking is done in the sheet, the rest happens at once. */
internal fun onRowAction(center: DownloadCenter, pack: DownloadPack, state: PackState, openSheet: () -> Unit) {
    when (state) {
        PackState.NotYet -> openSheet()
        PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> center.pause(pack.id)
        is PackState.Paused, is PackState.Failed -> center.get(pack.id)
        PackState.Ready -> openSheet()
    }
}
