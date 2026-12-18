package com.example.quran.core.design.scene

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.example.quran.core.scene.Atmosphere
import com.example.quran.core.scene.AtmosphereSettings
import com.example.quran.core.scene.Scene
import com.example.quran.core.scene.SceneMovement

// Both editors put the full-size preview and the sheet in the same scope. A drag updates
// the renderer immediately, but only lifting the finger writes to the settings store.
internal val LocalAtmosphereDrag = compositionLocalOf<MutableState<AtmosphereSettings?>?> { null }

@Composable
internal fun AtmosphereEditor(content: @Composable () -> Unit) {
    val drag = remember { mutableStateOf<AtmosphereSettings?>(null) }
    CompositionLocalProvider(LocalAtmosphereDrag provides drag, content = content)
}

internal data class AtmosphereFrame(
    val layers: Set<Atmosphere>,
    val tuning: AtmosphereSettings,
    val animateLandscape: Boolean,
)

internal val LocalAtmosphere = compositionLocalOf<AtmosphereFrame?> { null }

// A scene may contain smaller scenes (the still cards in the sheet). Only the live
// surface takes the drag preview. The GL thread runs the two clocks independently.
@Composable
internal fun WithAtmosphere(scene: Scene, card: Boolean = false, content: @Composable () -> Unit) {
    val frame = if (card || scene.effects.isEmpty()) null else AtmosphereFrame(
        scene.effects, LocalAtmosphereDrag.current?.value ?: scene.tuning, scene.movement != SceneMovement.None,
    )
    CompositionLocalProvider(LocalAtmosphere provides frame, content = content)
}
