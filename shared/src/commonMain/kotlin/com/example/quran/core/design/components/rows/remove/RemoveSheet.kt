package com.example.quran.core.design.components.rows.remove

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.pages.SheetHost
import com.example.quran.core.design.components.pages.SheetSurface
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.feedback.rememberTicks
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * What a held row offers: [what] names the place on the sheet ("Al-Baqara · ayah 34"), [action] is the word of the button (Delete, Remove) and [onConfirm] takes it away.
 * With a [question] ("Delete this note?") the sheet opens on it at once, with the word and "Keep": a thing the reader wrote is never lost without it. Without one (a place the reader gathered,
 * which a hold saves again) the sheet is the small menu: the word and "Close", and the word takes it away.
 */
class RemoveAsk(val what: String, val action: String, val question: String?, val onConfirm: () -> Unit)

/**
 * The sheet of a held row (2026-12-11). Hosted like the other sheets of the app, inside the [androidx.compose.foundation.layout.Box] that fills the screen. [asked] is null while nothing is
 * asked; the sheet keeps its last content while it slides away. It closes behind every choice.
 */
@Composable
fun BoxScope.RemoveSheet(asked: RemoveAsk?, onClose: () -> Unit) {
    val last = remember { arrayOfNulls<RemoveAsk>(1) }
    if (asked != null) last[0] = asked
    val ticks = rememberTicks()
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = asked != null, onBackCompleted = onClose)
    SheetHost(visible = asked != null, onDismiss = onClose) {
        SheetSurface(verticalArrangement = Arrangement.Top, horizontalAlignment = Alignment.Start) {
            val ask = last[0] ?: return@SheetSurface
            val full = Modifier.fillMaxWidth()
            val confirm = {
                ticks.removed()
                onClose()
                ask.onConfirm()
            }
            QuranText(ask.what, QuranTheme.typography.entry, modifier = Modifier.padding(bottom = Spacing.s))
            if (ask.question != null) {
                QuranText(ask.question, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary, modifier = Modifier.padding(bottom = Spacing.m))
                PrimaryButton(ask.action, confirm, full, icon = LucideIcons.Trash)
                HairlineDivider()
                TextButton("Keep", onClose, Modifier.padding(top = Spacing.s))
            } else {
                PrimaryButton(ask.action, confirm, full, icon = LucideIcons.Trash, quiet = true)
                HairlineDivider()
                TextButton("Close", onClose, Modifier.padding(top = Spacing.s))
            }
        }
    }
}
