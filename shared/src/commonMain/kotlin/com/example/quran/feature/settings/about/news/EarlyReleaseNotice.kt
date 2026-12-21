package com.example.quran.feature.settings.about.news

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.sheets.FootAction
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.release.REPORT_BUG
import com.example.quran.feature.settings.about.credits.source.LinkText

// This describes the public app. It has no bearing on which GitHub releases we check.
internal const val EARLY_RELEASE = true

/** The same optional details open from reading preferences and Overview. */
@Composable
internal fun EarlyReleaseNotice(onFeedback: () -> Unit, content: @Composable (onOpenRelease: (() -> Unit)?) -> Unit) {
    if (!EARLY_RELEASE) {
        content(null)
        return
    }

    var open by rememberSaveable { mutableStateOf(false) }
    val dismiss = { open = false }
    Box(Modifier.fillMaxSize()) {
        Box(if (open) Modifier.clearAndSetSemantics { } else Modifier) {
            content { open = true }
        }
        NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = open, onBackCompleted = dismiss)
        SheetHost(visible = open, onDismiss = dismiss) {
            val action = FootAction.Ready("Close", dismiss, icon = LucideIcons.X, quiet = true)
            SheetSurface(foot = action) {
                val type = QuranTheme.typography
                ReleaseDawn()
                NoWidowText("Back up and restore", type.title, Modifier.semantics { heading() })
                NoWidowText("On Android 8 and later, open Back up and restore in Settings to save a protected file. You can choose what to bring to another phone.", type.body)
                NoWidowText("We welcome your ideas for Tatmain, too.", type.body)
                NoWidowText("JazakAllahu khairan for helping us improve Tatmain.", type.compactEntry, color = QuranTheme.colors.ornamentText)
                PrimaryButton("Open Feedback", {
                    dismiss()
                    onFeedback()
                }, Modifier.fillMaxWidth(), icon = LucideIcons.Mail)
                LinkText(REPORT_BUG, label = BUG_LABEL)
                NoWidowText(PUBLIC_REPORTS, type.caption, color = QuranTheme.colors.textSecondary)
            }
        }
    }
}
