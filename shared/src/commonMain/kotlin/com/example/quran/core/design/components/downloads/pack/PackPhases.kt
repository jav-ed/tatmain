package com.example.quran.core.design.components.downloads.pack

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.sheets.FootAction
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.downloads.AskBody
import com.example.quran.core.design.components.downloads.NO_NETWORK
import com.example.quran.core.design.components.downloads.downloadNote
import com.example.quran.core.design.components.loading.LoadingBanner
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.INSTALLED_WORDS
import com.example.quran.core.download.askWords
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.InstallProgress
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.model.source
import com.example.quran.core.download.model.thanks
import com.example.quran.core.download.numbers
import com.example.quran.core.download.words

/*
 * What the sheet of a pack says in each of its phases, in the order a download goes through them. The one action of a phase is the foot of the sheet ([packFoot]); what stands in the body are the
 * quiet choices beside it (throw away, remove, done). Every phase has the cross of the header as its way out, so none of them repeats it.
 */

/** The one action of the sheet in this phase, or null where there is none to take (a pack that is here and has nothing to be used for). */
internal fun packFoot(pack: DownloadPack, state: PackState, actions: PackActions): FootAction? {
    fun transfer(label: String, detail: String?) = if (actions.offline) FootAction.Blocked(label, NO_NETWORK) else FootAction.Ready(label, actions.get, detail)
    return when (state) {
        PackState.NotYet -> transfer(if (pack.kind == AssetKind.Font) "Get font" else "Get it", formatBytes(pack.bytes))
        PackState.Waiting, PackState.WaitingForWifi -> FootAction.Working("Waiting", 0f)
        // Once the bytes have arrived the foot stays full while they are checked and put in place.
        is PackState.Working -> FootAction.Working(
            "Getting it",
            state.fraction(pack) ?: if (state.progress is InstallProgress.Starting || state.progress is InstallProgress.TryingAgain) 0f else 1f,
            state.progress.numbers(),
        )
        is PackState.Paused -> transfer("Continue", null)
        PackState.Ready -> actions.use?.let { use -> (actions.useWords ?: pack.kind.useWords)?.let { FootAction.Ready(it, use) } }
        is PackState.Failed -> transfer("Try again", null)
    }
}

// The ask: the same as the one before a whole recitation (AskBody), with the size and the source of this pack.
@Composable
internal fun PackAsk(pack: DownloadPack) {
    // Owner, 2026-10-25: font rights/notices are handled internally; font acquisition is an ordinary size-and-Get choice.
    if (pack.kind == AssetKind.Font) {
        QuranText("Available offline after download", QuranTheme.typography.body.copy(textDirection = TextDirection.ContentOrLtr), Modifier.fillMaxWidth())
        return
    }
    AskBody(pack.askWords(), listOf(pack.license), downloadNote(listOf(pack.provider)))
}

// While it runs: the Bismillah banner says the step, and the foot of the sheet fills with the bytes and says the numbers.
@Composable
internal fun PackRunning(pack: DownloadPack, state: PackState, actions: PackActions) {
    when (state) {
        PackState.Waiting -> LoadingBanner(message = "Waiting for its turn", detail = "", progress = null)
        PackState.WaitingForWifi -> LoadingBanner(message = "Waiting for Wi-Fi", detail = actions.waitingReason ?: "Your download continues when Wi-Fi is available.", progress = null)
        is PackState.Working -> LoadingBanner(message = state.progress.words(pack))
        else -> error("A running download phase requires Waiting or Working, got $state for ${pack.id}")
    }
    QuranText("Keep the app open until it is done. If it stops, it continues from where it was.", QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, textAlign = TextAlign.Center)
    TextButton("Pause", actions.pause)
}

@Composable
internal fun PackPaused(state: PackState.Paused, actions: PackActions) {
    QuranText(state.words(), QuranTheme.typography.body, textAlign = TextAlign.Center)
    TextButton(if (state.keptBytes > 0) "Throw away what was kept" else "Cancel this download", actions.discard)
}

// The finished install: the alhamdulillah, the thanks and the du'a, where the data comes from, and the one thing to do with it.
@Composable
internal fun PackJustInstalled(pack: DownloadPack, actions: PackActions, onClose: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    // An entry and not a title: the name of the pack above it is the title of the sheet.
    QuranText(INSTALLED_WORDS, if (pack.kind == AssetKind.Font) typography.entry.copy(textDirection = TextDirection.ContentOrLtr) else typography.entry, color = colors.ornamentText, textAlign = TextAlign.Center)
    // The thanks follows the alhamdulillah at once and the facts come after it (Project_Manag/Docs/Thanks/target_Spec.md). The words are set so the du'a never ends with a word alone (NoWidowText).
    if (pack.provider.creditInApp) NoWidowText(pack.thanks(), typography.body, textAlign = TextAlign.Center)
    if (pack.kind != AssetKind.Font) QuranText(pack.source(), typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
    TextButton("Done", onClose)
}

// A pack that was here before: where it came from, the thanks, and a way to take it off the phone, in two steps.
@Composable
internal fun PackInstalled(pack: DownloadPack, builtIn: Boolean, actions: PackActions, onClose: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    var asking by remember(pack.id) { mutableStateOf(false) }
    QuranText(if (builtIn) "Part of the app itself." else if (pack.kind == AssetKind.Font) "Available offline · ${formatBytes(pack.bytes)}" else "On this phone, ${formatBytes(pack.bytes)}, checked.", typography.body, textAlign = TextAlign.Center)
    if (!builtIn && actions.remove == null) QuranText("Kept by your other downloads. Keep this one too if you want it to stay when they are removed.", typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
    if (pack.provider.creditInApp) NoWidowText(pack.thanks(), typography.body, textAlign = TextAlign.Center)
    if (pack.kind != AssetKind.Font) QuranText(pack.source(), typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
    val removal = actions.remove
    if (!builtIn && removal == null) TextButton("Keep this download", actions.get)
    if (!builtIn && removal != null) {
        if (removal.blocked != null) {
            QuranText(removal.blocked, typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
        } else if (asking) {
            QuranText(if (removal.shared) "Remove this download? Other downloads keep the files they need." else "Remove it from this phone? You can get it again whenever you like.", typography.body, textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                TextButton("Remove", { removal.perform(); onClose() })
                TextButton("Keep", { asking = false })
            }
        } else {
            TextButton(if (removal.shared) "Remove this download" else "Remove from this phone", { asking = true })
        }
    }
}

@Composable
internal fun PackFailed(pack: DownloadPack, state: PackState.Failed, actions: PackActions) {
    QuranText(state.failure.words(pack), QuranTheme.typography.body, textAlign = TextAlign.Center)
    if (state.keptBytes > 0) TextButton("Throw away what was kept", actions.discard)
    else if (state.hasRequest) TextButton("Cancel this download", actions.discard)
}
