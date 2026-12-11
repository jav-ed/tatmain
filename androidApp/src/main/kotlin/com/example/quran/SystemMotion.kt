package com.example.quran

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Whether the phone asks for less motion (feature Q13): the accessibility setting that removes animations (it sets the
 * animator duration scale to zero). Follows it while the app is on screen, so switching it on in the quick settings stills a
 * moving background at once. The battery saver is not read: it does not remove the animations of the app (owner, 2026-11-04).
 */
@Composable
fun rememberSystemReducesMotion(): Boolean {
    val context = LocalContext.current
    var reduces by remember { mutableStateOf(readReducesMotion(context)) }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduces = readReducesMotion(context)
            }
        }
        context.contentResolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        // Whatever changed between reading the value and registering the listener is read again.
        reduces = readReducesMotion(context)
        onDispose {
            context.contentResolver.unregisterContentObserver(observer)
        }
    }
    return reduces
}

// No animator scale saved means the normal speed, 1.
private fun readReducesMotion(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
