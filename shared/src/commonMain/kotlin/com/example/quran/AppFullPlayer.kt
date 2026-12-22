package com.example.quran

import com.example.quran.feature.reader.aids.KeepScreenOnWhile
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.quran.core.app.AppState
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.design.backdrop.scene.LocalPageScenes
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.entries.ScreenWiring
import com.example.quran.entries.home.WithPageScene
import com.example.quran.entries.player.FullAyah
import com.example.quran.feature.player.full.FullPlayer
import com.example.quran.feature.player.transport

/**
 * The full view for listening over everything, while [PlayerSheetState.fullScreen] is on. It stays through the short wait between two surahs and gives way when the recitation ends or fails (the player bar
 * says why) and while a call to prayer takes the window ([callShown]).
 */
@Composable
internal fun AppFullPlayer(sheet: PlayerSheetState, playerState: PlayerState, state: AppState.Ready, player: PlaybackController, wiring: ScreenWiring, callShown: Boolean, inReader: Boolean) {
    var last by remember { mutableStateOf<PlayerState.Playing?>(null) }
    if (playerState is PlayerState.Playing) last = playerState
    val listening = playerState is PlayerState.Playing || playerState is PlayerState.Preparing
    LaunchedEffect(listening, callShown) { if (!listening || callShown) sheet.fullScreen = false }
    AnimatedVisibility(sheet.fullScreen && listening && !callShown, enter = fadeIn(motionSpec()), exit = fadeOut(motionSpec())) {
        val playing = last ?: return@AnimatedVisibility
        // The reader under it keeps the screen on by itself.
        if (!inReader) KeepScreenOnWhile(state.settings.keepScreenOn, wiring.platform.keepScreenOn)
        val word = player.word.collectAsState()
        val lit = remember(word) { { word.value } }
        wiring.WithPageScene {
            FullPlayer(
                state = playing,
                surahName = state.metadata.surah(playing.ayah.surah).transliteratedName,
                actions = player.transport(playing),
                // The lake where the reader reads over it, the scene of the Home everywhere else.
                page = LocalPageScenes.current.let { it.of(state.settings.background) ?: it.home },
                word = lit,
                // The words are drawn here, where the player and the reader meet: the features never import each other.
                ayah = { ayah, onArabicHeight -> FullAyah(state, ayah, lit, onArabicHeight) },
                onClose = { sheet.fullScreen = false },
            )
        }
    }
}
