package com.example.quran.feature.prayer.call

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.example.quran.core.download.model.PackState
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.feature.prayer.call.CallPageWords.SoundDoorWords

/**
 * The words of the door to the sound of [prayer], as they are now: what the reader chose, what the phone allows, and whether the chosen recording is on the phone. The door
 * opens the adhan voices (`VoicesSheet`) with that prayer in front of the reader, so it is only drawn where that sheet can work: the call control then has the downloads and the phone's player.
 */
@Composable
fun soundDoorWords(call: CallControl, prayer: Prayer): SoundDoorWords {
    val center = checkNotNull(call.downloads) { "The door to the sound of a prayer needs the download centre" }
    val permissions by call.scheduler.permissions.collectAsState()
    val installed by center.states.collectAsState()
    val voices by produceState<List<AdhanVoice>?>(null) { value = AdhanVoices.load() }
    val kind = call.settings.kindOf(prayer)
    val voice = if (kind == CallKind.Adhan) voices?.let { list ->
        checkNotNull(list.firstOrNull { it.id == call.settings.voiceIds[prayer] }) { "Selected adhan voice ${call.settings.voiceIds[prayer]} is absent from the catalogue" }
    } else null
    return CallPageWords.soundDoor(prayer, kind, voice?.name, voice != null && installed[voice.pack.id] == PackState.Ready, permissions)
}
