package com.example.quran.feature.reader.aids

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/**
 * Keeps the screen on while the reader is open and [enabled] (feature R13). The platform does the keeping: [setKeepScreenOn] is what the app
 * was given for it (a window flag on Android, the idle timer on iOS, nothing on the desktop). The screen is let go again as soon as the reader
 * is left, so a forgotten setting cannot keep the phone awake on every other page.
 */
@Composable
fun KeepScreenOnWhile(enabled: Boolean, setKeepScreenOn: (Boolean) -> Unit) {
    DisposableEffect(enabled) {
        setKeepScreenOn(enabled)
        onDispose { setKeepScreenOn(false) }
    }
}
