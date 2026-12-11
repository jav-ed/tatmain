package com.example.quran.feature.prayer.call

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.download.model.PackState
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.AdhanVoices

/**
 * The line that opens the adhan voices, to hear them and then to choose them for the prayers, with how many are on this phone under its name. It stands right under the call to prayer, on the
 * prayer times page and on the page of the call, so a reader who wants to listen first finds it where the call is, with no prayer to choose before. The door under the next prayer opens the same
 * sheet with that prayer in front of the reader. It is only drawn where the sheet can work: the call control then has the downloads and the phone's player.
 */
@Composable
fun AdhanVoicesRow(call: CallControl, onOpen: () -> Unit) {
    val center = checkNotNull(call.downloads) { "The row of the adhan voices needs the download centre" }
    val states by center.states.collectAsState()
    val voices by produceState<List<AdhanVoice>?>(null) { value = AdhanVoices.load() }
    val line = voices?.let { list -> CallPageWords.voicesOnPhone(list.count { states[it.pack.id] == PackState.Ready }, list.size) } ?: CallPageWords.LOADING_RECORDINGS
    MenuRow(CallPageWords.VOICES_TITLE, line, onOpen, icon = LucideIcons.Volume2)
}
