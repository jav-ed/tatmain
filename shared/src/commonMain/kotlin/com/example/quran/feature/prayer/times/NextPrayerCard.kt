package com.example.quran.feature.prayer.times

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.cards.DeepCardSurface
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranColors
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.feature.prayer.call.CallPageWords.SoundDoorWords

/**
 * The next prayer as one object of the page: its name, its time and the time left, the arc of the day under them and, where the phone can make a call, the door to the sound of
 * that prayer's call at its foot ([door]; it opens the sheet of the sounds). It is the one deep card of the page ([DeepCardSurface]); on a day of Ramadan the card of the fast is
 * that, so the same group stands on the paper of the page ([deep] false), in the colors the page's own hero has. Project_Manag/Docs/Design/Navigation/prayer_Page.md.
 */
@Composable
fun NextPrayerCard(outlook: PrayerOutlook.Ready, use24Hours: Boolean, deep: Boolean, door: SoundDoorWords?, onOpenDoor: () -> Unit) {
    val colors = QuranTheme.colors
    val ink = if (deep) CardInk.onDeepCard(colors) else CardInk.onPaper(colors)
    val content: @Composable ColumnScope.() -> Unit = {
        NextPrayerFace(outlook, use24Hours, ink.look)
        DayArc(remember(outlook) { SunArcMarks.of(outlook) }, ink.line, ink.hole, ink.next, Modifier.padding(top = Spacing.m), cropTop = ARC_CROP_TOP)
        if (door != null) {
            HairlineDivider(Modifier.padding(top = Spacing.s), ink.rule)
            DoorRow(door, ink, onOpenDoor)
        }
    }
    if (deep) {
        DeepCardSurface(Modifier.fillMaxWidth().clip(RoundedCornerShape(CARD_RADIUS))) {
            // The thin gold frame of the card runs 8 dp inside its edge, so the door at the foot needs no more room than that under it.
            Column(Modifier.fillMaxWidth().padding(start = Spacing.xl, top = Spacing.xl, end = Spacing.xl, bottom = if (door != null) Spacing.s else Spacing.xl), content = content)
        }
    } else {
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

// The row at the foot of the group: an icon, the title of the door and, under it, what is chosen with the one word that says what a tap does at the end of that line. The whole row is the target.
// The title keeps the whole width of its line: with the word beside the title, "Sound for Maghrib" broke in two on a 360 dp phone. At the larger text sizes the word stands under the state:
// beside it the state left a third of the width, and "Maghrib" broke inside its letters.
@Composable
private fun DoorRow(door: SoundDoorWords, ink: CardInk, onOpen: () -> Unit) {
    val typography = QuranTheme.typography
    val large = isLargeText()
    val action: @Composable () -> Unit = { QuranText(door.action, typography.label.copy(fontWeight = FontWeight.SemiBold), color = ink.action) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = DOOR_HEIGHT).clickable(role = Role.Button, onClick = onOpen),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        LucideIcon(LucideIcons.Volume2, ink.action, size = 22.dp)
        // A state that wraps (the phone's permission is the long one) makes the row taller, and the words then keep their room from the line above and from the frame of the card.
        Column(Modifier.weight(1f).padding(vertical = Spacing.s)) {
            QuranText(door.title, typography.body.copy(fontWeight = FontWeight.SemiBold), color = ink.title)
            if (large) {
                QuranText(door.state, typography.caption, color = ink.look.quiet)
                action()
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    QuranText(door.state, typography.caption, color = ink.look.quiet, modifier = Modifier.weight(1f))
                    action()
                }
            }
        }
    }
}

/** What the group is drawn in: the face (name, time, time left), the arc, the line above the door and the door's own colors. */
private class CardInk(val look: HeroLook, val line: Color, val hole: Color, val next: Color, val rule: Color, val title: Color, val action: Color) {
    companion object {
        // On the deep card the words are the card's own: the gold for the name and the door, the cream for the time. The next prayer's dot is the cream, so it stands out from the gold line.
        fun onDeepCard(c: QuranColors) = CardInk(
            HeroLook(name = c.heroOrnament, time = c.onHero, quiet = c.heroQuiet, tight = true),
            line = c.heroOrnament, hole = c.heroDeep, next = c.onHero, rule = c.heroOrnament.copy(alpha = RULE_ALPHA), title = c.onHero, action = c.heroOrnament,
        )

        fun onPaper(c: QuranColors) = CardInk(
            HeroLook(name = c.textSecondary, time = c.accent, quiet = c.textSecondary, tight = true),
            line = c.ornament, hole = c.background, next = c.accent, rule = c.divider, title = c.text, action = c.accent,
        )
    }
}

// The same radius as the other deep cards of the app.
private val CARD_RADIUS = 20.dp
private val DOOR_HEIGHT = 56.dp

// Board units cut off the empty top of the arc, so that its apex stands close under the time left and not a hand's width below it.
private const val ARC_CROP_TOP = 24f
private const val RULE_ALPHA = 0.35f
