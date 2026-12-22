package com.example.quran.feature.reciters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.LocalReciterPictures
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.downloads.pack.PackSheetLayer
import com.example.quran.core.design.components.loading.MarkKind
import com.example.quran.core.design.components.downloads.TickWhenAPackArrives
import com.example.quran.core.design.components.downloads.pack.fraction
import com.example.quran.core.design.components.downloads.pack.mark
import com.example.quran.core.design.components.downloads.isOffline
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.downloads.pack.PackRow
import com.example.quran.core.design.components.rows.ExpandableRow
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.rowMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.actionWord
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.model.source
import com.example.quran.core.model.QuranMetadata
import com.example.quran.feature.reciters.sample.rememberReciterSamples
import com.example.quran.feature.reciters.stage.PageStage

/**
 * The page of one reciter: the voice on its stage (its face, its name, what the recording is, a hearing of the voice and the choice of it), whose recording it is, and the
 * recitation surah by surah with the whole of it in one go. The surahs are the packs of the downloads, so the page says nothing the sheet of a pack does not say as well.
 */
@Composable
fun ReciterScreen(
    reciter: Reciter,
    chosen: Boolean,
    center: DownloadCenter?,
    player: PlaybackController,
    playerState: PlayerState,
    metadata: QuranMetadata,
    onChoose: () -> Unit,
    onOpenJuz: () -> Unit,
    onBack: () -> Unit,
    onOpenPictures: () -> Unit,
) {
    // A direct route can open before the local catalogue finishes; retain Back while its choices are prepared.
    if (center?.catalogueReady?.collectAsState()?.value == false) {
        RecitationsLoadingPage("Reciter", onBack)
        return
    }

    val samples = rememberReciterSamples(center, player, metadata)
    val states by (center?.states ?: remember { kotlinx.coroutines.flow.MutableStateFlow(emptyMap()) }).collectAsState()
    val packs = center?.recitations?.get(reciter.id)?.surahs.orEmpty()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var asking by rememberSaveable { mutableStateOf(false) }
    if (center != null) TickWhenAPackArrives(center)

    Box {
        LazyPageScaffold(title = "Reciter", onBack = onBack) {
            item(key = "hero") { PageStage(reciter, chosen, samples.stateOf(reciter, playerState, states), { samples.press(reciter, playerState) }, onChoose) }
            item(key = "facts") { Facts(reciter, sourceLine = packs.firstOrNull { it.alsoFrom != null }?.source() ?: reciter.source.provider.source(reciter.name)) }
            item(key = "photographs") {
                val images = LocalReciterPictures.current.galleries[reciter.id]
                if (!images.isNullOrEmpty()) MenuRow("Photographs", if (images.size == 1) "View the photograph and its credit" else "View ${images.size} photographs and their credits", onOpenPictures, icon = LucideIcons.Image)
            }
            if (center != null && packs.isNotEmpty()) {
                val packStates = packs.map { states.getValue(it.id) }
                item(key = "whole") {
                    Whole(
                        packs, packStates, onAsk = { asking = true },
                        onPause = { center.pauseAll(packs.map { it.id }.filter { id ->
                            val current = center.stateOf(id)
                            current == PackState.Waiting || current == PackState.WaitingForWifi || current is PackState.Working
                        }) },
                        onContinue = { center.getAll(packs.map { it.id }.filter { id ->
                            val current = center.stateOf(id)
                            current is PackState.Paused || current is PackState.Failed
                        }) },
                    )
                }
                if (reciter.shape == com.example.quran.core.audio.AudioShape.PerAyah) item(key = "juz") {
                    MenuRow(title = "Juz downloads", subtitle = "Keep a juz for offline listening", icon = LucideIcons.Download, onClick = onOpenJuz)
                    HairlineDivider()
                }
                items(packs, key = { it.id }) { pack ->
                    val state = states.getValue(pack.id)
                    Column(rowMotion()) {
                        PackRow(
                            title = pack.title,
                            line = surahLine(pack, state),
                            mark = state.mark(pack),
                            progress = state.fraction(pack),
                            action = if (state == PackState.NotYet) "Download" else state.actionWord(),
                            actionIcon = LucideIcons.Download.takeIf { state == PackState.NotYet },
                            onAction = { act(center, pack, state) { openId = pack.id } },
                            onClick = { openId = pack.id },
                        )
                        HairlineDivider()
                    }
                }
            }
        }
        if (center != null) {
            PackSheetLayer(center, openId, onClose = { openId = null }, onUse = { onChoose() })
            WholeSheetLayer(asking, packs.filter { states[it.id] != PackState.Ready }, center.isOffline(), onClose = { asking = false }, onGet = { asking = false; center.getAll(packs.map { it.id }) })
        }
    }
}

// What the word on the right of a surah does: asking is done in the sheet, the rest happens at once.
private fun act(center: DownloadCenter, pack: DownloadPack, state: PackState, openSheet: () -> Unit) {
    when (state) {
        PackState.NotYet, PackState.Ready -> openSheet()
        PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> center.pause(pack.id)
        is PackState.Paused, is PackState.Failed -> center.get(pack.id)
    }
}

@Composable
private fun Facts(reciter: Reciter, sourceLine: String) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val picture = LocalReciterPictures.current.credits[reciter.id]
    Column(Modifier.fillMaxWidth().padding(top = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        // Whose voice it is comes first, where the reader looks, not after the 114 surahs (Project_Manag/Docs/Thanks/target_Spec.md). A photograph is credited next to the face it shows.
        NameText(sourceLine, typography.caption, color = colors.textSecondary)
        if (picture != null) QuranText("Photograph by ${picture.author}, ${picture.licence}.", typography.caption, color = colors.textSecondary)
        Spacer(Modifier.height(Spacing.s))
        // What the recording is stands one tap away: four lines of small print pushed the surahs down, and most readers never ask for them.
        ExpandableRow("About this recording", "Style, audio quality and following along", LucideIcons.AudioLines) {
            Column(Modifier.fillMaxWidth().padding(bottom = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                ReciterLine("Recitation and style: ${reciter.details.recitation ?: "its source does not say"}", colors.textSecondary)
                QuranText("Audio: ${reciter.details.bitrate}", typography.caption, color = colors.textSecondary)
                QuranText(reciter.followsAlongLine(), typography.caption, color = colors.textSecondary)
                reciter.timesLine()?.let { QuranText(it, typography.caption, color = colors.textSecondary) }
            }
        }
    }
}

// The recitation as a whole, as a row like the surahs under it: how much of it is here, and the one word that gets the rest, pauses it or continues it.
@Composable
private fun Whole(packs: List<DownloadPack>, states: List<PackState>, onAsk: () -> Unit, onPause: () -> Unit, onContinue: () -> Unit) {
    val running = states.any { it is PackState.Working || (it == PackState.Waiting || it == PackState.WaitingForWifi) }
    val stopped = states.any { it is PackState.Paused || it is PackState.Failed }
    val allHere = states.all { it == PackState.Ready }
    val fraction = wholeFraction(states, packs)
    Column(Modifier.fillMaxWidth().padding(top = Spacing.xl)) {
        QuranText("The recitation", QuranTheme.typography.label, color = QuranTheme.colors.ornamentText)
        PackRow(
            title = "All 114 surahs",
            line = wholeLine(states, packs),
            mark = when {
                running -> MarkKind.Busy(fraction)
                stopped -> MarkKind.Paused
                allHere -> MarkKind.Done
                else -> MarkKind.Offer
            },
            progress = if (running || stopped) fraction else null,
            action = when {
                running -> "Pause"
                stopped -> "Continue"
                allHere -> null
                else -> "Download all"
            },
            onAction = if (running) onPause else if (stopped) onContinue else onAsk,
            onClick = if (running) onPause else if (stopped) onContinue else onAsk,
        )
        HairlineDivider()
    }
}
