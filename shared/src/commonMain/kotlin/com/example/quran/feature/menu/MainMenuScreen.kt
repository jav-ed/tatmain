package com.example.quran.feature.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.example.quran.core.design.components.cards.paper
import com.example.quran.core.design.components.controls.SymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The page of all features, behind the home (Project_Manag/Docs/Design/Home/linker_Home.md; it was the main menu the app opened on, Project_Manag/Docs/Design/Navigation/linker_Navigation.md):
 * the features themselves, laid out like the contents page of a book. On top the way back to the home as a pill, the gear that opens the settings, and the name of the page with
 * the day under it. Then the Quran's block ([ReadingBlock]), the one strong thing on the page. Under it every
 * feature as one calm line on the paper, in [sections], each line already saying what it has to say. Nothing but the Quran's block is boxed, so nothing presses on its
 * neighbour, and a new feature is one more line. What the lines are is decided where the features are wired
 * together, this page only shows them.
 */
@Composable
fun MainMenuScreen(
    /** The day it is, in words, with the weekday and the date of the calendar the reader put first ("Friday, 28 Rabi' al-Thani 1448"). */
    day: String,
    /** The same day in the other calendar ("9 October"), set beside it in a quieter tone, or null where the reader's count has no Hijri date for today. */
    otherDay: String?,
    reading: ReadingPlace,
    /** What the row under the card says about the All surahs page ("By juz, hizb or page"). */
    quranLine: String,
    onOpenQuran: () -> Unit,
    sections: List<MenuSection>,
    onOpenSettings: () -> Unit,
    /** The pill at the top left: the way back to the home, where every way back ends. */
    onOpenHome: () -> Unit,
    releaseBadge: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Box(modifier.fillMaxSize().background(colors.background).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = Spacing.readingColumn).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.pageSide)) {
            Row(Modifier.fillMaxWidth().padding(top = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                HomePill(onOpenHome)
                Spacer(Modifier.weight(1f))
                SymbolButton("Settings", onOpenSettings) { LucideIcon(LucideIcons.Settings, colors.text, size = IconSize.large) }
            }
            Column(Modifier.fillMaxWidth().padding(top = Spacing.l, bottom = Spacing.l)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.m), itemVerticalAlignment = Alignment.CenterVertically) {
                    QuranText(MenuWords.TITLE, typography.brand, modifier = Modifier.semantics { heading() })
                    releaseBadge()
                }
                // The date that leads is in the ink of the page and the other one is quiet beside it, so both are there and the first one is read first.
                val line = buildAnnotatedString {
                    withStyle(SpanStyle(color = colors.text)) { append(day) }
                    if (otherDay != null) append(" · $otherDay")
                }
                QuranText(line, typography.caption, color = colors.textSecondary, modifier = Modifier.padding(top = Spacing.xs))
            }
            MenuBody(reading, quranLine, onOpenQuran, sections)
            Spacer(Modifier.height(Spacing.xl))
        }
    }
}

/** The words of this page that are its own. */
object MenuWords {
    const val TITLE = "All features"
    const val HOME = "Home"
}

// The way back to the home: the house and its name on a faint pill, so the page says where it leads and Back does the same.
@Composable
private fun HomePill(onClick: () -> Unit) {
    val colors = QuranTheme.colors
    Row(
        Modifier.paper(PILL_SHAPE).clickable(role = Role.Button, onClickLabel = MenuWords.HOME, onClick = onClick).padding(horizontal = Spacing.l, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        LucideIcon(LucideIcons.House, colors.accent, size = IconSize.inline)
        QuranText(MenuWords.HOME, QuranTheme.typography.body.copy(fontWeight = FontWeight.SemiBold))
    }
}

private val PILL_SHAPE = RoundedCornerShape(Spacing.compactTarget / 2)
