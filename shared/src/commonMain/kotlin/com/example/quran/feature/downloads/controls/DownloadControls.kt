package com.example.quran.feature.downloads.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadRemovalPlan
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.download.WIFI_VPN_WORDS
import com.example.quran.core.language.words.DownloadsPageText
import com.example.quran.core.language.words.SharedCountsText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.feature.downloads.hub.SectionLabel
import com.example.quran.feature.downloads.hub.icon

/** The existing hub keeps its layout; policy and cleanup use the same switch, row and sheet controls as its neighbours. */
@Composable
internal fun DownloadControls(center: DownloadCenter, plan: DownloadRemovalPlan?, onAskRemoval: (DownloadRemovalPlan) -> Unit) {
    val typography = QuranTheme.typography
    val caption = typography.caption.copy(textDirection = TextDirection.ContentOrLtr)
    val colors = QuranTheme.colors
    val complete by center.catalogueReady.collectAsState()
    val removing by center.removalState.collectAsState()

    center.policy?.let { policy ->
        val state by policy.state.collectAsState()
        if (state.canChoose || state.wifiOnly) {
            SectionLabel(DownloadsPageText.how)
            SwitchRow(DownloadsPageText.wifiOnly, state.wifiOnly, policy::chooseWifiOnly, description = when {
                !state.canChoose -> DownloadsPageText.cannotCheck
                !state.wifiOnly -> DownloadsPageText.anyConnection
                state.network == DownloadNetwork.Vpn -> WIFI_VPN_WORDS
                state.network == DownloadNetwork.Wifi -> DownloadsPageText.whileWifi
                else -> DownloadsPageText.waitWifi
            })
            QuranText(DownloadsPageText.alsoListening, caption, color = colors.textSecondary)
        }
    }
    when {
        removing != null -> QuranText(DownloadsPageText.removing(removing!!.completed, removing!!.total), caption)
        !complete -> QuranText(DownloadsPageText.checking, caption, color = colors.textSecondary)
        // Apart from the kinds above, so a row that removes is never mistaken for one that adds.
        plan != null && plan.packs.isNotEmpty() -> Column {
            SectionLabel(DownloadsPageText.cleanUp)
            MenuRow(DownloadsPageText.remove, DownloadsPageText.removeLine, { onAskRemoval(plan) }, icon = LucideIcons.Trash)
        }
    }
    if (plan?.retained?.isNotEmpty() == true) QuranText(DownloadsPageText.kept(plan.retained.joinToString()), caption, color = colors.textSecondary)
}

/** This belongs to the page's full-screen Box, outside its scroll column. */
@Composable
internal fun BoxScope.DownloadRemovalSheet(center: DownloadCenter, plan: DownloadRemovalPlan?, asking: Boolean, onDismiss: () -> Unit, onBeforeAudioRemoval: () -> Unit) {
    val typography = QuranTheme.typography
    val title = typography.title.copy(textDirection = TextDirection.ContentOrLtr)
    val body = typography.body.copy(textDirection = TextDirection.ContentOrLtr)
    val caption = typography.caption.copy(textDirection = TextDirection.ContentOrLtr)
    val colors = QuranTheme.colors
    SheetHost(visible = asking, onDismiss = onDismiss) {
        SheetSurface(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            QuranText(DownloadsPageText.removeAsk, title)
            if (plan == null || plan.packs.isEmpty()) {
                QuranText(DownloadsPageText.nothingToRemove, body)
                TextButton(SharedPagesText.close, onDismiss)
            } else {
                val count = SharedCountsText.downloads(plan.packs.size)
                QuranText(DownloadsPageText.willBeRemoved(count), body)
                QuranText(DownloadsPageText.stays, caption, color = colors.textSecondary)
                if (plan.retained.isNotEmpty()) QuranText(DownloadsPageText.kept(plan.retained.joinToString()), caption, color = colors.textSecondary)
                if (plan.packs.any { it.kind.isRecording }) QuranText(DownloadsPageText.playbackStops, caption, color = colors.textSecondary)
                PrimaryButton(DownloadsPageText.remove, {
                    if (plan.packs.any { it.kind.isRecording }) onBeforeAudioRemoval()
                    center.removeDownloads(plan)
                    onDismiss()
                })
                TextButton(DownloadsPageText.keep, onDismiss)
            }
        }
    }
}
