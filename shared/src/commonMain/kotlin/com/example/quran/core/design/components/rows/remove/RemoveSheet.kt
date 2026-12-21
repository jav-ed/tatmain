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
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.feedback.rememberTicks
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The action on a held row. A question calls for a dialog before the reader loses something they wrote.
 * Without a question the sheet offers an action the reader can reverse.
 */
class RemoveAsk(val what: String, val action: String, val question: String?, val onConfirm: () -> Unit)

/**
 * The sheet of a held row (2026-12-11). Hosted like the other sheets of the app, inside the [androidx.compose.foundation.layout.Box] that fills the screen. [asked] is null while nothing is
 * asked; the sheet keeps its last content while it slides away. It closes behind every choice.
 */
@Composable
fun BoxScope.RemoveSheet(asked: RemoveAsk?, onClose: () -> Unit) {
    require(asked?.question == null) { "A question must use RemovalHost so it cannot bypass confirmation" }
    val last = remember { arrayOfNulls<RemoveAsk>(1) }
    if (asked != null) last[0] = asked
    val ticks = rememberTicks()
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = asked != null, onBackCompleted = onClose)
    SheetHost(visible = asked != null, onDismiss = onClose) {
        SheetSurface(verticalArrangement = Arrangement.Top, horizontalAlignment = Alignment.Start) {
            val ask = last[0] ?: return@SheetSurface
            val full = Modifier.fillMaxWidth()
            QuranText(ask.what, QuranTheme.typography.entry, modifier = Modifier.padding(bottom = Spacing.s))
            PrimaryButton(ask.action, {
                if (asked != null) {
                    ticks.removed()
                    onClose()
                    ask.onConfirm()
                }
            }, full, icon = LucideIcons.Trash, quiet = true)
            HairlineDivider()
            TextButton("Close", onClose, Modifier.padding(top = Spacing.s))
        }
    }
}
