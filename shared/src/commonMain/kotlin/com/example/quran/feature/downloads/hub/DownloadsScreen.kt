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
import com.example.quran.core.design.components.downloads.PackSheetLayer
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.download.storage.DiskRoom
import com.example.quran.core.download.storage.readDiskRoom
import com.example.quran.core.download.storage.storageByKind
import com.example.quran.feature.downloads.access.TestAccessRow
import com.example.quran.feature.downloads.access.TestAccessSheet
import com.example.quran.feature.downloads.controls.DownloadControls
import com.example.quran.feature.downloads.controls.DownloadRemovalSheet
import kotlinx.coroutines.Dispatchers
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
) {
    val states by center.states.collectAsState()
    val inventoryRevision by center.inventoryRevision.collectAsState()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var removalOpen by rememberSaveable { mutableStateOf(false) }
    var testAccessOpen by rememberSaveable { mutableStateOf(false) }
    val ready = center.packs.filter { states[it.id] == PackState.Ready }
    // Bundled translations work offline already, but take no room in the reader's extra downloads.
    val included = ready.count { it.kind == AssetKind.Translation && it.id in center.builtInIds }
    // Availability through another group is not another download request, and shared bytes count only once.
    val downloaded = remember(ready, inventoryRevision) { ready.filter { it.id !in center.builtInIds && center.owns(it.id) } }
    val active = center.packs.filter { states[it.id].let { state -> state != null && state != PackState.NotYet && state != PackState.Ready } }
    val byKind = remember(downloaded) { storageByKind(downloaded) }
    val complete by center.catalogueReady.collectAsState()
    val summaries = remember(downloaded, included, center.packs.size, complete) { kindSummaries(center.packs, downloaded, included, complete) }
    val offline = center.policy?.state?.collectAsState()?.value?.network == DownloadNetwork.Offline

    // The figures above come from the packs at once; the disk facts follow when they are read, so the page never waits for the disk.
    var diskRevision by remember { mutableIntStateOf(0) }
    val room by produceState<DiskRoom?>(null, downloaded, diskRevision) { value = support?.let { withContext(Dispatchers.IO) { it.readDiskRoom() } } }
    val scope = rememberCoroutineScope()

    Box {
        PageScaffold(title = "Downloads", onBack = onBack) {
            if (offline) OfflineNotice()
            StorageCard(byKind, room?.free, checking = !complete)
            if (active.isNotEmpty()) OnItsWay(center, active, states) { openId = it }
            SectionLabel("What you can add")
            // The page spaces its children; rows and their dividers sit together in one child, so the list keeps the rhythm of one list.
            Column {
                summaries.forEachIndexed { index, summary ->
                    if (index > 0) HairlineDivider()
                    KindRow(
                        icon = summary.kind.icon(),
                        name = summary.kind.plural,
                        line = summary.line,
                        end = when {
                            summary.pending -> KindEnd.None
                            byKind.getValue(summary.kind) > 0 -> KindEnd.Size(formatBytes(byKind.getValue(summary.kind)))
                            else -> KindEnd.Word("Browse")
                        },
                        onClick = if (summary.pending) null else { { onOpenKind(summary.kind) } },
                        onClickLabel = "Open ${summary.kind.plural.lowercase()}",
                    )
                }
            }
            val cache = room?.listeningCache
            val clear = support?.clearListeningCache
            if (cache != null && clear != null) {
                SectionLabel("Temporary")
                val action = { scope.launch { withContext(Dispatchers.IO) { clear() }; diskRevision++ }; Unit }
                KindRow(
                    icon = LucideIcons.AudioLines,
                    name = "Listening cache",
                    line = if (cache > 0) "Heard online${FACT_SEPARATOR}${formatBytes(cache)}" else "Empty. Online listening fills it.",
                    end = if (cache > 0) KindEnd.Word("Clear") else KindEnd.Word("Empty", quiet = true),
                    onClick = if (cache > 0) action else null,
                    onClickLabel = "Clear the listening cache",
                )
            }
            DownloadControls(center) { removalOpen = true }
            // Only a test build has this (the hosted files are behind the testing-phase password); the release build is never given a TestAccess.
            support?.testAccess?.let { access ->
                SectionLabel("For testers")
                TestAccessRow(access) { testAccessOpen = true }
            }
            DownloadSourceNote()
        }
        PackSheetLayer(center, openId, onClose = { openId = null }, onUse = onUse)
        DownloadRemovalSheet(center, removalOpen, { removalOpen = false }, onBeforeAudioRemoval)
        support?.testAccess?.let { TestAccessSheet(it, testAccessOpen) { testAccessOpen = false } }
    }
}

internal fun AssetKind.icon(): ImageVector = when (this) {
    AssetKind.Translation -> LucideIcons.Languages
    AssetKind.Recitation -> LucideIcons.MicVocal
    AssetKind.Font -> LucideIcons.Type
    AssetKind.Adhan -> LucideIcons.BellRing
    AssetKind.Picture -> LucideIcons.Image
    AssetKind.Drawing -> LucideIcons.Palette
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
