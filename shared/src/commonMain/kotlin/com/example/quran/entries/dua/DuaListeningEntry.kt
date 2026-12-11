package com.example.quran.entries.dua

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.NavKey
import com.example.quran.core.audio.SecondPlayer
import com.example.quran.core.audio.SecondState
import com.example.quran.core.audio.SurahLookup
import com.example.quran.core.audio.SurahSummary
import com.example.quran.entries.ScreenWiring
import com.example.quran.feature.dua.DuaHearing
import com.example.quran.feature.dua.DuaListening
import com.example.quran.navigation.DuaDetailPage
import com.example.quran.navigation.RecitersPage

/**
 * What the page of a dua knows about hearing it, made from the second player of the platform and the voice the reader chose (the page never imports the player), or null for a build with no second player,
 * whose page then offers no Listen.
 */
@Composable
internal fun duaListeningOf(wiring: ScreenWiring): DuaListening? {
    val second = wiring.platform.secondPlayer ?: return null
    val heard by second.state.collectAsState()
    val reciter = wiring.state.settings.reciter
    val metadata = wiring.state.metadata
    val surahs = SurahLookup { number -> metadata.surah(number).let { SurahSummary(it.transliteratedName, it.ayahCount) } }
    return DuaListening(
        hearing = heard.asHearing(),
        startsAtAyah = reciter::startsAtAyah,
        onListen = { passages, from, andOn -> second.listen(reciter, passages, from, andOn, surahs) },
        onPause = second::pause,
        onResume = second::resume,
        onStop = second::stop,
        onChooseReciter = { wiring.open(RecitersPage) },
    )
}

private fun SecondState.asHearing(): DuaHearing = when (this) {
    SecondState.Silent -> DuaHearing.Silent
    is SecondState.Preparing -> DuaHearing.Starting(item, retry?.words)
    is SecondState.Hearing -> DuaHearing.Hearing(item, ayah.ayah, isPlaying)
    is SecondState.Problem -> DuaHearing.Problem(item, message)
}

/**
 * A passage of a dua is heard only while the page of a dua is the page on top: when the reader goes anywhere else (the reader, the topic, another feature) it ends, and the recitation that waited for it goes on.
 * It is the top of the back stack that decides and not the page leaving the composition, because a turn of the phone also takes the page out of the composition and must not end the sound.
 */
@Composable
internal fun SecondPlayerStaysOnTheDuaPage(second: SecondPlayer?, top: NavKey?) {
    if (second == null) return
    LaunchedEffect(top) { if (top !is DuaDetailPage) second.stop() }
}
