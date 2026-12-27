package com.example.quran.feature.prayer.call.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerCallPermissionsText
import com.example.quran.feature.prayer.call.CallControl

/** Both views of the next prayer lead to the same setup page. Only setup requests access. */
@Composable
internal fun CallPermissionNotice(call: CallControl?, onReview: () -> Unit) {
    if (call == null) return
    val permissions by call.scheduler.permissions.collectAsState()
    val issue = call.settings.deliveryIssue(permissions) ?: return
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    val stack = isLargeText()
    val review: @Composable () -> Unit = { QuranText(PrayerCallPermissionsText.review, type.label, color = colors.accent) }
    Row(Modifier.fillMaxWidth().clip(ControlStyle.card).background(colors.surface)
        .clickable(role = Role.Button, onClickLabel = PrayerCallPermissionsText.reviewSpoken, onClick = onReview)
        .padding(Spacing.m), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        LucideIcon(issue.icon, colors.ornamentText, size = IconSize.action)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(issue.title, type.body.copy(fontWeight = FontWeight.SemiBold))
            QuranText(issue.summary, type.caption, color = colors.textSecondary)
            if (stack) review()
        }
        if (!stack) review()
    }
}
