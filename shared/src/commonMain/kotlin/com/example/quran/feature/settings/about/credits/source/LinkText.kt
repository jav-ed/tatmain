package com.example.quran.feature.settings.about.credits.source

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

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
            .heightIn(min = Spacing.compactTarget)
            .clickable(role = Role.Button) { uriHandler.openUri("https://$address") },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        QuranText(label, QuranTheme.typography.label.copy(textDecoration = TextDecoration.Underline), color = color)
        LucideIcon(LucideIcons.ExternalLink, color, size = IconSize.small)
    }
}

/** The smallest height a thing to tap has in this app: the 44 dp the buttons keep. */
