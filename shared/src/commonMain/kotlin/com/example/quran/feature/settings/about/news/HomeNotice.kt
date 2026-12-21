package com.example.quran.feature.settings.about.news

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.release.releasePage
import com.example.quran.feature.settings.about.credits.source.LinkText
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.theme.QuranTheme

/** Ask only on an idle home screen, never during reading, playback or first setup. */
@Composable
fun BoxScope.HomeNotice(
    eligible: Boolean,
    latest: suspend () -> String?,
    markShown: suspend (String) -> Unit,
    claim: suspend () -> Boolean,
    onOpen: () -> Unit,
) {
    var version by rememberSaveable { mutableStateOf<String?>(null) }
    var visible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(eligible) {
        if (!eligible || visible) return@LaunchedEffect
        val available = latest()
        version = available
        visible = available != null || claim()
    }
    val shown = visible && eligible
    LaunchedEffect(shown, version) {
        if (shown) version?.let { markShown(it) }
    }
    val close = { visible = false }
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = shown, onBackCompleted = close)
    SheetHost(visible = shown, onDismiss = close) {
        SheetSurface {
            val update = version
            if (update != null) {
                NoWidowText(updateReady(update), QuranTheme.typography.entry)
                LinkText(releasePage(update), label = UPDATE_LINK)
            } else {
                NoWidowText("How has Tatmain been for you?", QuranTheme.typography.entry)
                NoWidowText("We would love to hear what helped and what was difficult.", QuranTheme.typography.body)
                PrimaryButton("Share feedback", { close(); onOpen() }, Modifier.fillMaxWidth())
            }
            TextButton("Not now", close)
        }
    }
}
