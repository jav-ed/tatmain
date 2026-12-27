package com.example.quran.feature.reciters.portraits

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.example.quran.core.audio.LocalReciterPictures
import com.example.quran.core.audio.PictureCredit
import com.example.quran.core.audio.Reciter
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.controls.selection.UnderlineTabs
import com.example.quran.core.design.components.downloads.pack.PackSheetLayer
import com.example.quran.core.design.components.downloads.pack.fraction
import com.example.quran.core.design.components.downloads.pack.mark
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.downloads.pack.PackRow
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.rememberPortraitBitmap
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.actionWord
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.PackState
import com.example.quran.core.language.words.PlayerRecitersText
import com.example.quran.feature.reciters.surahLine

/** A small, explicitly requested gallery. Original framing and per-image rights stay visible; no background image fetching. */
@Composable
fun PortraitsScreen(reciter: Reciter, center: DownloadCenter?, onCredits: (PictureCredit) -> Unit, onBack: () -> Unit) {
    val pictures = LocalReciterPictures.current
    val images = pictures.galleries[reciter.id]
    var selected by rememberSaveable(reciter.id) { mutableStateOf<String?>(null) }
    var openPack by rememberSaveable { mutableStateOf<String?>(null) }
    Box {
        PageScaffold(title = PlayerRecitersText.photographs, onBack = onBack) {
            NameText(reciter.name, QuranTheme.typography.entry)
            if (images == null) {
                QuranText(if (pictures.loaded) PlayerRecitersText.noPhotographs else PlayerRecitersText.loadingPhotographs, QuranTheme.typography.body)
                return@PageScaffold
            }
            val credit = if (selected == null) images.first() else images.single { it.file == selected }
            val index = images.indexOf(credit)
            // Keep selection above the changing image height. Shared tabs fit short names and scroll at large text sizes.
            if (images.size > 1) UnderlineTabs(images.indices.map { PlayerRecitersText.photo(it + 1) }, index, { selected = images[it].file })
            QuranText(PlayerRecitersText.photographOf(index + 1, images.size), QuranTheme.typography.label)
            val bitmap = rememberPortraitBitmap(credit)
            if (bitmap != null) {
                Image(bitmap, PlayerRecitersText.photographSpoken(reciter.name, credit.author),
                    Modifier.fillMaxWidth().aspectRatio((bitmap.width.toFloat() / bitmap.height).coerceIn(0.8f, 1.6f)), contentScale = ContentScale.Fit)
            } else {
                QuranText(PlayerRecitersText.photographNotHere, QuranTheme.typography.body)
            }
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                NameText(PlayerRecitersText.photographer(credit.author), QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
                TextButton(PlayerRecitersText.photoCredits, { onCredits(credit) }, atStart = true)
            }
            val pack = pictures.packOf(reciter.id)
            if (pack != null && center != null) {
                val states by center.states.collectAsState()
                val state = states[pack.id]
                if (state == null) QuranText(PlayerRecitersText.loadingPhotographs, QuranTheme.typography.caption)
                else PackRow(
                    title = PlayerRecitersText.morePhotographs, line = surahLine(pack, state), mark = state.mark(pack), progress = state.fraction(pack),
                    action = state.actionWord(), onClick = { openPack = pack.id }, onAction = {
                        when (state) {
                            PackState.NotYet, PackState.Ready -> openPack = pack.id
                            PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> center.pause(pack.id)
                            is PackState.Paused, is PackState.Failed -> center.get(pack.id)
                        }
                    },
                )
            } else if (pack != null) QuranText(PlayerRecitersText.photographsUnavailable, QuranTheme.typography.caption)
        }
        if (center != null) PackSheetLayer(center, openPack, { openPack = null }, onUse = { openPack = null })
    }
}
