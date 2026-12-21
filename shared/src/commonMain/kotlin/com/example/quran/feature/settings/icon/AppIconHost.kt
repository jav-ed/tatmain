package com.example.quran.feature.settings.icon

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.sheets.FootAction
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.pickers.PreviewFrame
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.settings.AppIcon
import com.example.quran.core.settings.AppIcons
import com.example.quran.resources.Res
import com.example.quran.resources.app_icon_classic
import com.example.quran.resources.app_icon_drop
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun AppIconImage(icon: AppIcon, modifier: Modifier) {
    val image = when (icon) {
        AppIcon.WaterDrop -> Res.drawable.app_icon_drop
        AppIcon.Classic -> Res.drawable.app_icon_classic
    }
    Image(painterResource(image), contentDescription = null, modifier = modifier.clip(RoundedCornerShape(23)))
}

/** Keep an unconfirmed preview local. Only the phone's answer can change the Settings row. */
@Composable
internal fun AppIconHost(icons: AppIcons?, content: @Composable (AppIcon?, () -> Unit) -> Unit) {
    if (icons == null) {
        content(null) { error("App icon opened without a platform icon service") }
        return
    }
    val scope = rememberCoroutineScope()
    var current by remember(icons) { mutableStateOf(icons.current()) }
    var showing by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf<String?>(null) }
    val dismiss = { if (!busy) showing = false }
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = showing, onBackCompleted = dismiss)
    Box(Modifier.fillMaxSize()) {
        val behind = if (showing) Modifier.clearAndSetSemantics { } else Modifier
        Box(behind) {
            content(current) {
                current = icons.current()
                reason = null
                showing = true
            }
        }
        SheetHost(visible = showing, onDismiss = dismiss) {
            var choice by rememberSaveable(showing) { mutableStateOf(current.name) }
            val selected = AppIcon.valueOf(choice)
            val foot = when {
                busy -> FootAction.Blocked("Changing icon", "Please wait")
                selected == current -> FootAction.Ready("Done", dismiss, icon = LucideIcons.Check)
                else -> FootAction.Ready("Use ${selected.label}", {
                    if (!busy) {
                        busy = true
                        scope.launch {
                            try {
                                reason = icons.apply(selected)
                                current = icons.current()
                                if (reason == null) {
                                    check(current == selected) { "Requested $selected but the phone reports $current" }
                                    showing = false
                                }
                            } finally {
                                busy = false
                            }
                        }
                    }
                }, icon = LucideIcons.Check)
            }
            SheetSurface(foot = foot, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                val colors = QuranTheme.colors
                val type = QuranTheme.typography
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    QuranText("App icon", type.title, Modifier.weight(1f))
                    IconSymbolButton(LucideIcons.X, "Close", dismiss)
                }
                QuranText("Choose how Tatmain looks on your Home screen.", type.body, color = colors.textSecondary)
                Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    AppIcon.entries.forEach { icon ->
                        PreviewFrame(
                            icon.label, selected == icon,
                            { if (!busy) { choice = icon.name; reason = null } },
                            112.dp, colors.background, colors.divider, Modifier.weight(1f),
                        ) {
                            AppIconImage(icon, Modifier.align(Alignment.Center).size(72.dp))
                        }
                    }
                }
                reason?.let { QuranText(it, type.body) }
            }
        }
    }
}
