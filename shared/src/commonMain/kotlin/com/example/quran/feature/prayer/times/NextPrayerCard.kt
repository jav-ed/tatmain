package com.example.quran.feature.prayer.times

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.scene.window.SceneBand
import com.example.quran.core.design.scene.window.SceneView
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerTimesText
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.feature.prayer.call.CallPageWords.SoundDoorWords

/**
 * The next prayer as the one object of the page that is about time: a window on the hour ([window], the sky and land of the home's picture as they stand now) with its name, its time and the time left
 * in the ink of that sky, and the day as a line under them ([DayLine]). Where the phone can make a call, the door to the sound of that prayer's call stands under the window on the paper ([door]; it opens
 * the sheet of the sounds). On a day of Ramadan the card of the fast stands above it. Project_Manag/Docs/Design/Navigation/prayer_Page.md.
 */
@Composable
fun NextPrayerCard(outlook: PrayerOutlook.Ready, use24Hours: Boolean, window: SceneView, door: SoundDoorWords?, onOpenDoor: () -> Unit, notice: @Composable () -> Unit = {}) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        SceneBand(window, sides = 0.dp, top = 0.dp, land = LAND, modifier = Modifier.clip(ControlStyle.featureCard), intoPaper = false) { ink ->
            Column(Modifier.fillMaxWidth().padding(start = Spacing.xl, top = Spacing.xl, end = Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                if (outlook.next != null) QuranText(PrayerTimesText.next, QuranTheme.typography.label, color = ink.inkQuiet)
                NextPrayerFace(outlook, use24Hours, HeroLook(name = ink.ink, time = ink.ink, quiet = ink.inkQuiet, tight = true))
                if (outlook.next != null) DayLine(outlook, ink.ink, Modifier.padding(top = Spacing.m))
            }
        }
        notice()
        if (door != null) DoorRow(door, onOpenDoor)
    }
}

// The way to the call's sound, under the window: an icon, the title of the door and, under it, what is chosen with the one word that says what a tap does at the end of that line. The whole row is the
// target. The title keeps the whole width of its line: with the word beside the title, "Sound for Maghrib" broke in two on a 360 dp phone. At the larger text sizes the word stands under the state:
// beside it the state left a third of the width, and "Maghrib" broke inside its letters.
@Composable
private fun DoorRow(door: SoundDoorWords, onOpen: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val large = isLargeText()
    val action: @Composable () -> Unit = { QuranText(door.action, typography.label, color = colors.accent) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = Spacing.controlHeight).clickable(role = Role.Button, onClick = onOpen),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        LucideIcon(LucideIcons.Volume2, colors.text, size = IconSize.regular)
        // A state that wraps makes the row taller, and the words then keep their room from the line above.
        Column(Modifier.weight(1f).padding(vertical = Spacing.s)) {
            QuranText(door.title, typography.body)
            if (large) {
                QuranText(door.state, typography.caption, color = colors.textSecondary)
                action()
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    QuranText(door.state, typography.caption, color = colors.textSecondary, modifier = Modifier.weight(1f))
                    action()
                }
            }
        }
    }
}

// The same radius as the other cards of the app.
// The room the land of the window shows in, under the day line.
private val LAND = 56.dp
