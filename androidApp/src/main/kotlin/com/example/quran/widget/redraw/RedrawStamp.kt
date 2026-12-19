package com.example.quran.widget.redraw

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.currentState

// Written by WidgetRedraw before each update of a widget.
internal val REDRAW_STAMP = longPreferencesKey("redraw_stamp")

/**
 * What a widget shows, read again on each redraw. A Glance session stays open for a while after it drew, and an update in that time recomposes without calling
 * provideGlance again: the stamp WidgetRedraw writes before each update is what makes the open session [load] the reader's choices again.
 */
@Composable
internal fun <T> rememberRedrawn(first: T, load: suspend () -> T): T {
    val stamp = currentState(REDRAW_STAMP)
    val firstStamp = remember { stamp }
    var value by remember { mutableStateOf(first) }
    LaunchedEffect(stamp) {
        if (stamp == firstStamp) return@LaunchedEffect
        value = load()
    }
    return value
}
