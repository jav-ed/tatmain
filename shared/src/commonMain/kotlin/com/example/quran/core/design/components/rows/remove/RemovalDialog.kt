package com.example.quran.core.design.components.rows.remove

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreInterceptKeyBeforeSoftKeyboard
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.composeunstyled.DialogHost
import com.composeunstyled.DialogPanel
import com.composeunstyled.Scrim
import com.composeunstyled.UnstyledDialog
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.controls.RemovalQuestion
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/** The host keeps keyboard focus inside the question and returns focus to the page on dismissal. */
@Composable
fun RemovalHost(asked: RemoveAsk?, onClose: () -> Unit, content: @Composable () -> Unit) {
    val question = asked?.question
    val lastDialog = remember { arrayOfNulls<RemoveAsk>(1) }
    if (question != null) lastDialog[0] = asked
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = question != null, onBackCompleted = onClose)
    // Handle Escape before an input method can consume it. Back still follows app navigation.
    DialogHost(Modifier.fillMaxSize().onPreInterceptKeyBeforeSoftKeyboard { event ->
        if (question == null || event.key != Key.Escape) return@onPreInterceptKeyBeforeSoftKeyboard false
        if (event.type == KeyEventType.KeyDown) onClose()
        true
    }) {
        Box(Modifier.fillMaxSize().semantics { if (question != null) hideFromAccessibility() }) {
            content()
            RemoveSheet(asked?.takeIf { it.question == null }, onClose)
        }
        val colors = QuranTheme.colors
        val enter = fadeIn(motionSpec(Motion.QUICK_MILLIS))
        val exit = fadeOut(motionSpec(Motion.QUICK_MILLIS))
        UnstyledDialog(
            visible = question != null,
            onDismissRequest = onClose,
            overlay = { Scrim(scrimColor = colors.scrim, enter = enter, exit = exit) },
        ) {
            Box(Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.xl), contentAlignment = Alignment.Center) {
                val shape = RoundedCornerShape(24.dp)
                DialogPanel(
                    paneTitle = question,
                    enter = enter + scaleIn(motionSpec(), initialScale = 0.96f),
                    exit = exit + scaleOut(motionSpec(Motion.QUICK_MILLIS), targetScale = 0.98f),
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth()
                        .clip(shape).background(colors.surface).border(HAIRLINE, colors.divider, shape)
                        .semantics { dismiss { onClose(); true } }
                        .verticalScroll(rememberScrollState()).padding(horizontal = Spacing.xl, vertical = Spacing.l),
                ) {
                    // Preserve the panel's height and words until the exit transition finishes.
                    val shown = lastDialog[0] ?: return@DialogPanel
                    val title = checkNotNull(shown.question) { "A removal dialog needs a question for the action ${shown.action}" }
                    RemovalQuestion(title, shown.action, onClose, {
                        if (asked === shown) {
                            onClose()
                            shown.onConfirm()
                        }
                    }, subject = shown.what)
                }
            }
        }
    }
}
