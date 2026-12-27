package com.example.quran.feature.settings.about.credits.source

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.credits.sections.AYAH_TIMES_CREDIT
import com.example.quran.core.credits.CreditEntry
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SettingsAboutThanksText

/**
 * A web address in the accent color with the arrow that says it leaves the app. Tapping it opens `https://[address]` in the browser of the device.
 * [label] is what is read when it is not the address itself (the name of a licence, say). The row is as tall as a finger needs, the text alone is not.
 */
@Composable
fun LinkText(address: String, modifier: Modifier = Modifier, label: String = address) {
    val uriHandler = LocalUriHandler.current
    val color = QuranTheme.colors.accent
    Row(
        modifier = modifier
            .heightIn(min = Spacing.touchTarget)
            .clickable(role = Role.Button) { uriHandler.openUri(webAddress(address)) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        // Reserve the external-link mark even if the name wraps.
        QuranText(label, QuranTheme.typography.label.copy(textDecoration = TextDecoration.Underline), Modifier.weight(1f, fill = false), color = color)
        LucideIcon(LucideIcons.ExternalLink, color, size = IconSize.small)
    }
}

/** Keep the exact destination inspectable and selectable without opening a browser. */
@Composable
internal fun InspectableLink(address: String, label: String) {
    var expanded by rememberSaveable(address) { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
        LinkText(address, label = label)
        TextButton(
            if (expanded) SettingsAboutThanksText.hideAddress else SettingsAboutThanksText.showAddress,
            { expanded = !expanded },
            Modifier.heightIn(min = Spacing.touchTarget),
            atStart = true,
        )
    }
    if (expanded) {
        SelectionContainer {
            QuranText(webAddress(address), QuranTheme.typography.caption.copy(textDirection = TextDirection.Ltr), color = QuranTheme.colors.textSecondary)
        }
    }
}

private fun webAddress(address: String) = "https://$address"

/** The attribution and the destination belong to the credit record. Only the visible link of an address too long to read is shortened, on every page that shows the credit. */
internal fun linkLabelOf(entry: CreditEntry): String? = if (entry.id == AYAH_TIMES_CREDIT) SettingsAboutThanksText.readLicence else null
