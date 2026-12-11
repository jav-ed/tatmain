package com.example.quran.feature.prayer.times

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.cards.DeepCardSurface
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.feature.prayer.PrayerWords

/**
 * What the prayer times page and the month page show until the reader has chosen a place and a method: the deep card of the page with the arc of a day drawn on it (five empty dots, no
 * time, so it can be read as what the page will become and never as a time), and under it the two choices the page needs as rows, each showing what is chosen or "Not chosen yet". A row
 * opens the page of its choice. Nothing else is shown, because no time can be calculated yet.
 */
@Composable
fun PrayerSetup(settings: PrayerSettings, needsPlace: Boolean, needsMethod: Boolean, onOpenPlace: () -> Unit, onOpenMethod: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        DeepCardSurface(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))) {
            Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.xl, vertical = Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                DayArc(SunArcMarks.typicalDay(), line = colors.heroOrnament, hole = colors.heroDeep, accent = colors.heroOrnament)
                QuranText(PrayerWords.setupTitle(needsPlace, needsMethod), typography.title, color = colors.onHero, modifier = Modifier.semantics { heading() })
            }
        }
        Column {
            MenuRow("Place", settings.place?.title ?: NOT_CHOSEN, onOpenPlace, icon = LucideIcons.MapPin)
            HairlineDivider()
            MenuRow("Calculation method", settings.method?.displayName ?: NOT_CHOSEN, onOpenMethod, icon = LucideIcons.SlidersHorizontal)
        }
        QuranText(PrayerWords.setupNote(needsPlace, needsMethod), typography.caption, color = colors.textSecondary)
    }
}

// The words the page of the choices uses too, for a choice that is not made.
private const val NOT_CHOSEN = "Not chosen yet"
