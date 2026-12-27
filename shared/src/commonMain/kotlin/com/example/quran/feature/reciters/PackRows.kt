package com.example.quran.feature.reciters

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.downloads.pack.PackRow
import com.example.quran.core.design.components.downloads.pack.fraction
import com.example.quran.core.design.components.downloads.pack.mark
import com.example.quran.core.design.components.loading.MarkKind
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.rowMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.actionWord
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.language.words.PlayerRecitersText
import com.example.quran.core.language.words.SharedActionsText

/** The surahs (or juzs) of one voice, each with its size or what it is doing. [onOpen] shows the sheet of a pack. */
internal fun LazyListScope.packRows(center: DownloadCenter, packs: List<DownloadPack>, states: Map<String, PackState>, onOpen: (String) -> Unit) {
    items(packs, key = { it.id }) { pack ->
        val state = states.getValue(pack.id)
        Column(rowMotion()) {
            PackRow(
                title = pack.title,
                line = surahLine(pack, state),
                mark = state.mark(pack),
                progress = state.fraction(pack),
                action = if (state == PackState.NotYet) SharedActionsText.download else state.actionWord(),
                actionIcon = LucideIcons.Download.takeIf { state == PackState.NotYet },
                // Asking is done in the sheet, the rest happens at once.
                onAction = { when (state) {
                    PackState.NotYet, PackState.Ready -> onOpen(pack.id)
                    PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> center.pause(pack.id)
                    is PackState.Paused, is PackState.Failed -> center.get(pack.id)
                } },
                onClick = { onOpen(pack.id) },
            )
            HairlineDivider()
        }
    }
}

/** All the surahs of a voice, as a row like the surahs under it: how much of it is here, and the one word that gets the rest, pauses it or continues it. */
@Composable
internal fun WholeRow(label: String, line: String, center: DownloadCenter, packs: List<DownloadPack>, states: List<PackState>, onAsk: () -> Unit) {
    val running = states.any { it is PackState.Working || it == PackState.Waiting || it == PackState.WaitingForWifi }
    val stopped = states.any { it is PackState.Paused || it is PackState.Failed }
    val allHere = states.all { it == PackState.Ready }
    val fraction = wholeFraction(states, packs)
    val press = {
        // The states are asked for again: one may have changed since this was drawn.
        if (running) center.pauseAll(packs.map { it.id }.filter { id -> center.stateOf(id).let { it == PackState.Waiting || it == PackState.WaitingForWifi || it is PackState.Working } })
        else if (stopped) center.getAll(packs.map { it.id }.filter { id -> center.stateOf(id).let { it is PackState.Paused || it is PackState.Failed } })
        else onAsk()
    }
    Column(Modifier.fillMaxWidth().padding(top = Spacing.xl)) {
        QuranText(label, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText)
        PackRow(
            title = PlayerRecitersText.allSurahs(packs.size),
            line = line,
            mark = when {
                running -> MarkKind.Busy(fraction)
                stopped -> MarkKind.Paused
                allHere -> MarkKind.Done
                else -> MarkKind.Offer
            },
            progress = if (running || stopped) fraction else null,
            action = when {
                running -> SharedActionsText.pause
                stopped -> SharedActionsText.goOn
                allHere -> null
                else -> PlayerRecitersText.downloadAll
            },
            onAction = press,
            onClick = press,
        )
        HairlineDivider()
    }
}
