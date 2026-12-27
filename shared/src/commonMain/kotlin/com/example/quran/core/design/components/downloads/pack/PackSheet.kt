package com.example.quran.core.design.components.downloads.pack

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.downloads.DownloadSheetHeader
import com.example.quran.core.design.components.loading.ProgressRosette
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.download.WIFI_VPN_WORDS

/** What the sheet can ask of the downloads, so it shows one pack and knows nothing of the queue. [use] is null when nothing is done with the pack once it is here. */
internal class PackActions(
    val get: () -> Unit,
    val pause: () -> Unit,
    val discard: () -> Unit,
    val remove: PackRemoval?,
    val use: (() -> Unit)?,
    val useWords: String? = null,
    val waitingReason: String? = null,
    /** The phone is known to have no network, so a transfer cannot start. */
    val offline: Boolean = false,
)

/** Removal releases an explicit request; other downloads can still need some of its files. */
internal class PackRemoval(val perform: () -> Unit, val shared: Boolean, val blocked: String? = null)

/**
 * The sheet of one pack, over a list or the hub: the ask before the download, the scene while it runs (the rosette and the Bismillah banner), the thanks
 * when it is here, and the way to take it off the phone again. [openId] is null while it is closed; the last pack stays shown while the sheet slides out.
 * [onUse] is told which pack the reader wants to use now, the screen decides what that means for its kind. The phases are in PackPhases.kt.
 */
@Composable
internal fun BoxScope.PackSheetLayer(center: DownloadCenter, openId: String?, onClose: () -> Unit, onUse: ((DownloadPack) -> Unit)?, useWords: String? = null) {
    // The pack is kept in a plain holder, not state: closing the sheet must not blank it before it has slid away.
    val last = remember { arrayOfNulls<String>(1) }
    if (openId != null) last[0] = openId
    val id = last[0]
    SheetHost(visible = openId != null, onDismiss = onClose) {
        if (id != null) {
            val states by center.states.collectAsState()
            // Ownership can change while availability stays Ready, so the state map alone does not redraw removal capabilities.
            val revision by center.inventoryRevision.collectAsState()
            val protections by center.protections.collectAsState()
            val bulk by center.removalState.collectAsState()
            val policyState = center.policy?.state?.collectAsState()?.value
            val pack = center.pack(id)
            val removal = remember(id, revision, states[id], protections) {
                if (id !in center.builtInIds && center.owns(id)) PackRemoval({ center.remove(id) }, center.sharesFiles(id), protections[id]) else null
            }
            PackSheet(
                pack = pack,
                // A late old receipt cannot offer Use for a download whose removal was already confirmed.
                state = states.getValue(id).let { if (it == PackState.Ready && id in bulk?.ids.orEmpty()) PackState.NotYet else it },
                builtIn = id in center.builtInIds,
                actions = PackActions(
                    get = { center.get(id) },
                    pause = { center.pause(id) },
                    discard = { center.discard(id) },
                    remove = removal,
                    use = onUse?.takeIf { (useWords ?: pack.kind.useWords) != null }?.let { use -> { use(pack); onClose() } },
                    useWords = useWords,
                    waitingReason = WIFI_VPN_WORDS.takeIf { policyState?.wifiOnly == true && policyState.network == DownloadNetwork.Vpn },
                    offline = policyState?.network == DownloadNetwork.Offline,
                ),
                onClose = onClose,
            )
        }
    }
}

// The scene sits under the title of the sheet and the thanks is what it is for: a rosette of the full size stood alone in a quarter of the sheet (design review, 2026-12-02).
private val SCENE_SIZE = 136.dp

// Once it is done the work is over and the words count: the rosette steps back (owner, 2026-12-25).
private val DONE_SCENE_SIZE = 104.dp

private enum class SheetPhase { Ask, Running, Paused, Done, Failed }

private fun PackState.phase(): SheetPhase = when (this) {
    PackState.NotYet -> SheetPhase.Ask
    PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> SheetPhase.Running
    is PackState.Paused -> SheetPhase.Paused
    PackState.Ready -> SheetPhase.Done
    is PackState.Failed -> SheetPhase.Failed
}

@Composable
private fun PackSheet(pack: DownloadPack, state: PackState, builtIn: Boolean, actions: PackActions, onClose: () -> Unit) {
    // A pack that arrives while the sheet is open gets the celebration and the thanks; one that was here before the sheet opened gets the quiet card.
    // The sheet may never see the steps in between (a small file on a fast line is done within a frame), so what counts is that it was not here.
    var sawWork by remember(pack.id) { mutableStateOf(state != PackState.Ready) }
    LaunchedEffect(state) { if (state != PackState.Ready) sawWork = true }
    val fade = motionSpec<Float>()
    // When the pack has just arrived the rosette gets a beat to itself: the words of the thanks come in after it has filled, not with it.
    val reduced = LocalSystemReducesMotion.current
    val afterTheStar: FiniteAnimationSpec<Float> = if (reduced) snap() else tween(Motion.STANDARD_MILLIS, delayMillis = Motion.DONE_MILLIS / 2, easing = FastOutSlowInEasing)
    val phase = state.phase()
    val sceneSize by animateDpAsState(if (phase == SheetPhase.Done) DONE_SCENE_SIZE else SCENE_SIZE, motionSpec(Motion.SLOW_MILLIS))
    // What stands in the sheet is centred, as the scene of a download is.
    SheetSurface(verticalArrangement = Arrangement.spacedBy(Spacing.m), horizontalAlignment = Alignment.CenterHorizontally, foot = packFoot(pack, state, actions)) {
        DownloadSheetHeader(pack.title, pack.kind.label + " · " + pack.shownDetail, onClose)
        // The question has no scene: the rosette opens when the work begins and stays for what follows.
        AnimatedVisibility(phase != SheetPhase.Ask, enter = expandVertically(motionSpec()) + fadeIn(fade), exit = shrinkVertically(motionSpec()) + fadeOut(fade)) {
            ProgressRosette(state.rosetteMood(), state.fraction(pack) ?: 0f, size = sceneSize)
        }
        // Keep the state that belongs to each outgoing phase; the newest state can already be a different phase during its fade.
        AnimatedContent(
            state,
            contentKey = { it.phase() },
            transitionSpec = { fadeIn(if (targetState.phase() == SheetPhase.Done && sawWork) afterTheStar else fade) togetherWith fadeOut(fade) },
            label = "pack sheet",
        ) { shown ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m), horizontalAlignment = Alignment.CenterHorizontally) {
                when (shown) {
                    PackState.NotYet -> PackAsk(pack)
                    PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> PackRunning(pack, shown, actions)
                    is PackState.Paused -> PackPaused(shown, actions)
                    PackState.Ready -> if (sawWork) PackJustInstalled(pack, actions, onClose) else PackInstalled(pack, builtIn, actions, onClose)
                    is PackState.Failed -> PackFailed(pack, shown, actions)
                }
            }
        }
    }
}
