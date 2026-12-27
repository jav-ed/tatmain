package com.example.quran.feature.reciters

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.LocalReciterPictures
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.Reciters
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.need.NeedMemory
import com.example.quran.core.download.need.ResourceNeed
import com.example.quran.core.language.words.PlayerRecitersText
import com.example.quran.core.model.QuranMetadata
import com.example.quran.feature.reciters.faces.FaceRow
import com.example.quran.feature.reciters.faces.faceColumns
import com.example.quran.feature.reciters.faces.named
import com.example.quran.feature.reciters.faces.voiceOrder
import com.example.quran.feature.reciters.portraits.PhotographAskSheet
import com.example.quran.feature.reciters.portraits.photographAskItem
import com.example.quran.feature.reciters.portraits.rememberPhotographAsk
import com.example.quran.feature.reciters.sample.ReciterSamples
import com.example.quran.feature.reciters.sample.SampleState
import com.example.quran.feature.reciters.sample.rememberReciterSamples
import com.example.quran.feature.reciters.stage.ListStage

/**
 * The reciters (owner, 2026-12-22: "maybe three columns or even circles"): the voice of now on its stage, and under it every voice as a face in a circle, three side by side. A tap takes a voice at
 * once, and the stage answers; what plays goes on in the new voice at the same ayah. While a short recitation is heard, a tap on another face lets that one be heard. The sizes, the surahs and the
 * downloads are on the page of a voice (a tap on the stage, a long press on a face), not here: this page is for choosing.
 */
@Composable
fun RecitersScreen(
    chosenId: String,
    center: DownloadCenter?,
    player: PlaybackController,
    playerState: PlayerState,
    metadata: QuranMetadata,
    onChoose: (Reciter) -> Unit,
    onOpen: (Reciter) -> Unit,
    onBack: () -> Unit,
    /** The asks the reader declined, and the way to decline one: the page asks about the missing photographs once (smart capture). */
    needs: NeedMemory = NeedMemory(),
    onDeclineNeed: (ResourceNeed, List<DownloadPack>) -> Unit = { _, _ -> },
) {
    // The large local catalogue joins after startup; an unfinished list does not mean a voice is unavailable.
    if (center?.catalogueReady?.collectAsState()?.value == false) {
        RecitationsLoadingPage(PlayerRecitersText.title, onBack)
        return
    }

    val samples = rememberReciterSamples(center, player, metadata)
    val states = center?.states?.collectAsState()
    val chosen = Reciters.byId(chosenId)
    val faces = LocalReciterPictures.current.credits
    // Made once for this visit: a voice that is taken or got here does not jump to another place under the finger.
    val order = remember {
        val onPhone = center?.states?.value.orEmpty()
        voiceOrder(Reciters.all, chosenId, { voice -> center?.recitations?.get(voice.id)?.surahs?.count { onPhone[it.id] == PackState.Ready } ?: 0 }, { it.id in faces })
    }
    var query by rememberSaveable { mutableStateOf("") }
    val ask = rememberPhotographAsk(center, needs)
    var asking by rememberSaveable { mutableStateOf(false) }
    val columns = faceColumns()
    val choose = { voice: Reciter ->
        if (voice.id != chosenId) {
            onChoose(voice)
            samples.follow(voice, playerState)
        }
    }
    val stage: @Composable (Modifier) -> Unit = { room ->
        val (sample, standing) = stageStatus(chosen, center, states, samples, playerState)
        ListStage(chosen, standing, sample, { samples.press(chosen, playerState) }, { onOpen(chosen) }, room)
    }
    // Above the list the stage is always in sight. Where the window is too low for both, or the text too large, it scrolls with the faces.
    val stays = !isLargeText() && with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } >= STAGE_STAYS_FROM

    Box {
        LazyPageScaffold(title = PlayerRecitersText.title, onBack = onBack, above = { if (stays) stage(Modifier.padding(top = Spacing.l)) }) {
            if (!stays) item(key = "stage") { stage(Modifier.padding(bottom = Spacing.l)) }
            item(key = "search") { SearchField(query, { query = it }, PlayerRecitersText.searchVoices(Reciters.all.size), modifier = Modifier.padding(bottom = Spacing.s)) }
            if (query.isBlank()) {
                ask?.let { photographAskItem(it, onAction = { asking = true }, onNotNow = { onDeclineNeed(it.need, it.missing) }) }
                if (order.here.isNotEmpty()) faces(PlayerRecitersText.onThisPhone, order.here, columns, chosenId, choose, onOpen)
                faces(if (order.here.isEmpty()) PlayerRecitersText.allVoices else PlayerRecitersText.moreVoices, order.others, columns, chosenId, choose, onOpen)
            } else {
                val found = (order.here + order.others).named(query)
                if (found.isEmpty()) item(key = "no-match") {
                    QuranText(PlayerRecitersText.noMatch, QuranTheme.typography.body, modifier = Modifier.padding(vertical = Spacing.m))
                }
                faces(null, found, columns, chosenId, choose, onOpen)
            }
        }
        PhotographAskSheet(ask, asking, center) { asking = false }
    }
}

private fun LazyListScope.faces(title: String?, voices: List<Reciter>, columns: Int, chosenId: String, onChoose: (Reciter) -> Unit, onOpen: (Reciter) -> Unit) {
    if (title != null) item(key = title) {
        QuranText(title, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText, modifier = Modifier.padding(top = Spacing.l, bottom = Spacing.s))
    }
    items(voices.chunked(columns), key = { line -> line.first().id }) { FaceRow(it, columns, chosenId, onChoose, onOpen) }
}

// What the stage says about its voice. A change for another voice should not draw it again.
@Composable
private fun stageStatus(
    reciter: Reciter,
    center: DownloadCenter?,
    states: State<Map<String, PackState>>?,
    samples: ReciterSamples,
    playerState: PlayerState,
): Pair<SampleState, String?> {
    val group = center?.recitations?.get(reciter.id)
    val count = remember(group, states) {
        derivedStateOf(structuralEqualityPolicy()) { group?.surahs?.count { states?.value?.get(it.id) == PackState.Ready } ?: 0 }
    }.value
    val sample = remember(samples, reciter, playerState, states) {
        derivedStateOf(structuralEqualityPolicy()) { samples.stateOf(reciter, playerState, states?.value.orEmpty()) }
    }.value
    val standing = when {
        sample is SampleState.Problem -> sample.words
        center == null -> null
        group == null -> onPhoneLine(0, 0, offered = false)
        else -> onPhoneLine(count, group.surahs.size, offered = true)
    }
    return sample to standing
}

private val STAGE_STAYS_FROM = 560.dp
