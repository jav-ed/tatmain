package com.example.quran.feature.home.settings

import com.example.quran.core.language.words.HomeText
import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.rows.ChoiceRows
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.home.HomeContent
import com.example.quran.feature.home.HomeControl
import com.example.quran.feature.home.HomeWords

/**
 * What one direction brings: the contents this build [offers] as a list, the chosen one ticked. A content that another direction already brings says so, and choosing it swaps the two, so no
 * view is ever on two slides. "Nothing" can be on any number of directions. The choice takes effect at once.
 */
@Composable
fun HomeSlideScreen(direction: FingerDirection, control: HomeControl, offered: List<HomeContent>, onBack: () -> Unit) {
    val settings = control.settings
    PageScaffold(title = direction.label, onBack = onBack) {
        QuranText(HomeText.whatComes(HomeWords.wayOf(direction)), QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
        ChoiceRows(offered) { content ->
            val elsewhere = if (content == HomeContent.Nothing) null else settings.directionOf(content)?.takeIf { it != direction }
            val note = elsewhere?.let { HomeText.swaps(HomeWords.wayOf(it)) } ?: HomeWords.describe(content)
            ChoiceRow(
                title = content.label,
                selected = settings.contentOf(direction) == content,
                onClick = { control.change { it.assign(direction, content) } },
            ) {
                QuranText(note, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
            }
        }
    }
}
