package com.example.quran.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.theme.ThemePalette
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.rows.RowGroup
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.model.TranslationChoice
import com.example.quran.core.settings.ReadingSettings

// The topics in groups the way a reader thinks of them. A topic belongs to exactly one group: the page of a topic is the same wherever it is opened from. A group of one row would be a gold name
// over a single line, so the reciter stands with the touch (sound and touch) and the reading aids stand with the reading; the order is that of [SettingsTopic]. [callAfter] is the topic the
// line of the call to prayer follows: the call is a sound the reader chooses, so it stands with the sounds (on a phone that can make one).
private class SettingsGroup(val title: String, val topics: List<SettingsTopic>, val callAfter: SettingsTopic? = null)

private val SettingsGroups = listOf(
    SettingsGroup("Reading", listOf(SettingsTopic.Translation, SettingsTopic.View, SettingsTopic.Marks, SettingsTopic.ReadingAids)),
    SettingsGroup("Look", listOf(SettingsTopic.Theme, SettingsTopic.Background, SettingsTopic.TextSize, SettingsTopic.Fonts)),
    SettingsGroup("Sound and touch", listOf(SettingsTopic.Reciter, SettingsTopic.Feedback), callAfter = SettingsTopic.Reciter),
)

/**
 * The settings page (Project_Manag/Docs/Design/Navigation/linker_Navigation.md), opened by the gear of the main menu: every choice of the reader in groups, each row naming what is chosen
 * now and opening a page with just that choice, so nobody has to find it in a long list. The two pages of the app that have choices of their own, the home and the calendar, come first. The way
 * to the one page that holds all the reading choices together (the same controls as the quick sheet in the reader) is a link under the groups of choices, not a row of its own. On a phone that
 * can make a call to prayer its line stands among the sounds, where a reader looks for the adhan. Under them
 * comes what is not a feature and not a choice: what is on the phone (downloads, back up and restore) and what the app is made of (credits, the proof of the text, privacy).
 */
@Composable
fun SettingsScreen(
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    /** What the calendar row says of the reader's choices ("Hijri first · Umm al-Qura"), made where the features are wired together, as features do not import each other. */
    calendarSummary: String,
    /** What the home row says of the reader's choices ("Dunes by the hour · 3 slides"), made where the features are wired together. */
    homeSummary: String,
    /** What the call to prayer row says ("Off", the prayers that are on), made where the features are wired together; null exactly where [SettingsLinks.openCall] is null. */
    callSummary: String?,
    links: SettingsLinks,
    onBack: () -> Unit,
    /** The mark or picture of the chosen reciter, drawn by the reciters feature and handed in, as features do not import each other. */
    reciterPreview: @Composable () -> Unit,
) {
    PageScaffold(title = "Settings", onBack = onBack) {
        // The home is the first page of the app, so its choices come first; the calendar that comes first is a choice the reader looks for here, not only on the calendar page.
        RowGroup("Home and dates") {
            row { MenuRow("Home", homeSummary, links.openHome, icon = LucideIcons.House) }
            row { MenuRow("Calendar", calendarSummary, links.openCalendar, icon = LucideIcons.CalendarDays) }
        }
        SettingsGroups.forEach { group ->
            RowGroup(group.title) {
                group.topics.forEach { topic ->
                    row { MenuRow(topic.title, topic.summary(settings, translations), { links.openTopic(topic) }, icon = topic.icon(), preview = topic.preview(settings, reciterPreview)) }
                    if (topic == group.callAfter) links.openCall?.let { openCall ->
                        val summary = checkNotNull(callSummary) { "The settings page was given the way to the call to prayer but not the line that says what it holds" }
                        row { MenuRow("Call to prayer", summary, openCall, icon = LucideIcons.Bell) }
                    }
                }
            }
        }
        TextButton("All the reading choices on one page", links.openAllReading, atStart = true)
        RowGroup("On this phone") {
            links.openDownloads?.let { openDownloads -> row { MenuRow("Downloads", "Translations and recitations you got", openDownloads, icon = LucideIcons.Download) } }
            row { MenuRow("Back up and restore", "Keep what you saved and wrote, or bring it back", links.openBackup, icon = LucideIcons.Archive) }
        }
        RowGroup("About") {
            row { MenuRow("Sources and credits", "Where everything in the app comes from", links.openCredits, icon = LucideIcons.ScrollText) }
            row { MenuRow("Check the text", "Proof that the Quran text was not changed", links.openTextCheck, icon = LucideIcons.FileCheck) }
            row { MenuRow("Privacy", "What stays on your phone and what leaves it", links.openPrivacy, icon = LucideIcons.ShieldCheck) }
            row { MenuRow("Contact us", "Questions, mistakes and anything about a source", links.openContact, icon = LucideIcons.Mail) }
        }
    }
}

// What a row shows of its choice, at the end of the line: the colors of the theme, a small and a large letter for the text size, the face of the fonts, the reciter.
private fun SettingsTopic.preview(settings: ReadingSettings, reciter: @Composable () -> Unit): (@Composable () -> Unit)? = when (this) {
    SettingsTopic.Theme -> { { ThemeSwatches(settings.theme.palette) } }
    SettingsTopic.TextSize -> { { TextSizeSample() } }
    SettingsTopic.Fonts -> { { QuranText("Aa", QuranTheme.typography.entry) } }
    SettingsTopic.Reciter -> reciter
    else -> null
}

// The paper, the ink and the accent of the theme chosen: three small circles that say what the page looks like.
@Composable
private fun ThemeSwatches(palette: ThemePalette) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        listOf(palette.paper, palette.ink, palette.accent).forEach { Box(Modifier.size(16.dp).clip(CircleShape).background(it).border(HAIRLINE, QuranTheme.colors.divider, CircleShape)) }
    }
}

// A small and a large letter side by side, the sign of a text size choice.
@Composable
private fun TextSizeSample() {
    val style = QuranTheme.typography.entry
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        QuranText("A", style.copy(fontSize = 15.sp, lineHeight = 22.sp))
        QuranText("a", style.copy(fontSize = 22.sp, lineHeight = 27.sp))
    }
}

// The icon in front of each topic.
private fun SettingsTopic.icon(): ImageVector = when (this) {
    SettingsTopic.View -> LucideIcons.Columns2
    SettingsTopic.Translation -> LucideIcons.Languages
    SettingsTopic.Reciter -> LucideIcons.MicVocal
    SettingsTopic.Fonts -> LucideIcons.ALargeSmall
    SettingsTopic.TextSize -> LucideIcons.Type
    SettingsTopic.Theme -> LucideIcons.Palette
    SettingsTopic.Background -> LucideIcons.Image
    SettingsTopic.Marks -> LucideIcons.Milestone
    SettingsTopic.ReadingAids -> LucideIcons.ChevronsDown
    SettingsTopic.Feedback -> LucideIcons.Vibrate
}
