package com.example.quran.feature.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.choice.gallery.BackgroundTile
import com.example.quran.core.design.scene.choice.gallery.rememberBackgroundSelection
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.PackState
import com.example.quran.core.language.words.LookScenesText
import com.example.quran.core.language.words.WelcomeText
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.WELCOME_PICTURES

/**
 * The background of the home on the first-run page (owner, 2026-12-24): it says which one the app is bringing, how far it is, and offers a few others. A tap chooses at once, also before the
 * picture is here, because the reader may leave the page in the next moment.
 */
@Composable
fun WelcomeBackground(
    chosen: ScenePicture,
    downloads: DownloadCenter,
    sky: SkyNow,
    onChoose: (ScenePicture) -> Unit,
    onOpenAll: () -> Unit,
) {
    val selection = rememberBackgroundSelection(downloads, chosen, chooseAtOnce = true, onChoose)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            QuranText(WelcomeText.homeBackground, QuranTheme.typography.entry, Modifier.weight(1f).semantics { heading() })
            TextButton(LookScenesText.viewAll, onOpenAll, Modifier.heightIn(min = Spacing.touchTarget))
        }
        val state = chosen.packId?.let(selection.states::get)
        val size = chosen.packId?.takeIf { state != null }?.let { formatBytes(downloads.pack(it).bytes) }
        QuranText(backgroundWords(chosen, if (selection.ready.has(chosen)) PackState.Ready else state, size),
            QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
        WELCOME_PICTURES.chunked(if (isLargeText()) 2 else WELCOME_PICTURES.size).forEach { pictures ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                pictures.forEach { BackgroundTile(it, selection, sky, Modifier.weight(1f), TILE_RATIO) }
            }
        }
    }
}

/** What the page says about the chosen background. [state] is null for a website background whose list is not here yet, [size] the size of its download. */
internal fun backgroundWords(picture: ScenePicture, state: PackState?, size: String?): String = when (state) {
    PackState.Ready -> WelcomeText.pictureHere(picture.label)
    PackState.Waiting, is PackState.Working -> WelcomeText.pictureComing(picture.label, known(size, picture))
    PackState.WaitingForWifi -> WelcomeText.pictureWifi(picture.label, known(size, picture))
    PackState.NotYet, is PackState.Paused, is PackState.Failed -> WelcomeText.pictureTap(picture.label, known(size, picture))
    null -> WelcomeText.pictureNotYet(picture.label)
}

private fun known(size: String?, picture: ScenePicture): String = checkNotNull(size) { "The background $picture has a download but no size was given for it" }

private const val TILE_RATIO = .68f
