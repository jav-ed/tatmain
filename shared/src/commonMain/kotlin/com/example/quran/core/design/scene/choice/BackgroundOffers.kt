package com.example.quran.core.design.scene.choice

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.example.quran.core.design.components.downloads.pack.fraction
import com.example.quran.core.design.components.downloads.pack.mark
import com.example.quran.core.design.components.downloads.pack.PackRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.actionWord
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.rowWords
import com.example.quran.core.scene.ReadyPlaces
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.web.RequestBackgrounds

/**
 * The backgrounds that are not on the phone yet, on every page that chooses one (the home's and the adhan's): our paintings (owner, 2026-12-17) and the backgrounds of the website (owner,
 * 2026-12-18), one row each under the cards that fetches it, with its size, and where it stands while it comes. Once a background is here ([ready]) it is a card and its row is gone.
 * The website's list comes from its catalogue, which this row asks for once a page opens it; while it is not here one line says so and tries again on a tap.
 * A device that cannot download ([center] null) says so in one line.
 */
@Composable
fun BackgroundOffers(center: DownloadCenter?, ready: ReadyPlaces) {
    val missing = ScenePicture.entries.filter { it.packId != null && !ready.has(it) }
    if (missing.isEmpty()) return
    if (center == null) {
        Caption(BACKGROUNDS_UNAVAILABLE)
        return
    }
    val catalogue = center.backgrounds
    RequestBackgrounds(center)
    val states by center.states.collectAsState()
    val packs = center.packs.associateBy { it.id }
    missing.forEach { picture ->
        val id = checkNotNull(picture.packId)
        val pack = packs[id] ?: return@forEach
        Offer(center, picture, pack, states.getValue(id))
    }
    if (catalogue != null && missing.any { it.place != null && it.packId !in packs }) {
        val loading by catalogue.loading.collectAsState()
        val problem by catalogue.problem.collectAsState()
        val words = when {
            loading -> "Checking backgrounds…"
            problem != null -> "$problem · Retry"
            else -> "Loading backgrounds…"
        }
        QuranText(words, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary,
            modifier = Modifier.clickable(enabled = !loading, role = Role.Button) { catalogue.open(center) }.heightIn(min = Spacing.touchTarget).padding(horizontal = Spacing.l, vertical = Spacing.s))
    }
}

@Composable
private fun Offer(center: DownloadCenter, picture: ScenePicture, pack: DownloadPack, state: PackState) {
    fun act() = when (state) {
        PackState.NotYet, is PackState.Paused, is PackState.Failed -> center.get(pack.id)
        PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> center.pause(pack.id)
        PackState.Ready -> Unit
    }
    PackRow(
        title = picture.label,
        line = if (state == PackState.NotYet) "${picture.line} · ${formatBytes(pack.bytes)}" else pack.rowWords(state, builtIn = false),
        mark = state.mark(pack), progress = state.fraction(pack), action = state.actionWord(),
        onClick = ::act, onAction = ::act,
        modifier = Modifier.padding(horizontal = Spacing.l),
    )
}

private const val BACKGROUNDS_UNAVAILABLE = "The backgrounds come from our server, and this device cannot download them."
