package com.example.quran.feature.downloads.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.pages.SheetHost
import com.example.quran.core.design.components.pages.SheetSurface
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadRemovalPlan
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.download.WIFI_VPN_WORDS
import com.example.quran.feature.downloads.hub.SectionLabel
import com.example.quran.feature.downloads.hub.icon

/** The existing hub keeps its layout; policy and cleanup use the same switch, row and sheet controls as its neighbours. */
@Composable
internal fun DownloadControls(center: DownloadCenter, onAskRemoval: () -> Unit) {
    val typography = QuranTheme.typography
    val caption = typography.caption.copy(textDirection = TextDirection.ContentOrLtr)
    val colors = QuranTheme.colors
    val complete by center.catalogueReady.collectAsState()
    val removing by center.removalState.collectAsState()
    val plan = rememberRemovalPlan(center)

    center.policy?.let { policy ->
        val state by policy.state.collectAsState()
        if (state.canChoose || state.wifiOnly) {
            SectionLabel("How it downloads")
            SwitchRow("Download on Wi-Fi only", state.wifiOnly, policy::chooseWifiOnly, description = when {
                !state.canChoose -> "This device cannot check Wi-Fi. Turn this off to download."
                !state.wifiOnly -> "Uses your current connection, including mobile data."
                state.network == DownloadNetwork.Vpn -> WIFI_VPN_WORDS
                state.network == DownloadNetwork.Wifi -> "Downloads continue while Wi-Fi is available."
                else -> "Downloads wait for a Wi-Fi connection."
            })
            QuranText("This choice also applies to online listening.", caption, color = colors.textSecondary)
        }
    }
    when {
        removing != null -> QuranText("Removing downloads · ${removing!!.completed} of ${removing!!.total}", caption)
        !complete -> QuranText("Checking your downloads", caption, color = colors.textSecondary)
        // Apart from the kinds above, so a row that removes is never mistaken for one that adds.
        plan != null && plan.packs.isNotEmpty() -> Column {
            SectionLabel("Clean up")
            MenuRow("Remove downloads", "Extra files and unfinished downloads", onAskRemoval, icon = LucideIcons.Trash)
        }
    }
    if (plan?.retained?.isNotEmpty() == true) QuranText("Kept because you're using them: ${plan.retained.joinToString()}.", caption, color = colors.textSecondary)
}

/** This belongs to the page's full-screen Box, outside its scroll column. */
@Composable
internal fun BoxScope.DownloadRemovalSheet(center: DownloadCenter, asking: Boolean, onDismiss: () -> Unit, onBeforeAudioRemoval: () -> Unit) {
    val typography = QuranTheme.typography
    val title = typography.title.copy(textDirection = TextDirection.ContentOrLtr)
    val body = typography.body.copy(textDirection = TextDirection.ContentOrLtr)
    val caption = typography.caption.copy(textDirection = TextDirection.ContentOrLtr)
    val colors = QuranTheme.colors
    val plan = rememberRemovalPlan(center)
    SheetHost(visible = asking, onDismiss = onDismiss) {
        SheetSurface(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            QuranText("Remove downloads?", title)
            if (plan == null || plan.packs.isEmpty()) {
                QuranText("There are no extra downloads to remove just now.", body)
                TextButton("Close", onDismiss)
            } else {
                val count = if (plan.packs.size == 1) "1 download" else "${plan.packs.size} downloads"
                QuranText("$count will be removed from this phone. Unfinished downloads will be cancelled. You can get them again.", body)
                QuranText("The files included with Tatmain, your notes and saved places stay.", caption, color = colors.textSecondary)
                if (plan.retained.isNotEmpty()) QuranText("Kept because you're using them: ${plan.retained.joinToString()}.", caption, color = colors.textSecondary)
                if (plan.packs.any { it.kind == AssetKind.Recitation }) QuranText("Playback will stop before recordings are removed.", caption, color = colors.textSecondary)
                PrimaryButton("Remove downloads", {
                    if (plan.packs.any { it.kind == AssetKind.Recitation }) onBeforeAudioRemoval()
                    center.removeDownloads()
                    onDismiss()
                })
                TextButton("Keep downloads", onDismiss)
            }
        }
    }
}

@Composable
private fun rememberRemovalPlan(center: DownloadCenter): DownloadRemovalPlan? {
    val states by center.states.collectAsState()
    val revision by center.inventoryRevision.collectAsState()
    val protections by center.protections.collectAsState()
    val complete by center.catalogueReady.collectAsState()
    val removing by center.removalState.collectAsState()
    return remember(states, revision, protections, complete, removing) { center.removalPlan() }
}
