package com.example.quran.feature.calendar.month

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.calendar.HijriMonth
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerMonthText

/**
 * The month the grid shows between the names of the one before and the one after, which lead there; a swipe on the grid does the same. [previous] and [next] are null at the ends of the count.
 * A name of two words stands on two lines, so the longest three fit side by side at the normal text size. From a little above it the arrows stand alone and the month has the room between them:
 * beside "Jumada al-Akhirah" the names broke inside a word, and at twice the size nothing was left of the arrows.
 */
@Composable
internal fun MonthStrip(month: HijriMonth, previous: HijriMonth?, next: HijriMonth?, onMonth: (HijriMonth) -> Unit) {
    val named = LocalDensity.current.fontScale <= NAMES_UP_TO
    Row(Modifier.fillMaxWidth().heightIn(min = Spacing.touchTarget), verticalAlignment = Alignment.CenterVertically) {
        Neighbour(previous, PrayerMonthText.previous, atStart = true, named, onMonth, if (named) Modifier.weight(1f) else Modifier.width(Spacing.touchTarget))
        QuranText(month.name, QuranTheme.typography.barTitle, (if (named) Modifier else Modifier.weight(1f)).padding(horizontal = Spacing.xs).semantics { heading() }, textAlign = TextAlign.Center)
        Neighbour(next, PrayerMonthText.following, atStart = false, named, onMonth, if (named) Modifier.weight(1f) else Modifier.width(Spacing.touchTarget))
    }
}

@Composable
private fun Neighbour(month: HijriMonth?, description: String, atStart: Boolean, named: Boolean, onMonth: (HijriMonth) -> Unit, modifier: Modifier) {
    val colors = QuranTheme.colors
    val press = if (month == null) Modifier else Modifier.clickable(role = Role.Button) { onMonth(month) }.semantics { contentDescription = "$description, ${month.name}" }
    Row(
        modifier.heightIn(min = Spacing.touchTarget).clip(ControlStyle.compact).then(press),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs, if (atStart) Alignment.Start else Alignment.End),
    ) {
        if (month == null) return@Row
        if (atStart) LucideIcon(LucideIcons.ChevronLeft, colors.textSecondary, size = IconSize.small)
        if (named) QuranText(
            month.name.replace(' ', '\n'), QuranTheme.typography.caption, Modifier.clearAndSetSemantics { },
            color = colors.textSecondary, textAlign = if (atStart) TextAlign.Start else TextAlign.End,
        )
        if (!atStart) LucideIcon(LucideIcons.ChevronRight, colors.textSecondary, size = IconSize.small)
    }
}

private const val NAMES_UP_TO = 1.05f
