package com.example.quran.feature.prayer.call

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.icons.LucideIcons

/**
 * The line that opens the call to prayer, with the saved choices under its name. It stands under the six times
 * of the day, on the prayer times page and in the overview over the home, because that is where a reader looks for it: as the last row of a long page it was not found. The settings
 * page has the same entry with its permission status ([callRowLine]) beside the prayer times.
 */
@Composable
fun CallRow(call: CallControl, onOpen: () -> Unit) {
    // The permission action already stands beneath the next prayer on these two surfaces.
    MenuRow(CallPageWords.TITLE, CallPageWords.choices(call.settings), onOpen, icon = LucideIcons.Bell)
}

/** The Settings summary follows permission changes when returning from Android. */
@Composable
fun callRowLine(call: CallControl): String {
    val permissions by call.scheduler.permissions.collectAsState()
    return CallPageWords.rowLine(call.settings, permissions)
}
