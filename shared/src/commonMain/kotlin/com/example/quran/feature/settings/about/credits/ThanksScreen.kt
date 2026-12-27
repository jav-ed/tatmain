package com.example.quran.feature.settings.about.credits

import com.example.quran.core.language.words.SettingsAboutThanksText
import com.example.quran.core.language.words.SharedCountsText
import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.Reciters
import com.example.quran.core.credits.tree.CreditTree
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.loading.LoadingBanner
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.text.FitText
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.layout.isNarrowScreen
import com.example.quran.core.design.marks.ReciterPortrait
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.model.DUA_FOR_THEM
import com.example.quran.core.download.model.THANKS_LARGE
import com.example.quran.core.download.model.THANKS_TO_ALL_GIVERS
import com.example.quran.core.download.model.TO_ALL_GIVERS
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.DEFAULT_RECITER_ID
import com.example.quran.feature.settings.about.credits.olive.OlivePage
import com.example.quran.feature.settings.about.credits.olive.OliveTree
import com.example.quran.feature.settings.about.credits.olive.treeRoom

/**
 * The thanks page (owner, 2026-12-24): under the olive tree, first the people who made the whole work available, one row each with a few words, then one quiet row for the reciters and one for
 * every other source, down to the meadow at the foot of the tree ([OlivePage]). It is navigation-first, like a file tree: the names carry the page, and what each one gave is one tap away
 * ([GiverScreen]). The du'a stands once at the top, because every giver listed is an Islamic institution (core/credits/tree/Givers.kt). The look and why: Project_Manag/Docs/Thanks/target_Spec.md.
 */
@Composable
fun ThanksScreen(translations: List<TranslationChoice>, onGiver: (String) -> Unit, onReciters: () -> Unit, onSources: () -> Unit, onBack: () -> Unit) {
    val tree = rememberCreditTree(translations)
    // The waiting page is a call of its own: with one page for both, its few lines would be too short for the place the reader comes back to, and the page would start at the top again.
    if (tree == null) { UnderTheTree(onBack) { LoadingBanner(SettingsAboutThanksText.gathering) }; return }
    val typography = QuranTheme.typography
    // "QuranWBW.com" at the largest text has to stand on one line of a phone of 320 dp, or it breaks in the middle of the word.
    val nameStyle = if (isNarrowScreen()) typography.entry.copy(fontSize = 24.sp, lineHeight = 28.sp) else typography.entry.copy(fontSize = 28.sp, lineHeight = 32.sp)
    UnderTheTree(onBack) {
        // In this size the du'a fills two whole lines of a phone, and does not end with two words alone.
        NoWidowText(DUA_FOR_THEM, typography.compactEntry, Modifier.padding(bottom = Spacing.l))
        // The names stand apart by room alone. Lines between them made a settings list of the page.
        tree.givers.forEach { giver -> MenuRow(giver.name, giver.gave, { onGiver(giver.id) }, Modifier.padding(vertical = Spacing.xs), titleStyle = nameStyle) }
        // At large text the row needs its whole width for its words, so the faces give way.
        val faces: (@Composable () -> Unit)? = if (isLargeText()) null else ({ Faces(tree.faces()) })
        // Room and two lines set these apart from the givers: they are ways on, not names.
        Column(Modifier.fillMaxWidth().padding(top = Spacing.xl)) {
            HairlineDivider()
            MenuRow(SettingsAboutThanksText.theReciters, SharedCountsText.voices(tree.reciters.size), onReciters, preview = faces)
            HairlineDivider()
            MenuRow(SOURCES_TITLE, SettingsAboutThanksText.everyoneElse, onSources)
        }
    }
}

@Composable
private fun UnderTheTree(onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) = OlivePage(
    title = SharedPagesText.thanks, onBack = onBack, closes = true, paleFor = { page -> treeRoom(page) * .5f },
    paint = { tree, drift ->
        val room = treeRoom(size.width.toDp()).toPx()
        val wordsEnd = size.height - room
        with(tree) {
            crown(crownTop = wordsEnd + SKY_UNDER_THE_WORDS.toPx() + drift)
            veil(.58f, until = wordsEnd, gone = wordsEnd + room * .34f)
            fade(from = wordsEnd + room * .42f, to = wordsEnd + room * .97f)
        }
    },
    head = { page ->
        // One sentence in two sizes, and one heading for a screen reader.
        Column(Modifier.padding(top = Spacing.l).clearAndSetSemantics { heading(); text = AnnotatedString(THANKS_TO_ALL_GIVERS) }) {
            val large = QuranTheme.typography.brand.copy(fontSize = 50.sp, lineHeight = 50.sp, letterSpacing = (-.025).em)
            THANKS_LARGE.split(" ").forEach { FitText(it, large, color = OliveTree.INK) }
            NoWidowText(TO_ALL_GIVERS, QuranTheme.typography.body.copy(fontSize = 17.sp, lineHeight = 23.sp), Modifier.padding(top = Spacing.m).widthIn(max = LINE_ON_THE_SKY), color = OliveTree.INK)
        }
        Spacer(Modifier.height(treeRoom(page)))
    },
    content = content,
)

/** A few small faces, so the row of the reciters is found by eye and stays quiet. They say nothing the row does not say, so a screen reader hears only the row. */
@Composable
private fun Faces(reciters: List<Reciter>) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) { reciters.forEach { ReciterPortrait(it, FACE) } }
}

/** The voice a new reader hears first, then the next reciters of the app that have a photograph. A withdrawn voice is never among them: they all come from [Reciters.all]. */
private fun CreditTree.faces(): List<Reciter> =
    (listOf(Reciters.byId(DEFAULT_RECITER_ID)) + reciters.filter { it.photographs.isNotEmpty() }.map { it.reciter }).distinctBy { it.id }.take(FACES)

private val FACE = 36.dp
private const val FACES = 3

// The short line breaks early, so it stays in the open sky beside the crown.
private val LINE_ON_THE_SKY = 260.dp
private val SKY_UNDER_THE_WORDS = 30.dp
