package com.example.quran

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.PackState
import com.example.quran.feature.prayer.call.KeepCallsSet
import com.example.quran.viewmodel.AppViewModel

// The notices on the phone follow the choices. Only once they are read (the Ready branch of the app): before that the defaults have no place, and the notices that are set would be taken away for nothing.
@Composable
internal fun NoticesFollowChoices(viewModel: AppViewModel, platform: PlatformServices, downloads: DownloadCenter?) {
    val scheduler = platform.callScheduler ?: return
    val prayerSettings by viewModel.prayer.state.collectAsState()
    val callSettings by viewModel.call.state.collectAsState()
    val available = downloads?.states?.collectAsState()
    val selected = callSettings.voiceIds
    val voices by remember(available, selected) {
        derivedStateOf {
            selected.values.filter { available?.value?.get("adhan:$it") == PackState.Ready }.toSet()
        }
    }
    KeepCallsSet(prayerSettings, callSettings, scheduler, platform.zonedClock, voices)
}
