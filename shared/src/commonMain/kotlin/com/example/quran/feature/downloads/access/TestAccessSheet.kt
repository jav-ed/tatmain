package com.example.quran.feature.downloads.access

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.downloads.DownloadSheetHeader
import com.example.quran.core.design.components.fields.ValueField
import com.example.quran.core.design.components.pages.SheetHost
import com.example.quran.core.design.components.pages.SheetSurface
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.access.TestAccess

/**
 * Where the tester types the password of the hosted files (Quran_Resources: Decisions/object_Access.md). It is typed once, kept on this phone only and sent to our own server only; the sheet says so
 * in one plain sentence, since the tester should know where a password goes. What was typed lives in memory only: it is not in the saved state of the screen, and it is gone when the sheet closes.
 * "Forget it" takes the saved password off the phone.
 */
@Composable
internal fun BoxScope.TestAccessSheet(access: TestAccess, visible: Boolean, onClose: () -> Unit) {
    val colors = QuranTheme.colors
    val saved by access.isSaved.collectAsState()
    var typed by remember { mutableStateOf("") }
    // A closed sheet keeps nothing of what was typed.
    LaunchedEffect(visible) { if (!visible) typed = "" }
    val save = { access.save(typed); typed = ""; onClose() }
    SheetHost(visible = visible, onDismiss = onClose) {
        // The reader types here, so the sheet rises above the keyboard: found on the emulator, where the keyboard covered the field and Save (2026-10-30).
        SheetSurface(verticalArrangement = Arrangement.spacedBy(Spacing.m), avoidKeyboard = true) {
            DownloadSheetHeader("Test access", "Only in test builds", onClose)
            NoWidowText("This test build downloads from a server that asks for a password. Type it once. It stays on this phone and goes only to that server.", QuranTheme.typography.body.copy(textDirection = TextDirection.ContentOrLtr))
            if (saved) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    LucideIcon(LucideIcons.Check, colors.accent, size = IconSize.regular)
                    QuranText("Saved on this phone", QuranTheme.typography.label, color = colors.accent)
                }
            }
            ValueField(
                label = if (saved) "New password" else "Password",
                value = typed,
                onValueChange = { typed = it },
                hint = if (saved) "Only to replace it" else "The password you were given",
                secret = true,
                imeAction = ImeAction.Done,
                onDone = { if (typed.isNotBlank()) save() },
            )
            PrimaryButton("Save", save, Modifier.fillMaxWidth(), enabled = typed.isNotBlank())
            val centre = Modifier.align(Alignment.CenterHorizontally)
            if (saved) TextButton("Forget it", { access.forget(); typed = ""; onClose() }, centre) else TextButton("Not now", onClose, centre)
        }
    }
}
