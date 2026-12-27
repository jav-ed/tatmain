package com.example.quran.feature.reciters.spoken

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.data.SpokenDownloads
import com.example.quran.core.design.components.cards.stage.StagePill
import com.example.quran.core.design.components.cards.stage.stage
import com.example.quran.core.design.components.controls.selection.UnderlineTabs
import com.example.quran.core.design.components.downloads.TickWhenAPackArrives
import com.example.quran.core.design.components.downloads.isOffline
import com.example.quran.core.design.components.downloads.pack.PackSheetLayer
import com.example.quran.core.design.components.loading.LoadingBanner
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.LanguageMark
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.kinds.SpokenPacks
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.language.words.PlayerSpokenText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.QuranMetadata
import com.example.quran.feature.reciters.WholeRow
import com.example.quran.feature.reciters.WholeSheetLayer
import com.example.quran.feature.reciters.packRows
import com.example.quran.feature.reciters.wholeLine

/** One translation that is read aloud: whose it is, the choice to hear it, and the whole of it, its surahs and its juzs to keep on the phone, as on the page of a reciter. */
@Composable
fun SpokenVoiceScreen(
    voice: TranslationVoice, chosen: Boolean, center: DownloadCenter, downloads: SpokenDownloads, metadata: QuranMetadata,
    onChoose: () -> Unit, onUse: (DownloadPack) -> Unit, onBack: () -> Unit,
) {
    LaunchedEffect(voice.id) { downloads.open(voice, metadata) }
    val states by center.states.collectAsState()
    // The states come with the packs, so a pack without one is not drawn yet.
    val packs = center.packsByKind[AssetKind.SpokenTranslation].orEmpty().filter { SpokenPacks.voiceOf(it.id) == voice && it.id in states }
    val (juzs, surahs) = packs.partition { SpokenPacks.isJuz(it.id) }
    var byJuz by rememberSaveable { mutableStateOf(false) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var asking by rememberSaveable { mutableStateOf(false) }
    TickWhenAPackArrives(center)
    Box {
        LazyPageScaffold(title = voice.languageName, onBack = onBack) {
            item(key = "stage") { VoiceStage(voice, chosen, onChoose) }
            item(key = "source") { NameText(voice.sourceLine, QuranTheme.typography.caption, Modifier.padding(top = Spacing.l), color = QuranTheme.colors.textSecondary) }
            if (packs.isEmpty()) {
                item(key = "loading") { LoadingBanner(PlayerSpokenText.gettingList) }
            } else {
                val surahStates = surahs.map { states.getValue(it.id) }
                item(key = "whole") { WholeRow(PlayerSpokenText.theTranslation, wholeLine(surahStates, surahs, translation = true), center, surahs, surahStates) { asking = true } }
                if (juzs.isNotEmpty()) item(key = "tabs") {
                    UnderlineTabs(listOf(SharedPlacesText.surahs, SharedPlacesText.juz), if (byJuz) 1 else 0, { byJuz = it == 1 }, Modifier.padding(top = Spacing.l))
                }
                packRows(center, if (byJuz) juzs else surahs, states) { openId = it }
            }
        }
        PackSheetLayer(center, openId, onClose = { openId = null }, onUse = onUse)
        WholeSheetLayer(
            asking, surahs.filter { states[it.id] != PackState.Ready }, center.isOffline(), onClose = { asking = false },
            onGet = { asking = false; center.getAll(surahs.map { it.id }) }, title = PlayerSpokenText.whole,
        )
    }
}

/** The source asks to be named with the version of its translation. */
private val TranslationVoice.sourceLine: String get() = PlayerSpokenText.from(provider.displayName, provider.address) + version?.let { PlayerSpokenText.version(it) }.orEmpty()

@Composable
private fun VoiceStage(voice: TranslationVoice, chosen: Boolean, onChoose: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val radius = with(LocalDensity.current) { MARK.toPx() / 2 }
    val top = with(LocalDensity.current) { TOP.toPx() } + radius
    Column(
        Modifier.fillMaxWidth().stage({ Offset(it.width / 2, top) }, radius, wordsAt = Offset(0f, 1f)).padding(start = Spacing.l, end = Spacing.l, top = TOP, bottom = Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LanguageMark(voice.sign, MARK, round = true)
        NameText(voice.title, typography.entry, Modifier.padding(top = Spacing.xl, bottom = Spacing.xs), color = colors.onHero, textAlign = TextAlign.Center)
        QuranText(voice.detail, typography.caption, color = colors.heroQuiet, textAlign = TextAlign.Center)
        // The word turns into a fact with a tick in the same place, as on the page of a reciter.
        Row(Modifier.padding(top = Spacing.xl).heightIn(min = Spacing.touchTarget), Arrangement.spacedBy(Spacing.s), Alignment.CenterVertically) {
            if (chosen) {
                LucideIcon(LucideIcons.Check, colors.heroOrnament, size = IconSize.small)
                QuranText(PlayerSpokenText.hearing, typography.label, color = colors.heroOrnament)
            } else StagePill(onChoose, filled = true) { QuranText(PlayerSpokenText.hearThis, typography.label, color = colors.heroDeep) }
        }
    }
}

private val MARK = 96.dp
private val TOP = 32.dp
