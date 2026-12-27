package com.example.quran.feature.reciters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.example.quran.core.design.components.downloads.TickWhenAPackArrives
import com.example.quran.core.design.components.downloads.isOffline
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.rows.ExpandableRow
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.model.source
import com.example.quran.core.language.words.PlayerControlsText
import com.example.quran.core.language.words.PlayerRecitersText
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
        RecitationsLoadingPage(PlayerControlsText.reciter, onBack)
        return
    }

    val samples = rememberReciterSamples(center, player, metadata)
    val states by (center?.states ?: remember { kotlinx.coroutines.flow.MutableStateFlow(emptyMap()) }).collectAsState()
    val packs = center?.recitations?.get(reciter.id)?.surahs.orEmpty()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var asking by rememberSaveable { mutableStateOf(false) }
    if (center != null) TickWhenAPackArrives(center)

    Box {
        LazyPageScaffold(title = PlayerControlsText.reciter, onBack = onBack) {
            item(key = "hero") { PageStage(reciter, chosen, samples.stateOf(reciter, playerState, states), { samples.press(reciter, playerState) }, onChoose) }
            item(key = "facts") { Facts(reciter, sourceLine = packs.firstOrNull { it.alsoFrom != null }?.source() ?: reciter.source.provider.source(reciter.name)) }
            item(key = "photographs") {
                val images = LocalReciterPictures.current.galleries[reciter.id]
                if (!images.isNullOrEmpty()) MenuRow(PlayerRecitersText.photographs, if (images.size == 1) PlayerRecitersText.viewPhotograph else PlayerRecitersText.viewPhotographs(images.size), onOpenPictures, icon = LucideIcons.Image)
            }
            if (center != null && packs.isNotEmpty()) {
                val packStates = packs.map { states.getValue(it.id) }
                item(key = "whole") {
                    WholeRow(PlayerRecitersText.theRecitation, wholeLine(packStates, packs), center, packs, packStates) { asking = true }
                }
                if (reciter.shape == com.example.quran.core.audio.AudioShape.PerAyah) item(key = "juz") {
                    MenuRow(title = PlayerRecitersText.juzDownloads, subtitle = PlayerRecitersText.keepJuz, icon = LucideIcons.Download, onClick = onOpenJuz)
                    HairlineDivider()
                }
                packRows(center, packs, states) { openId = it }
            }
        }
        if (center != null) {
            PackSheetLayer(center, openId, onClose = { openId = null }, onUse = { onChoose() })
            WholeSheetLayer(asking, packs.filter { states[it.id] != PackState.Ready }, center.isOffline(), onClose = { asking = false }, onGet = { asking = false; center.getAll(packs.map { it.id }) })
        }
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
        if (picture != null) QuranText(PlayerRecitersText.photographBy(picture.author, picture.licence), typography.caption, color = colors.textSecondary)
        Spacer(Modifier.height(Spacing.s))
        // What the recording is stands one tap away: four lines of small print pushed the surahs down, and most readers never ask for them.
        ExpandableRow(PlayerRecitersText.aboutRecording, PlayerRecitersText.aboutRecordingLine, LucideIcons.AudioLines) {
            Column(Modifier.fillMaxWidth().padding(bottom = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                ReciterLine(PlayerRecitersText.style(reciter.details.recitation ?: PlayerRecitersText.styleUnknown), colors.textSecondary)
                QuranText(PlayerRecitersText.audio(reciter.details.bitrate), typography.caption, color = colors.textSecondary)
                QuranText(reciter.followsAlongLine(), typography.caption, color = colors.textSecondary)
                reciter.timesLine()?.let { QuranText(it, typography.caption, color = colors.textSecondary) }
            }
        }
    }
}
