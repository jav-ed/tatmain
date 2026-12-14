package com.example.quran.feature.settings.about.news

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import com.example.quran.core.design.components.controls.PillButton
import com.example.quran.core.design.components.pages.FootAction
import com.example.quran.core.design.components.pages.SheetHost
import com.example.quran.core.design.components.pages.SheetSurface
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.release.REPORT_BUG
import com.example.quran.feature.settings.about.credits.source.LinkText

// This describes the public app. It has no bearing on which GitHub releases we check.
internal const val EARLY_RELEASE = true

/** Welcome already runs once per installation. All features can reopen the same sheet at any time. */
@Composable
internal fun EarlyReleaseNotice(
    initiallyOpen: Boolean,
    content: @Composable (badge: @Composable () -> Unit) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(initiallyOpen && EARLY_RELEASE) }
    val dismiss = { open = false }
    Box(Modifier.fillMaxSize()) {
        Box(if (open) Modifier.clearAndSetSemantics { } else Modifier) {
            content {
                if (EARLY_RELEASE) {
                    PillButton({ open = true }, onClickLabel = "About this early release") {
                        QuranText("Early release", QuranTheme.typography.label, color = QuranTheme.colors.accent)
                    }
                }
            }
        }
        NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = open, onBackCompleted = dismiss)
        SheetHost(visible = open, onDismiss = dismiss) {
            SheetSurface(foot = FootAction.Ready("Continue", dismiss)) {
                val type = QuranTheme.typography
                ReleaseDawn()
                NoWidowText("Tatmain’s first public release", type.title, Modifier.semantics { heading() })
                NoWidowText("We’re still refining the layout, and you may come across bugs. If anything breaks or feels confusing, please tell us.", type.body)
                NoWidowText("You can report a bug or suggest a change anytime under All features → Feedback.", type.body)
                NoWidowText("JazakAllahu khairan for helping us improve Tatmain.", type.body)
                NoWidowText(PUBLIC_REPORTS, type.caption, color = QuranTheme.colors.textSecondary)
                LinkText(REPORT_BUG, label = BUG_LABEL)
            }
        }
    }
}
