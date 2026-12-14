package com.example.quran.feature.prayer.call

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.icons.LucideIcons

/**
 * The line that opens the call to prayer, with what is on under its name (Off, the prayers that are on, or that the phone must allow something first). It stands under the six times
 * of the day, on the prayer times page and in the overview over the home, because that is where a reader looks for it: as the last row of a long page it was not found. The settings
 * page has the same line with the same words ([callRowLine]) beside the prayer times.
 */
@Composable
fun CallRow(call: CallControl, onOpen: () -> Unit) {
    MenuRow(CallPageWords.TITLE, callRowLine(call), onOpen, icon = LucideIcons.Bell)
}

/** What the line of the call to prayer says now, wherever the line is drawn: it follows what the reader chose and what the phone allows. */
@Composable
fun callRowLine(call: CallControl): String {
    val permissions by call.scheduler.permissions.collectAsState()
    return CallPageWords.rowLine(call.settings, permissions)
}
