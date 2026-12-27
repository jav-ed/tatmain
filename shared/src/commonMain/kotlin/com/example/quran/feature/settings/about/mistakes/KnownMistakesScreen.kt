package com.example.quran.feature.settings.about.mistakes

import com.example.quran.core.language.words.SettingsAboutContactText
import com.example.quran.core.language.words.SettingsAboutMistakesText
import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.pages.PageSectionHead
import com.example.quran.core.design.components.rows.ExpandableRow
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.translations.list.TranslationList
import com.example.quran.core.translations.mistakes.MistakeKind
import com.example.quran.core.translations.mistakes.TranslationMistakes
import com.example.quran.core.translations.mistakes.heading

/**
 * The mistakes we know of in the translations of the app that are not mended yet, and why such a text is still offered (owner, 2026-12-24). The translations on this phone ([onThisPhone]) come first,
 * because they are what the reader reads, with their places in sight; the others open in place. The words of the explanation are the owner's and keep their order: they are changed only by them.
 */
@Composable
fun KnownMistakesScreen(onThisPhone: List<TranslationChoice>, surahName: (Int) -> String, load: suspend () -> TranslationList, loadTranslation: suspend (id: String) -> Translation, onContact: () -> Unit, onBack: () -> Unit) {
    val rows by produceState<List<MistakeRow>?>(null, onThisPhone) { value = mistakeRows(load(), onThisPhone.mapTo(mutableSetOf()) { it.id }) { id -> loadTranslation(id).mistakes } }
    LazyPageScaffold(SharedPagesText.knownMistakes, onBack) {
        item(key = "why") { WhyStillHere() }
        rows?.let { all ->
            val (here, elsewhere) = all.partition { it.onThisPhone }
            section(SettingsAboutMistakesText.inYours, here) { row ->
                if (row.mistakes.all.size > IN_SIGHT) PlacesRow(row, surahName) else Column(Modifier.padding(vertical = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    QuranText(row.name, QuranTheme.typography.body)
                    Places(row.mistakes, surahName)
                }
            }
            section(if (here.isEmpty()) SettingsAboutMistakesText.byTranslation else SettingsAboutMistakesText.inOthers, elsewhere) { row -> PlacesRow(row, surahName) }
            item(key = "contact") { TellUs(onContact) }
        }
    }
}

/** So many places are read at a glance; a longer list opens on a tap (one Persian text has 391). */
private const val IN_SIGHT = 12

@Composable
private fun PlacesRow(row: MistakeRow, surahName: (Int) -> String) {
    val ayat = if (row.mistakes.ayahCount == 1) SharedPlacesText.ayatCount(1) else SharedPlacesText.ayatCount(row.mistakes.ayahCount)
    val surahs = row.mistakes.all.distinctBy { it.first.surah }.size
    ExpandableRow(row.name, if (surahs == 1) ayat else SettingsAboutMistakesText.inSurahs(ayat, surahs), icon = null) { Places(row.mistakes, surahName) }
}

private fun LazyListScope.section(title: String, rows: List<MistakeRow>, row: @Composable (MistakeRow) -> Unit) {
    if (rows.isEmpty()) return
    item(key = title) { PageSectionHead(title, Modifier.padding(top = Spacing.xl, bottom = Spacing.s)) }
    items(rows, key = { it.id }) {
        row(it)
        HairlineDivider()
    }
}

/** The places of one translation, by the sort of mistake and then by surah: a surah is easier to find again than one long row of numbers. */
@Composable
private fun Places(mistakes: TranslationMistakes, surahName: (Int) -> String) {
    val typography = QuranTheme.typography
    val colors = QuranTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        for (kind in MistakeKind.entries) {
            val places = mistakes.all.filter { it.kind == kind }
            if (places.isEmpty()) continue
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                QuranText(kind.heading, typography.caption.copy(fontWeight = FontWeight.SemiBold))
                places.groupBy { it.first.surah }.forEach { (surah, here) ->
                    val line = buildAnnotatedString {
                        withStyle(SpanStyle(color = colors.text)) { append(surahName(surah)) }
                        append(here.joinToString(", ", prefix = "  ") { if (it.first == it.last) "${it.first.ayah}" else SharedPlacesText.range(it.first.ayah, it.last.ayah) })
                    }
                    QuranText(line, typography.caption, color = colors.textSecondary)
                }
            }
        }
    }
}

/** The first thought in the serif as a calm opening; the reasons open in place. */
@Composable
private fun WhyStillHere() {
    val typography = QuranTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        NoWidowText(
            SettingsAboutMistakesText.serious,
            typography.entry,
        )
        Column {
            HairlineDivider()
            ExpandableRow(SettingsAboutMistakesText.whyHere, summary = null, icon = null) { REASONS.forEach { NoWidowText(it, typography.body, Modifier.padding(bottom = Spacing.s)) } }
            HairlineDivider()
        }
        NoWidowText(SettingsAboutMistakesText.arabicNotAffected, typography.body)
    }
}

@Composable
private fun TellUs(onContact: () -> Unit) {
    val typography = QuranTheme.typography
    Column(Modifier.padding(top = Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Column {
            NoWidowText(SettingsAboutMistakesText.tellUs, typography.body)
            TextButton(SettingsAboutContactText.title, onContact, atStart = true)
        }
        NoWidowText(SettingsAboutMistakesText.mostMerciful, typography.body)
    }
}

private val REASONS get() = listOf(
    SettingsAboutMistakesText.stillOffer,
    SettingsAboutMistakesText.notCorrected,
)
