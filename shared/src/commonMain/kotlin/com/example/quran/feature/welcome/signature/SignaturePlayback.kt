package com.example.quran.feature.welcome.signature

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.signature.SIGNATURE_SECONDS
import com.example.quran.core.design.signature.WelcomeScene

/** Preserve the pose on return from a picker. A new scene starts its own seven-second run. */
@Composable
internal fun rememberSignaturePlayback(scene: WelcomeScene, visible: Boolean): SignaturePlayback {
    val reduced = LocalSystemReducesMotion.current
    val time = rememberSaveable(scene) { mutableFloatStateOf(0f) }
    val paused = rememberSaveable(scene) { mutableStateOf(false) }
    val playback = remember(time, paused, reduced) { SignaturePlayback(time, paused, reduced) }
    LaunchedEffect(playback, visible, playback.paused, playback.finished) {
        if (reduced) time.floatValue = SIGNATURE_SECONDS
        if (!visible || playback.finished || playback.paused) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (time.floatValue < SIGNATURE_SECONDS) {
            val now = withFrameNanos { it }
            val delta = now - last
            // Cap illustration updates near 30 fps. A hidden app should not skip the rest of the scene.
            if (delta < 32_000_000L) continue
            last = now
            time.floatValue = (time.floatValue + delta.coerceAtMost(100_000_000L) / 1_000_000_000f).coerceAtMost(SIGNATURE_SECONDS)
        }
    }
    return playback
}

internal class SignaturePlayback(
    private val time: MutableFloatState,
    private val stopped: MutableState<Boolean>,
    val reduced: Boolean,
) {
    val paused get() = stopped.value
    val finished by derivedStateOf { time.floatValue >= SIGNATURE_SECONDS }
    fun seconds() = if (reduced) SIGNATURE_SECONDS else time.floatValue
    fun toggle() {
        if (finished) replay() else stopped.value = !paused
    }
    fun replay() {
        time.floatValue = 0f
        stopped.value = false
    }
}
