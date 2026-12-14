package com.example.quran.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.theme.ThemePalette
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.rows.RowGroup
import com.example.quran.core.design.components.rows.SettingRow
import com.example.quran.core.design.components.rows.SwitchRow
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
 * to the one page that holds all the reading choices together (the same controls as the Aa page in the reader) is a link under the groups of choices, not a row of its own. On a phone that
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
    /** Writes a choice made on this page itself, a switch. */
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
) {
    PageScaffold(title = "Settings", onBack = onBack) {
        // The home is the first page of the app, so its choices come first; the calendar that comes first is a choice the reader looks for here, not only on the calendar page.
        RowGroup("Home and dates") {
            row { SettingRow("Home", links.openHome, value = homeSummary) }
            row { SettingRow("Calendar", links.openCalendar, value = calendarSummary) }
        }
        SettingsGroups.forEach { group ->
            RowGroup(group.title) {
                group.topics.forEach { topic ->
                    row { SettingRow(topic.title, { links.openTopic(topic) }, value = topic.summary(settings, translations), preview = topic.preview(settings, reciterPreview)) }
                    // The list of surahs stays a table of contents; a reader who wants to play from it with one tap turns the glyph on. It stands with the reciter, whose voice it plays.
                    if (topic == SettingsTopic.Reciter) row {
                        SwitchRow("Play button on surah rows", settings.playOnSurahRows, { on -> onChange { it.copy(playOnSurahRows = on) } }, description = "When this is off, hold a surah to play it.")
                    }
                    if (topic == group.callAfter) links.openCall?.let { openCall ->
                        val summary = checkNotNull(callSummary) { "The settings page was given the way to the call to prayer but not the line that says what it holds" }
                        row { SettingRow("Call to prayer", openCall, value = summary) }
                    }
                }
            }
        }
        TextButton("All the reading choices on one page", links.openAllReading, atStart = true)
        RowGroup("On this phone") {
            links.openDownloads?.let { openDownloads -> row { SettingRow("Downloads", openDownloads, note = "Translations and recitations you got") } }
            row { SettingRow("Back up and restore", links.openBackup, note = "Keep what you saved and wrote, or bring it back") }
        }
        RowGroup("About") {
            row { SettingRow("Sources and credits", links.openCredits, note = "Where everything in the app comes from") }
            row { SettingRow("Check Arabic (Quran)", links.openTextCheck, note = "Checks that every surah and ayah is there and in its place. It does not compare the letters.") }
            row { SettingRow("Privacy", links.openPrivacy, note = "What stays on your phone and what leaves it") }
            row { SettingRow("Contact us", links.openContact, note = "Questions, mistakes and anything about a source") }
        }
    }
}

// What a row shows of its choice, at the end of the line: the colors of the theme, a small and a large letter for the text size, the face of the fonts, the reciter.
private fun SettingsTopic.preview(settings: ReadingSettings, reciter: @Composable () -> Unit): (@Composable () -> Unit)? = when (this) {
    SettingsTopic.Theme -> { { ThemeDisc((if (settings.followSystem) settings.lightTheme else settings.theme).palette) } }
    SettingsTopic.TextSize -> { { TextSizeSample() } }
    SettingsTopic.Fonts -> { { QuranText("Aa", QuranTheme.typography.entry) } }
    SettingsTopic.Reciter -> reciter
    else -> null
}

// The theme chosen, as one disc: its accent on one half and its paper on the other, ringed in the ink of the page.
@Composable
private fun ThemeDisc(palette: ThemePalette) {
    val ring = QuranTheme.colors.text
    Canvas(Modifier.size(DISC)) {
        drawCircle(palette.paper)
        drawArc(palette.accent, startAngle = 90f, sweepAngle = 180f, useCenter = true)
        drawCircle(ring, radius = size.minDimension / 2 - DISC_RING.toPx() / 2, style = Stroke(DISC_RING.toPx()))
    }
}

// A small and a large letter side by side, the sign of a text size choice.
@Composable
private fun TextSizeSample() {
    val style = QuranTheme.typography.entry
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        QuranText("A", style.copy(fontSize = 15.sp, lineHeight = 22.sp))
        QuranText("a", style.copy(fontSize = 22.sp, lineHeight = 27.sp))
    }
}

private val DISC = 15.dp
private val DISC_RING = 1.5.dp
