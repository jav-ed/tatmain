package com.example.quran.feature.prayer.call.voices

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.prayer.adhan.AdhanPlayer
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallSettings

/** App-owned protection remains in effect while another page is open; font and voice owners cannot overwrite each other. */
@Composable
fun ProtectAdhan(calls: CallSettings, saved: CallSettings, center: DownloadCenter?, player: AdhanPlayer?) {
    val audio = player?.state?.collectAsState()?.value
    LaunchedEffect(calls, saved, center, audio) {
        // A native failure may discover an external deletion before the queue has seen a receipt change.
        if (audio is AdhanPlayback.Failed) center?.recheck("adhan:${audio.voiceId}")
        val selected = listOf(calls, saved).flatMap { choice -> choice.voiceIds.filterKeys { choice.kindOf(it) == CallKind.Adhan }.values }.toSet()
        val playing = when (audio) {
            is AdhanPlayback.Loading -> audio.voiceId
            is AdhanPlayback.Playing -> audio.voiceId
            is AdhanPlayback.Paused -> audio.voiceId
            else -> null
        }
        center?.protect((selected + listOfNotNull(playing)).associate { "adhan:$it" to PrayerCallPageText.inUse }, owner = "adhan")
    }
}
