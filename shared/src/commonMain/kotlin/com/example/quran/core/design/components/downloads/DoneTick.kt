package com.example.quran.core.design.components.downloads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.example.quran.core.design.feedback.rememberTicks
import com.example.quran.core.download.install.DownloadCenter

/**
 * Gives the light tick for a download that is done while the reader is on this page. A pack that was already on the phone gives none, and
 * nor does one that finishes while the reader is somewhere else.
 */
@Composable
internal fun TickWhenAPackArrives(center: DownloadCenter) {
    val ticks = rememberTicks()
    LaunchedEffect(center) { center.arrived.collect { ticks.done() } }
}
