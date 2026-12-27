package com.example.quran.feature.downloads.updates

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.PackState
import com.example.quran.core.language.words.DownloadsPageText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.updates.Update
import com.example.quran.core.updates.Updates
import com.example.quran.feature.downloads.hub.AdhanTimings
import com.example.quran.feature.downloads.hub.KindEnd
import com.example.quran.feature.downloads.hub.KindRow
import com.example.quran.feature.downloads.hub.SectionLabel
import com.example.quran.feature.downloads.hub.TimingNotice

@Composable
internal fun UpdatesHeading() = SectionLabel(DownloadsPageText.updates)

/** What the app keeps current by itself: the times of the adhan words, with the choice of it. */
@Composable
internal fun KeptCurrent(center: DownloadCenter) {
    center.timings?.let {
        TimingNotice(it)
        AdhanTimings(it)
    }
}

/** Whether a pack with a newer version still waits for the reader. One on its way stands in the part of that name instead. */
internal fun PackState.asksForUpdate() = this == PackState.Ready || this is PackState.Failed

/**
 * What on this phone has a newer version, on top of the Downloads page and only when there is something (owner, 2026-12-24: one central place for updates). Rows like the rest of the page, each with
 * what is better in it and one word that acts; one word for all of them when several wait. One that is on its way has moved to the part of that name, so it is not here twice.
 */
@Composable
internal fun WaitingUpdates(updates: Updates, open: List<Update>, center: DownloadCenter, states: Map<String, PackState>) {
    Column {
        open.forEach { update ->
            val failed = states.getValue(update.packId) is PackState.Failed
            KindRow(
                icon = LucideIcons.RefreshCw,
                name = update.name,
                line = when {
                    failed -> DownloadsPageText.updateFailed
                    else -> update.change ?: DownloadsPageText.newerFrom(update.publisher)
                },
                end = KindEnd.Word(if (failed) SharedActionsText.tryAgain else DownloadsPageText.update),
                onClick = { updates.take(update) },
            )
            HairlineDivider()
        }
        if (open.size > 1) TextButton(if (open.size == 2) DownloadsPageText.updateBoth else DownloadsPageText.updateAll(open.size), { open.forEach(updates::take) }, atStart = true)
        NoWidowText(
            formatBytes(open.sumOf { center.pack(it.packId).bytes }).let { if (open.size == 1) DownloadsPageText.oneStays(it) else DownloadsPageText.manyStay(it) },
            QuranTheme.typography.caption, Modifier.padding(top = Spacing.s, bottom = Spacing.l), color = QuranTheme.colors.textSecondary,
        )
    }
}
