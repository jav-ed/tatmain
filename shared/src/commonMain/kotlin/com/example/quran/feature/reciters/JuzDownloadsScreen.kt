package com.example.quran.feature.reciters

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.quran.core.audio.Reciter
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.loading.LoadingBanner
import com.example.quran.core.design.components.downloads.PackSheetLayer
import com.example.quran.core.design.components.downloads.TickWhenAPackArrives
import com.example.quran.core.design.components.downloads.fraction
import com.example.quran.core.design.components.downloads.mark
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.rows.PackRow
import com.example.quran.core.design.motion.rowMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.actionWord
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.kinds.JuzPacks
import com.example.quran.core.download.model.PackState

/** Reuses the reciter's list and shared consent/progress/removal sheets; only the grouping changes. */
@Composable
fun JuzDownloadsScreen(reciter: Reciter, center: DownloadCenter, onListen: (Int) -> Unit, onBack: () -> Unit) {
    val states by center.states.collectAsState()
    val packs = remember(center, reciter.id, states.size) { center.packs.filter { it.id.startsWith("${JuzPacks.ID_PREFIX}${reciter.id}:") } }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    TickWhenAPackArrives(center)
    Box {
        LazyPageScaffold(title = "Juz downloads", onBack = onBack) {
            item(key = "voice") { NameText(reciter.name, QuranTheme.typography.title) }
            item(key = "explanation") {
                QuranText("Choose a juz to keep offline. Recordings already on this phone are reused.", QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
            }
            if (packs.isEmpty()) item(key = "loading") { LoadingBanner(message = "Loading the recordings…", detail = "", progress = null) }
            items(packs, key = { it.id }) { pack ->
                val state = states.getValue(pack.id)
                Column(rowMotion()) {
                    PackRow(
                        title = pack.title, line = surahLine(pack, state), mark = state.mark(pack), progress = state.fraction(pack),
                        action = state.actionWord(),
                        onAction = { when (state) {
                            PackState.NotYet, PackState.Ready -> openId = pack.id
                            PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> center.pause(pack.id)
                            is PackState.Paused, is PackState.Failed -> center.get(pack.id)
                        } },
                        onClick = { openId = pack.id },
                    )
                    HairlineDivider()
                }
            }
        }
        PackSheetLayer(center, openId, onClose = { openId = null }, onUse = { onListen(JuzPacks.reciterAndJuz(it.id).second) })
    }
}
